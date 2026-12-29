package com.itmecasey.barelyanimated.v120.client;

import com.itmecasey.barelyanimated.v120.BaConfig;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

/**
 * Runtime cube-splitting for articulated player elbows and knees on MC 1.21.1.
 * Resolves {@code ModelPart.Cube.polygons}, {@code Polygon}, and {@code Vertex} by field type
 * so the exact same code works under Mojang official, Forge SRG, and Fabric Intermediary mappings.
 */
public final class SegmentedLimbs {
    public static final String RIGHT_FOREARM = "ba_right_forearm";
    public static final String LEFT_FOREARM = "ba_left_forearm";
    public static final String RIGHT_SHIN = "ba_right_shin";
    public static final String LEFT_SHIN = "ba_left_shin";
    public static final String RIGHT_SLEEVE_LOWER = "ba_right_sleeve_lower";
    public static final String LEFT_SLEEVE_LOWER = "ba_left_sleeve_lower";
    public static final String RIGHT_PANTS_LOWER = "ba_right_pants_lower";
    public static final String LEFT_PANTS_LOWER = "ba_left_pants_lower";

    public static final float ELBOW_PIVOT_Y = 4.0F;
    public static final float KNEE_PIVOT_Y = 6.0F;

    private static final boolean OA_LOADED = BarelyCoreMods.isLoaded("oa");
    private static volatile BaConfig.LimbStyle devOverride;

    private static final Class<?> POLY_CLS;
    private static final Class<?> VERT_CLS;
    private static final Field CUBE_POLYGONS;
    private static final Field POLY_VERTICES;
    private static final Field POLY_NORMAL;
    private static final Field VERT_POS;
    private static final Field VERT_U;
    private static final Field VERT_V;
    private static final Constructor<?> VERT_CTOR;
    private static final Constructor<?> POLY_CTOR;

    static {
        try {
            Field cp = null;
            for (Field f : ModelPart.Cube.class.getDeclaredFields()) {
                if (f.getType().isArray()) {
                    f.setAccessible(true);
                    cp = f;
                    break;
                }
            }
            if (cp == null) throw new IllegalStateException("No polygon array field on ModelPart.Cube");
            CUBE_POLYGONS = cp;
            POLY_CLS = cp.getType().getComponentType();

            Field pv = null, pn = null;
            for (Field f : POLY_CLS.getDeclaredFields()) {
                if (f.getType().isArray() && pv == null) {
                    f.setAccessible(true);
                    pv = f;
                } else if (f.getType() == Vector3f.class && pn == null) {
                    f.setAccessible(true);
                    pn = f;
                }
            }
            if (pv == null || pn == null) throw new IllegalStateException("Missing vertices/normal fields on Polygon");
            POLY_VERTICES = pv;
            POLY_NORMAL = pn;
            VERT_CLS = pv.getType().getComponentType();

            Field vp = null, vu = null, vv = null;
            for (Field f : VERT_CLS.getDeclaredFields()) {
                if (f.getType() == Vector3f.class && vp == null) {
                    f.setAccessible(true);
                    vp = f;
                } else if (f.getType() == float.class) {
                    f.setAccessible(true);
                    if (vu == null) vu = f;
                    else if (vv == null) vv = f;
                }
            }
            if (vp == null || vu == null || vv == null) throw new IllegalStateException("Missing pos/u/v fields on Vertex");
            VERT_POS = vp;
            VERT_U = vu;
            VERT_V = vv;

            VERT_CTOR = VERT_CLS.getDeclaredConstructor(float.class, float.class, float.class, float.class, float.class);
            VERT_CTOR.setAccessible(true);
            Class<?> vertArr = Array.newInstance(VERT_CLS, 0).getClass();
            POLY_CTOR = POLY_CLS.getDeclaredConstructor(vertArr, float.class, float.class, float.class, float.class, float.class, float.class, boolean.class, Direction.class);
            POLY_CTOR.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to initialize Barely Animated ModelPart reflection", e);
        }
    }

    private SegmentedLimbs() {
    }

    public static boolean oaLoaded() {
        return OA_LOADED;
    }

    public static void setDevOverride(BaConfig.LimbStyle style) {
        devOverride = style;
    }

    public static BaConfig.LimbStyle effectiveStyle() {
        if (OA_LOADED || !BaConfig.playerJoints.get()) {
            return BaConfig.LimbStyle.CLASSIC;
        }
        BaConfig.LimbStyle override = devOverride;
        return override != null ? override : BaConfig.limbStyle.get();
    }

    public static boolean enabled() {
        return effectiveStyle() != BaConfig.LimbStyle.CLASSIC;
    }

    public record Split(List<ModelPart.Cube> upper, List<ModelPart.Cube> lower) {
    }

    public static Split splitCubes(List<ModelPart.Cube> originals, float splitY) {
        try {
            List<ModelPart.Cube> upper = new ArrayList<>(originals.size());
            List<ModelPart.Cube> lower = new ArrayList<>(originals.size());
            for (ModelPart.Cube cube : originals) {
                if (cube.maxY <= splitY) {
                    upper.add(cube);
                } else if (cube.minY >= splitY) {
                    Object[] polys = (Object[]) CUBE_POLYGONS.get(cube);
                    lower.add(cubeWithPolygons(cube, shiftPolygons(polys, -splitY), cube.minY - splitY, cube.maxY - splitY));
                } else {
                    Object[] polys = (Object[]) CUBE_POLYGONS.get(cube);
                    List<Object> upPolys = new ArrayList<>(6);
                    List<Object> loPolys = new ArrayList<>(6);
                    float capU = 0.0F;
                    float capV = 0.0F;
                    boolean haveCapUv = false;
                    for (Object poly : polys) {
                        Vector3f normal = (Vector3f) POLY_NORMAL.get(poly);
                        float ny = normal.y();
                        if (ny < -0.5F) {
                            upPolys.add(poly);
                        } else if (ny > 0.5F) {
                            loPolys.add(shiftPolygon(poly, -splitY));
                        } else {
                            Object[] vs = (Object[]) POLY_VERTICES.get(poly);
                            float pyMin = Float.POSITIVE_INFINITY;
                            float pyMax = Float.NEGATIVE_INFINITY;
                            float vMin = 0.0F;
                            float vMax = 0.0F;
                            for (Object v : vs) {
                                Vector3f pos = (Vector3f) VERT_POS.get(v);
                                float vv = VERT_V.getFloat(v);
                                if (pos.y() < pyMin) { pyMin = pos.y(); vMin = vv; }
                                if (pos.y() > pyMax) { pyMax = pos.y(); vMax = vv; }
                            }
                            float span = pyMax - pyMin;
                            float t = span > 1.0e-4F ? Math.max(0.0F, Math.min(1.0F, (splitY - pyMin) / span)) : 0.5F;
                            float vSplit = vMin + t * (vMax - vMin);
                            if (!haveCapUv && vs.length > 0) {
                                capU = VERT_U.getFloat(vs[0]);
                                capV = vSplit;
                                haveCapUv = true;
                            }
                            Object upVs = Array.newInstance(VERT_CLS, vs.length);
                            Object loVs = Array.newInstance(VERT_CLS, vs.length);
                            for (int i = 0; i < vs.length; i++) {
                                Object v = vs[i];
                                Vector3f pos = (Vector3f) VERT_POS.get(v);
                                float u = VERT_U.getFloat(v);
                                float vv = VERT_V.getFloat(v);
                                if (pos.y() > splitY) {
                                    Array.set(upVs, i, VERT_CTOR.newInstance(pos.x(), splitY, pos.z(), u, vSplit));
                                    Array.set(loVs, i, VERT_CTOR.newInstance(pos.x(), pos.y() - splitY, pos.z(), u, vv));
                                } else {
                                    Array.set(upVs, i, v);
                                    Array.set(loVs, i, VERT_CTOR.newInstance(pos.x(), 0.0F, pos.z(), u, vSplit));
                                }
                            }
                            upPolys.add(newPoly(upVs, normal));
                            loPolys.add(newPoly(loVs, normal));
                        }
                    }
                    if (haveCapUv) {
                        Object upCap = Array.newInstance(VERT_CLS, 4);
                        Array.set(upCap, 0, VERT_CTOR.newInstance(cube.maxX, splitY, cube.maxZ, capU, capV));
                        Array.set(upCap, 1, VERT_CTOR.newInstance(cube.minX, splitY, cube.maxZ, capU, capV));
                        Array.set(upCap, 2, VERT_CTOR.newInstance(cube.minX, splitY, cube.minZ, capU, capV));
                        Array.set(upCap, 3, VERT_CTOR.newInstance(cube.maxX, splitY, cube.minZ, capU, capV));
                        upPolys.add(newPoly(upCap, new Vector3f(0.0F, 1.0F, 0.0F)));

                        Object loCap = Array.newInstance(VERT_CLS, 4);
                        Array.set(loCap, 0, VERT_CTOR.newInstance(cube.maxX, 0.0F, cube.minZ, capU, capV));
                        Array.set(loCap, 1, VERT_CTOR.newInstance(cube.minX, 0.0F, cube.minZ, capU, capV));
                        Array.set(loCap, 2, VERT_CTOR.newInstance(cube.minX, 0.0F, cube.maxZ, capU, capV));
                        Array.set(loCap, 3, VERT_CTOR.newInstance(cube.maxX, 0.0F, cube.maxZ, capU, capV));
                        loPolys.add(newPoly(loCap, new Vector3f(0.0F, -1.0F, 0.0F)));
                    }
                    upper.add(cubeWithPolygons(cube, upPolys.toArray(), cube.minY, splitY));
                    lower.add(cubeWithPolygons(cube, loPolys.toArray(), 0.0F, cube.maxY - splitY));
                }
            }
            return new Split(List.copyOf(upper), List.copyOf(lower));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to split ModelPart cube", e);
        }
    }

    private static Object newPoly(Object vertices, Vector3f normal) throws ReflectiveOperationException {
        Object poly = POLY_CTOR.newInstance(vertices, 0.0F, 0.0F, 0.0F, 0.0F, 64.0F, 64.0F, false, Direction.UP);
        POLY_NORMAL.set(poly, new Vector3f(normal));
        return poly;
    }

    private static Object[] shiftPolygons(Object[] polygons, float dy) throws ReflectiveOperationException {
        Object[] out = new Object[polygons.length];
        for (int i = 0; i < polygons.length; i++) {
            out[i] = shiftPolygon(polygons[i], dy);
        }
        return out;
    }

    private static Object shiftPolygon(Object poly, float dy) throws ReflectiveOperationException {
        Object[] src = (Object[]) POLY_VERTICES.get(poly);
        Object dst = Array.newInstance(VERT_CLS, src.length);
        for (int i = 0; i < src.length; i++) {
            Object v = src[i];
            Vector3f pos = (Vector3f) VERT_POS.get(v);
            Array.set(dst, i, VERT_CTOR.newInstance(pos.x(), pos.y() + dy, pos.z(), VERT_U.getFloat(v), VERT_V.getFloat(v)));
        }
        return newPoly(dst, (Vector3f) POLY_NORMAL.get(poly));
    }

    private static ModelPart.Cube cubeWithPolygons(ModelPart.Cube src, Object[] polygons, float minY, float maxY) throws ReflectiveOperationException {
        ModelPart.Cube copy = new ModelPart.Cube(
                0, 0, src.minX, minY, src.minZ,
                Math.max(0.0F, src.maxX - src.minX),
                Math.max(0.0F, maxY - minY),
                Math.max(0.0F, src.maxZ - src.minZ),
                0.0F, 0.0F, 0.0F, false, 64.0F, 64.0F,
                EnumSet.allOf(Direction.class)
        );
        Object typed = Array.newInstance(POLY_CLS, polygons.length);
        for (int i = 0; i < polygons.length; i++) {
            Array.set(typed, i, polygons[i]);
        }
        CUBE_POLYGONS.set(copy, typed);
        return copy;
    }

    public static ModelPart createJoint(List<ModelPart.Cube> cubes, Map<String, ModelPart> children, float pivotY) {
        ModelPart part = new ModelPart(cubes, children);
        PartPose pose = PartPose.offset(0.0F, pivotY, 0.0F);
        part.setInitialPose(pose);
        part.loadPose(pose);
        return part;
    }
}

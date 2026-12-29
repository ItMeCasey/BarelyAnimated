package com.itmecasey.barelyanimated.neoforge.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;

/**
 * Builds multi-slice smooth-bending limb chains using pure {@link ModelPart} hierarchy and UV-exact cube slicing.
 * Instead of a single hard cut at the elbow/knee, distributes the bend smoothly across 4 tightly-spaced slices
 * centered on the joint pivot so the silhouette curves organically while keeping full vanilla shader/tint support.
 */
public final class SmoothLimbBender {
    /** Total number of incremental bend slices around each elbow/knee joint. */
    public static final int BEND_SLICES = 4;

    private SmoothLimbBender() {
    }

    /** A built smooth-bend limb: upper static cubes kept on the parent, plus a chained list of bending joint parts. */
    public record Chain(List<ModelPart.Cube> upper, List<ModelPart> joints, List<ModelPart> overlayJoints) {
        public void setBend(float xRot, float yRot, float zRot) {
            int n = joints.size();
            if (n == 0) {
                return;
            }
            float dx = xRot / n;
            float dy = yRot / n;
            float dz = zRot / n;
            for (ModelPart j : joints) {
                j.setRotation(dx, dy, dz);
            }
        }

        public void setVisible(boolean bodyVisible, boolean overlayVisible) {
            for (ModelPart j : joints) {
                j.visible = bodyVisible;
            }
            for (ModelPart o : overlayJoints) {
                o.visible = overlayVisible;
            }
        }

        public void reset() {
            setBend(0.0F, 0.0F, 0.0F);
        }
    }

    /**
     * Slices a base limb and its matching outer sleeve/pants overlay into {@link #BEND_SLICES} chained
     * {@link ModelPart} segments across {@code [pivotY - halfSpan, pivotY + halfSpan]}.
     */
    public static Chain build(
            List<ModelPart.Cube> baseOrig,
            List<ModelPart.Cube> overlayOrig,
            float pivotY,
            float halfSpan,
            String prefix
    ) {
        float startY = pivotY - halfSpan;
        float step = (halfSpan * 2.0F) / BEND_SLICES;

        List<List<ModelPart.Cube>> baseSlices = new ArrayList<>(BEND_SLICES + 1);
        List<List<ModelPart.Cube>> overlaySlices = new ArrayList<>(BEND_SLICES + 1);

        List<ModelPart.Cube> baseRest = baseOrig;
        List<ModelPart.Cube> ovRest = overlayOrig;
        float prevY = 0.0F;

        for (int i = 0; i < BEND_SLICES; i++) {
            float cut = (startY + i * step) - prevY;
            SegmentedLimbs.Split bs = SegmentedLimbs.splitCubes(baseRest, cut);
            SegmentedLimbs.Split os = SegmentedLimbs.splitCubes(ovRest, cut);
            baseSlices.add(bs.upper());
            overlaySlices.add(os.upper());
            baseRest = bs.lower();
            ovRest = os.lower();
            prevY = startY + i * step;
        }
        baseSlices.add(baseRest);
        overlaySlices.add(ovRest);

        // Build bottom-up chain so each joint nests inside the previous slice
        List<ModelPart> jointsRev = new ArrayList<>(BEND_SLICES);
        List<ModelPart> overlaysRev = new ArrayList<>(BEND_SLICES);
        ModelPart nextChild = null;
        for (int i = BEND_SLICES; i >= 1; i--) {
            float localPivot = (i == 1) ? startY : step;
            ModelPart ovPart = SegmentedLimbs.createJoint(overlaySlices.get(i), Map.of(), 0.0F);
            overlaysRev.add(ovPart);
            Map<String, ModelPart> children;
            if (nextChild == null) {
                children = Map.of(prefix + "_ov_" + i, ovPart);
            } else {
                children = Map.of(
                        prefix + "_ov_" + i, ovPart,
                        prefix + "_seg_" + (i + 1), nextChild
                );
            }
            ModelPart joint = SegmentedLimbs.createJoint(baseSlices.get(i), children, localPivot);
            jointsRev.add(joint);
            nextChild = joint;
        }

        List<ModelPart> joints = new ArrayList<>(jointsRev.size());
        for (int i = jointsRev.size() - 1; i >= 0; i--) {
            joints.add(jointsRev.get(i));
        }
        List<ModelPart> overlays = new ArrayList<>(overlaysRev.size());
        for (int i = overlaysRev.size() - 1; i >= 0; i--) {
            overlays.add(overlaysRev.get(i));
        }

        return new Chain(baseSlices.get(0), List.copyOf(joints), List.copyOf(overlays));
    }

    public static List<ModelPart.Cube> overlayUpper(List<ModelPart.Cube> overlayOrig, float pivotY, float halfSpan) {
        return SegmentedLimbs.splitCubes(overlayOrig, pivotY - halfSpan).upper();
    }
}

package com.itmecasey.barelyanimated.neoforge.mixin;

import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes mutable cube and child collections on {@link ModelPart} for articulated elbow/knee joints. */
@Mixin(ModelPart.class)
public interface ModelPartAccessor {
    @Accessor("cubes")
    List<ModelPart.Cube> ba$cubes();

    @Mutable
    @Accessor("cubes")
    void ba$setCubes(List<ModelPart.Cube> cubes);

    @Accessor("children")
    Map<String, ModelPart> ba$children();

    @Mutable
    @Accessor("children")
    void ba$setChildren(Map<String, ModelPart> children);
}

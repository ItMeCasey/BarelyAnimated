package com.itmecasey.barelyanimated.neoforge.client;

import net.minecraft.client.model.geom.ModelPart;

/** Internal hook allowing {@code AvatarRendererMixin} to reset articulated hand joints before first-person rendering. */
public interface BaFirstPersonHandModel {
    void ba$resetHandForFirstPerson(ModelPart arm, boolean hasSleeve);
}

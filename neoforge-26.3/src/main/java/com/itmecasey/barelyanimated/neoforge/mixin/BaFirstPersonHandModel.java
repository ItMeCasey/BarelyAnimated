package com.itmecasey.barelyanimated.neoforge.mixin;

import net.minecraft.client.model.geom.ModelPart;

/** Internal hook allowing {@link AvatarRendererMixin} to reset articulated hand joints before first-person rendering. */
interface BaFirstPersonHandModel {
    void ba$resetHandForFirstPerson(ModelPart arm, boolean hasSleeve);
}

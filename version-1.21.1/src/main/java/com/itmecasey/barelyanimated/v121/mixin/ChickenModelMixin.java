package com.itmecasey.barelyanimated.v121.mixin;

import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.v121.BaConfig;
import net.minecraft.client.model.ChickenModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds subtle wing breathing flutter and bounce to chickens. */
@Mixin(ChickenModel.class)
abstract class ChickenModelMixin {
    @Shadow @Final private ModelPart rightWing;
    @Shadow @Final private ModelPart leftWing;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V", at = @At("TAIL"))
    private void ba$animateChicken(Entity entity, float walkPos, float walkSpeed, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo info) {
        if (!BaConfig.mobAnimations.get() || !(entity instanceof LivingEntity le)) return;
        float intensity = BaConfig.intensityFactor();
        if (intensity <= 0.001F) return;
        MobAnimMath.Offsets off = MobAnimMath.sampleStandalone(ageInTicks, walkPos, walkSpeed, BaConfig.flinchAndDeath.get() ? le.hurtTime : 0.0F, entity.getUUID().hashCode());
        rightWing.zRot += off.armSwayZ() * 1.4F * intensity;
        leftWing.zRot -= off.armSwayZ() * 1.4F * intensity;
    }
}

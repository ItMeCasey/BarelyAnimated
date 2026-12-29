package com.itmecasey.barelyanimated.v120.mixin;

import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.v120.BaConfig;
import net.minecraft.client.model.CreeperModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds breathing bob, head tilt, and hurt recoil to creepers. */
@Mixin(CreeperModel.class)
abstract class CreeperModelMixin {
    @Shadow @Final private ModelPart head;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V", at = @At("HEAD"))
    private void ba$resetCreeper(Entity e, float a, float b, float c, float d, float f, CallbackInfo info) {
        head.zRot = head.getInitialPose().zRot;
        head.y = head.getInitialPose().y;
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V", at = @At("TAIL"))
    private void ba$animateCreeper(Entity entity, float walkPos, float walkSpeed, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo info) {
        if (!BaConfig.mobAnimations.get() || !(entity instanceof LivingEntity le)) return;
        float intensity = BaConfig.intensityFactor();
        if (intensity <= 0.001F) return;
        MobAnimMath.Offsets off = MobAnimMath.sampleStandalone(ageInTicks, walkPos, walkSpeed, BaConfig.flinchAndDeath.get() ? le.hurtTime : 0.0F, entity.getUUID().hashCode());
        head.xRot += off.headPitch() * intensity;
        head.zRot += off.headRoll() * intensity;
        head.y += off.bodyBobY() * 0.6F * intensity;
    }
}

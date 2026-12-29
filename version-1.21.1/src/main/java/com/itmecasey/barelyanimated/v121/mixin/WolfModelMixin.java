package com.itmecasey.barelyanimated.v121.mixin;

import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.v121.BaConfig;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.animal.Wolf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds breathing, head tilt, hurt recoil, and lively tail wag to wolves. */
@Mixin(WolfModel.class)
abstract class WolfModelMixin {
    @Shadow @Final private ModelPart head;
    @Shadow @Final private ModelPart tail;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/Wolf;FFFFF)V", at = @At("HEAD"))
    private void ba$resetWolf(Wolf e, float a, float b, float c, float d, float f, CallbackInfo info) {
        head.zRot = head.getInitialPose().zRot;
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/Wolf;FFFFF)V", at = @At("TAIL"))
    private void ba$animateWolf(Wolf entity, float walkPos, float walkSpeed, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo info) {
        if (!BaConfig.mobAnimations.get()) return;
        float intensity = BaConfig.intensityFactor();
        if (intensity <= 0.001F) return;
        int seed = entity.getUUID().hashCode();
        MobAnimMath.Offsets off = MobAnimMath.sampleQuadruped(ageInTicks, walkPos, walkSpeed, BaConfig.flinchAndDeath.get() ? entity.hurtTime : 0.0F, seed);
        head.xRot += off.headPitch() * 0.85F * intensity;
        head.zRot += off.headRoll() * 0.85F * intensity;
        tail.yRot += MobAnimMath.sampleTailWag(ageInTicks, walkSpeed, seed) * intensity;
    }
}

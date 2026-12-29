package com.itmecasey.barelyanimated.v121.mixin;

import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.v121.BaConfig;
import net.minecraft.client.model.IronGolemModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.animal.IronGolem;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds heavy breathing, head tilt, and hurt recoil to iron golems. */
@Mixin(IronGolemModel.class)
abstract class IronGolemModelMixin {
    @Shadow @Final private ModelPart head;
    @Shadow @Final private ModelPart rightArm;
    @Shadow @Final private ModelPart leftArm;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/IronGolem;FFFFF)V", at = @At("HEAD"))
    private void ba$resetGolem(IronGolem e, float a, float b, float c, float d, float f, CallbackInfo info) {
        head.zRot = head.getInitialPose().zRot;
        rightArm.zRot = rightArm.getInitialPose().zRot;
        leftArm.zRot = leftArm.getInitialPose().zRot;
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/IronGolem;FFFFF)V", at = @At("TAIL"))
    private void ba$animateGolem(IronGolem entity, float walkPos, float walkSpeed, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo info) {
        if (!BaConfig.mobAnimations.get()) return;
        float intensity = BaConfig.intensityFactor();
        if (intensity <= 0.001F) return;
        MobAnimMath.Offsets off = MobAnimMath.sampleStandalone(ageInTicks, walkPos, walkSpeed, BaConfig.flinchAndDeath.get() ? entity.hurtTime : 0.0F, entity.getUUID().hashCode());
        head.xRot += off.headPitch() * 0.7F * intensity;
        head.zRot += off.headRoll() * 0.7F * intensity;
        rightArm.zRot += off.armSwayZ() * 0.8F * intensity;
        leftArm.zRot -= off.armSwayZ() * 0.8F * intensity;
    }
}

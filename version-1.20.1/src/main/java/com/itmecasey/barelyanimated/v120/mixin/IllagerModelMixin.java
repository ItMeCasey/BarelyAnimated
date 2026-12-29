package com.itmecasey.barelyanimated.v120.mixin;

import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.v120.BaConfig;
import net.minecraft.client.model.IllagerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.monster.AbstractIllager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds breathing, stride bounce, head tilt, and hurt recoil to pillagers/vindicators/evokers. */
@Mixin(IllagerModel.class)
abstract class IllagerModelMixin {
    @Shadow @Final private ModelPart head;
    @Shadow @Final private ModelPart rightArm;
    @Shadow @Final private ModelPart leftArm;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/monster/AbstractIllager;FFFFF)V", at = @At("HEAD"))
    private void ba$resetIllager(AbstractIllager e, float a, float b, float c, float d, float f, CallbackInfo info) {
        head.zRot = head.getInitialPose().zRot;
        head.y = head.getInitialPose().y;
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/monster/AbstractIllager;FFFFF)V", at = @At("TAIL"))
    private void ba$animateIllager(AbstractIllager entity, float walkPos, float walkSpeed, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo info) {
        if (!BaConfig.mobAnimations.get()) return;
        float intensity = BaConfig.intensityFactor();
        if (intensity <= 0.001F) return;
        MobAnimMath.Offsets off = MobAnimMath.sampleStandalone(ageInTicks, walkPos, walkSpeed, BaConfig.flinchAndDeath.get() ? entity.hurtTime : 0.0F, entity.getUUID().hashCode());
        head.xRot += off.headPitch() * intensity;
        head.zRot += off.headRoll() * intensity;
        head.y += off.bodyBobY() * intensity;
        rightArm.zRot += off.armSwayZ() * intensity;
        leftArm.zRot -= off.armSwayZ() * intensity;
    }
}

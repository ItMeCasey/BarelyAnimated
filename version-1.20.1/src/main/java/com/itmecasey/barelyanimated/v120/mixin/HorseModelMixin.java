package com.itmecasey.barelyanimated.v120.mixin;

import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.v120.BaConfig;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds breathing, head tilt, stride bounce, grazing dips, and tail sway to horses, donkeys, and mules. */
@Mixin(HorseModel.class)
abstract class HorseModelMixin {
    @Shadow @Final protected ModelPart body;
    @Shadow @Final protected ModelPart headParts;
    @Shadow @Final private ModelPart tail;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/horse/AbstractHorse;FFFFF)V", at = @At("HEAD"))
    private void ba$resetHorse(AbstractHorse e, float a, float b, float c, float d, float f, CallbackInfo info) {
        headParts.zRot = headParts.getInitialPose().zRot;
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/horse/AbstractHorse;FFFFF)V", at = @At("TAIL"))
    private void ba$animateHorse(AbstractHorse entity, float walkPos, float walkSpeed, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo info) {
        if (!BaConfig.mobAnimations.get()) return;
        float intensity = BaConfig.intensityFactor();
        if (intensity <= 0.001F) return;
        int seed = entity.getUUID().hashCode();
        MobAnimMath.Offsets off = MobAnimMath.sampleQuadruped(ageInTicks, walkPos, walkSpeed, BaConfig.flinchAndDeath.get() ? entity.hurtTime : 0.0F, seed);
        headParts.xRot += (off.headPitch() * 0.65F + MobAnimMath.sampleGrazingDip(ageInTicks, walkSpeed, seed) * 0.65F) * intensity;
        headParts.zRot += off.headRoll() * 0.65F * intensity;
        body.xRot += off.bodyPitch() * 0.55F * intensity;
        body.y += off.bodyBobY() * 0.55F * intensity;
        headParts.y += off.bodyBobY() * 0.55F * intensity;
        tail.yRot += MobAnimMath.sampleTailWag(ageInTicks, walkSpeed, seed) * 0.7F * intensity;
    }
}

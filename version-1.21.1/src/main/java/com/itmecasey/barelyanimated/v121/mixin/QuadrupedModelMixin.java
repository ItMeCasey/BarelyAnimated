package com.itmecasey.barelyanimated.v121.mixin;

import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.v121.BaConfig;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Quadruped mob breathing, gait bounce, and periodic grazing head-dip (1.21.1). */
@Mixin(QuadrupedModel.class)
abstract class QuadrupedModelMixin<T extends Entity> {
    @Shadow @Final protected ModelPart head;
    @Shadow @Final protected ModelPart body;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V", at = @At("TAIL"))
    private void ba$animate(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo info) {
        if (!BaConfig.mobAnimations.get() || !(entity instanceof LivingEntity le)) {
            return;
        }
        float intensity = BaConfig.intensityFactor();
        MobAnimMath.Offsets p = MobAnimMath.sampleQuadruped(ageInTicks, limbSwing, limbSwingAmount, le.hurtTime, entity.getUUID().hashCode());
        body.y += p.bodyBobY() * intensity;
        body.xRot += p.bodyPitch() * intensity;
        body.zRot += p.bodyRoll() * intensity;
        head.xRot += (p.headPitch() + MobAnimMath.sampleGrazingDip(ageInTicks, limbSwingAmount, entity.getUUID().hashCode())) * intensity;
        head.zRot += p.headRoll() * intensity;
    }
}

package com.itmecasey.barelyanimated.v120.mixin;

import com.itmecasey.barelyanimated.JointSolver;
import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.v120.BaConfig;
import com.itmecasey.barelyanimated.v120.client.SegmentedLimbs;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Biped mob breathing, walk bounce, flinch, and segmented elbows/knees (1.21.1). */
@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Unique
    private boolean ba$init;
    @Unique
    private boolean ba$segActive;
    @Unique
    private List<ModelPart.Cube> ba$oRA, ba$oLA, ba$oRL, ba$oLL;
    @Unique
    private List<ModelPart.Cube> ba$uRA, ba$uLA, ba$uRL, ba$uLL;
    @Unique
    private ModelPart ba$rf, ba$lf, ba$rs, ba$ls;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void ba$animate(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo info) {
        if ((Object) this instanceof PlayerModel) {
            return;
        }
        if (!BaConfig.mobAnimations.get()) {
            if (ba$segActive) {
                ba$toggle((HumanoidModel<?>) (Object) this, false);
            }
            return;
        }
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        float intensity = BaConfig.intensityFactor();
        MobAnimMath.Offsets p = MobAnimMath.sampleBiped(ageInTicks, limbSwing, limbSwingAmount, entity.hurtTime, entity.getUUID().hashCode());
        model.body.xRot += p.bodyPitch() * intensity;
        model.body.yRot += p.bodyYaw() * intensity;
        model.body.zRot += p.bodyRoll() * intensity;
        model.head.xRot += p.headPitch() * intensity;
        model.head.zRot += p.headRoll() * intensity;
        model.hat.xRot = model.head.xRot;
        model.hat.yRot = model.head.yRot;
        model.hat.zRot = model.head.zRot;
        model.rightArm.zRot += p.armSwayZ() * intensity;
        model.leftArm.zRot -= p.armSwayZ() * intensity;

        if (!SegmentedLimbs.enabled()) {
            if (ba$segActive) ba$toggle(model, false);
            return;
        }
        if (!ba$init) {
            ba$oRA = ((ModelPartAccessor) (Object) model.rightArm).ba$cubes();
            ba$oLA = ((ModelPartAccessor) (Object) model.leftArm).ba$cubes();
            ba$oRL = ((ModelPartAccessor) (Object) model.rightLeg).ba$cubes();
            ba$oLL = ((ModelPartAccessor) (Object) model.leftLeg).ba$cubes();
            if (ba$oRA.isEmpty() || ba$oLA.isEmpty() || ba$oRL.isEmpty() || ba$oLL.isEmpty()) return;
            float ay = (ba$oRA.get(0).minY + ba$oRA.get(0).maxY) * 0.5F;
            float ly = (ba$oRL.get(0).minY + ba$oRL.get(0).maxY) * 0.5F;
            var sRA = SegmentedLimbs.splitCubes(ba$oRA, ay);
            var sLA = SegmentedLimbs.splitCubes(ba$oLA, ay);
            var sRL = SegmentedLimbs.splitCubes(ba$oRL, ly);
            var sLL = SegmentedLimbs.splitCubes(ba$oLL, ly);
            ba$rf = SegmentedLimbs.createJoint(sRA.lower(), Map.of(), ay);
            ba$lf = SegmentedLimbs.createJoint(sLA.lower(), Map.of(), ay);
            ba$rs = SegmentedLimbs.createJoint(sRL.lower(), Map.of(), ly);
            ba$ls = SegmentedLimbs.createJoint(sLL.lower(), Map.of(), ly);
            ba$attach(model.rightArm, "ba_m_rf", ba$rf);
            ba$attach(model.leftArm, "ba_m_lf", ba$lf);
            ba$attach(model.rightLeg, "ba_m_rs", ba$rs);
            ba$attach(model.leftLeg, "ba_m_ls", ba$ls);
            ba$uRA = sRA.upper();
            ba$uLA = sLA.upper();
            ba$uRL = sRL.upper();
            ba$uLL = sLL.upper();
            ((ModelPartAccessor) (Object) model.rightArm).ba$setCubes(ba$uRA);
            ((ModelPartAccessor) (Object) model.leftArm).ba$setCubes(ba$uLA);
            ((ModelPartAccessor) (Object) model.rightLeg).ba$setCubes(ba$uRL);
            ((ModelPartAccessor) (Object) model.leftLeg).ba$setCubes(ba$uLL);
            ba$init = true;
            ba$segActive = true;
        } else if (!ba$segActive) {
            ba$toggle(model, true);
        }
        JointSolver.Angles a = JointSolver.sampleLocomotion(limbSwing, limbSwingAmount, false, false, false, false).scale(intensity);
        ba$rf.setRotation(Mth.clamp(a.rightElbowX(), -1.6F, 0.2F), 0.0F, 0.0F);
        ba$lf.setRotation(Mth.clamp(a.leftElbowX(), -1.6F, 0.2F), 0.0F, 0.0F);
        ba$rs.setRotation(Mth.clamp(a.rightKneeX(), 0.0F, 1.8F), 0.0F, 0.0F);
        ba$ls.setRotation(Mth.clamp(a.leftKneeX(), 0.0F, 1.8F), 0.0F, 0.0F);
    }

    @Unique
    private void ba$toggle(HumanoidModel<?> model, boolean on) {
        if (!ba$init) return;
        ba$segActive = on;
        ba$rf.visible = on; ba$lf.visible = on; ba$rs.visible = on; ba$ls.visible = on;
        ((ModelPartAccessor) (Object) model.rightArm).ba$setCubes(on ? ba$uRA : ba$oRA);
        ((ModelPartAccessor) (Object) model.leftArm).ba$setCubes(on ? ba$uLA : ba$oLA);
        ((ModelPartAccessor) (Object) model.rightLeg).ba$setCubes(on ? ba$uRL : ba$oRL);
        ((ModelPartAccessor) (Object) model.leftLeg).ba$setCubes(on ? ba$uLL : ba$oLL);
    }

    @Unique
    private static void ba$attach(ModelPart parent, String name, ModelPart child) {
        ModelPartAccessor acc = (ModelPartAccessor) (Object) parent;
        Map<String, ModelPart> next = new HashMap<>(acc.ba$children());
        next.put(name, child);
        acc.ba$setChildren(next);
    }
}

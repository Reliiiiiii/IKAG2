package com.underworld.mod.client;

import com.underworld.mod.NpcEntity;
import com.underworld.mod.core.AnimationController;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;

public class NpcModel extends PlayerEntityModel<NpcEntity> {
   public NpcModel(ModelPart root) { super(root, false); }

   @Override
   public void setAngles(NpcEntity e, float limbAngle, float limbDistance, float time, float headYaw, float headPitch) {
      riding = e.sitting();
      super.setAngles(e, limbAngle, limbDistance, time, headYaw, headPitch);
      float now = e.age + MinecraftClient.getInstance().getTickDelta();
      AnimationController.Pose p = AnimationController.pose(e.gesture(), now - e.gestureStart, now, e.getId() % 100);
      head.pitch += p.headPitch;
      head.yaw += p.headYaw;
      head.roll = p.headRoll;
      body.pitch += p.bodyPitch;
      body.yaw += p.bodyYaw;
      rightArm.pitch += p.rightPitch;
      rightArm.roll += p.rightRoll;
      leftArm.pitch += p.leftPitch;
      leftArm.roll += p.leftRoll;
      hat.copyTransform(head);
      jacket.copyTransform(body);
      rightSleeve.copyTransform(rightArm);
      leftSleeve.copyTransform(leftArm);
      rightPants.copyTransform(rightLeg);
      leftPants.copyTransform(leftLeg);
   }
}

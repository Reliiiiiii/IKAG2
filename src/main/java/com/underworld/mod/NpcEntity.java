package com.underworld.mod;

import com.underworld.mod.core.AnimationController.Gesture;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** A temporary body for a simulated resident. The resident is saved in SimState; the body never is. */
public class NpcEntity extends PathAwareEntity {
   private static final TrackedData<Integer> SKIN = DataTracker.registerData(NpcEntity.class, TrackedDataHandlerRegistry.INTEGER);
   private static final TrackedData<Integer> GESTURE = DataTracker.registerData(NpcEntity.class, TrackedDataHandlerRegistry.INTEGER);
   private static final TrackedData<Integer> GESTURE_SEQ = DataTracker.registerData(NpcEntity.class, TrackedDataHandlerRegistry.INTEGER);
   private static final TrackedData<Boolean> SITTING = DataTracker.registerData(NpcEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

   public int npcId;
   public PlayerEntity talker;
   public int greetCooldown;
   /** Client only: when the current gesture began. */
   public int gestureStart;
   private int seenSeq;

   public NpcEntity(EntityType<? extends PathAwareEntity> type, World world) {
      super(type, world);
      setInvulnerable(true);
   }

   @Override
   protected void initDataTracker() {
      super.initDataTracker();
      dataTracker.startTracking(SKIN, 0);
      dataTracker.startTracking(GESTURE, 0);
      dataTracker.startTracking(GESTURE_SEQ, 0);
      dataTracker.startTracking(SITTING, false);
   }

   public int skin() { return dataTracker.get(SKIN); }
   public void skin(int v) { dataTracker.set(SKIN, v); }
   public boolean sitting() { return dataTracker.get(SITTING); }

   public void sit(boolean v) {
      dataTracker.set(SITTING, v);
      setNoGravity(v);
      noClip = v;
   }

   public void play(Gesture g) {
      dataTracker.set(GESTURE, g.ordinal());
      dataTracker.set(GESTURE_SEQ, dataTracker.get(GESTURE_SEQ) + 1);
   }

   public Gesture gesture() {
      return Gesture.values()[dataTracker.get(GESTURE)];
   }

   @Override
   public void tick() {
      super.tick();
      if (getWorld().isClient) {
         int seq = dataTracker.get(GESTURE_SEQ);
         if (seq != seenSeq) {
            seenSeq = seq;
            gestureStart = age;
         }
         return;
      }
      if (greetCooldown > 0) greetCooldown--;
      if (talker != null) {
         if (talker.isRemoved() || squaredDistanceTo(talker) > 64) {
            talker = null;
            return;
         }
         getNavigation().stop();
         getLookControl().lookAt(talker, 30f, 30f);
         float yaw = (float) Math.toDegrees(Math.atan2(talker.getZ() - getZ(), talker.getX() - getX())) - 90f;
         setYaw(yaw);
         setBodyYaw(yaw);
         setHeadYaw(yaw);
      }
   }

   @Override
   protected ActionResult interactMob(PlayerEntity player, Hand hand) {
      if (hand == Hand.MAIN_HAND && player instanceof ServerPlayerEntity sp && npcId > 0) Game.openDialogue(sp, this);
      return ActionResult.success(getWorld().isClient);
   }

   @Override
   public boolean shouldSave() { return false; }

   @Override
   public boolean isPushable() { return talker == null && !sitting(); }
}

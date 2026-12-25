package com.underworld.mod.core;

/** Turns a gesture and its age into joint rotations (radians). No Minecraft types, so it can be tested alone. */
public final class AnimationController {
   private AnimationController() {}

   public enum Gesture {
      NONE(0), GREET(40), TALK(70), EXPLAIN(70), NOD(30), SHAKE(30), HAPPY(45), ANGRY(50), NERVOUS(60), CONFUSED(50), EAT(60);
      public final int ticks;
      Gesture(int ticks) { this.ticks = ticks; }
   }

   public static final class Pose {
      public float headPitch, headYaw, headRoll, bodyPitch, bodyYaw, rightPitch, rightRoll, leftPitch, leftRoll;
   }

   private static float sin(float v) { return (float) Math.sin(v); }

   /** @param time entity age in ticks, @param age ticks since the gesture started */
   public static Pose pose(Gesture g, float age, float time, int seed) {
      Pose p = new Pose();
      float t = time + seed * 37;
      // idle layer: breathing, weight shift, an occasional glance
      p.rightRoll = 0.04f + sin(t * 0.07f) * 0.02f;
      p.leftRoll = -p.rightRoll;
      p.bodyYaw = sin(t * 0.021f) * 0.03f;
      float glance = sin(t * 0.013f);
      p.headYaw = Math.abs(glance) > 0.9f ? Math.signum(glance) * (Math.abs(glance) - 0.9f) * 3f : 0;
      if (g == Gesture.NONE || age < 0 || age >= g.ticks) return p;
      float w = Math.min(1f, Math.min(age / 6f, (g.ticks - age) / 6f)); // ease in and out
      switch (g) {
         case GREET -> { p.rightPitch = -2.7f * w; p.rightRoll += (0.25f + sin(age * 0.7f) * 0.35f) * w; p.headRoll = 0.1f * w; }
         case TALK -> { p.rightPitch = (-0.6f + sin(age * 0.45f) * 0.3f) * w; p.leftPitch = (-0.25f + sin(age * 0.3f + 2) * 0.2f) * w;
                        p.headPitch = sin(age * 0.35f) * 0.08f * w; }
         case EXPLAIN -> { p.rightPitch = -0.9f * w; p.leftPitch = -0.9f * w; float open = (0.3f + sin(age * 0.25f) * 0.2f) * w;
                           p.rightRoll += open; p.leftRoll -= open; p.headRoll = sin(age * 0.15f) * 0.08f * w; }
         case NOD -> p.headPitch = sin(age * 0.6f) * 0.3f * w;
         case SHAKE -> p.headYaw = sin(age * 0.7f) * 0.45f * w;
         case HAPPY -> { float up = -2.3f * w; p.rightPitch = up; p.leftPitch = up; p.rightRoll += 0.35f * w; p.leftRoll -= 0.35f * w;
                         p.headPitch = (-0.2f + sin(age * 0.8f) * 0.1f) * w; }
         case ANGRY -> { p.bodyPitch = 0.15f * w; p.headPitch = 0.2f * w; p.headYaw = sin(age * 1.1f) * 0.12f * w;
                         p.rightPitch = (-1.3f + sin(age * 0.9f) * 0.5f) * w; p.leftPitch = -0.3f * w; p.leftRoll -= 0.3f * w; }
         case NERVOUS -> { p.rightPitch = -0.8f * w; p.leftPitch = -0.8f * w; p.rightRoll -= 0.35f * w; p.leftRoll += 0.35f * w;
                           p.headYaw = sin(age * 0.3f) * 0.6f * w; p.headPitch = 0.15f * w; p.bodyYaw += sin(age * 1.6f) * 0.04f * w; }
         case CONFUSED -> { p.headRoll = 0.35f * w; p.rightPitch = -2.2f * w; p.rightRoll -= (0.45f + sin(age * 0.8f) * 0.08f) * w; }
         case EAT -> { p.rightPitch = (-1.1f - Math.max(0, sin(age * 0.35f)) * 0.6f) * w; p.rightRoll -= 0.3f * w; p.headPitch = 0.12f * w; }
         default -> {}
      }
      return p;
   }
}

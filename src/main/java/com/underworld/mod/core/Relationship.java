package com.underworld.mod.core;

public final class Relationship {
   public double familiarity;
   public double trust;
   public double affection;
   public double respect;
   public double conflict;

   public void interact(double quality) {
      this.familiarity = Npc.clamp(this.familiarity + 2.0);
      this.affection = Npc.clamp(this.affection + quality * 2.0);
      this.trust = Npc.clamp(this.trust + quality);
      this.respect = Npc.clamp(this.respect + quality * 0.5);
      this.conflict = Npc.clamp(this.conflict + (quality < 0.0 ? -quality * 5.0 : -0.5));
   }

   public Relationship.Level level() {
      if (this.conflict > 30.0) {
         return Relationship.Level.RIVAL;
      } else {
         double bond = (this.affection + this.trust) / 2.0;
         if (this.familiarity >= 60.0 && bond >= 55.0) {
            return Relationship.Level.BEST_FRIEND;
         } else if (this.familiarity >= 40.0 && bond >= 35.0) {
            return Relationship.Level.CLOSE_FRIEND;
         } else if (this.familiarity >= 20.0 && bond >= 15.0) {
            return Relationship.Level.FRIEND;
         } else {
            return this.familiarity >= 6.0 ? Relationship.Level.ACQUAINTANCE : Relationship.Level.STRANGER;
         }
      }
   }

   public static enum Level {
      STRANGER,
      ACQUAINTANCE,
      FRIEND,
      CLOSE_FRIEND,
      BEST_FRIEND,
      RIVAL;
   }
}

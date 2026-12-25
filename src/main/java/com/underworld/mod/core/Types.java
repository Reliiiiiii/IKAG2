package com.underworld.mod.core;

public final class Types {
   private Types() {
   }

   public static enum Activity {
      SLEEP,
      HOME,
      COMMUTE_WORK,
      WORK,
      BREAK,
      LEISURE,
      DINING;
   }

   public static enum Job {
      OFFICE(360, 120, 360, 420, 660, 1020),
      SHOPKEEPER(420, 120, 420, 480, 720, 990),
      STUDENT(420, 90, 300, 360, 540, 990),
      WAREHOUSE(300, 90, 360, 390, 630, 1000),
      RESTAURANT(480, 120, 360, 390, 840, 960),
      POLICE(360, 60, 360, 420, 660, 1000),
      NIGHT(900, 420, 660, 720, 900, 1020),
      UNEMPLOYED(540, -1, -1, -1, -1, 960),
      RETIRED(360, -1, -1, -1, -1, 900);

      public final int wake;
      public final int workStart;
      public final int breakStart;
      public final int breakEnd;
      public final int workEnd;
      public final int bed;

      private Job(int wake, int ws, int bs, int be, int we, int bed) {
         this.wake = wake;
         this.workStart = ws;
         this.breakStart = bs;
         this.breakEnd = be;
         this.workEnd = we;
         this.bed = bed;
      }

      public Types.Activity activityAt(int minuteOfDay, int personalOffset) {
         int t = Math.floorMod(minuteOfDay - this.wake - personalOffset, 1440);
         if (t >= this.bed) {
            return Types.Activity.SLEEP;
         } else if (this.workStart >= 0) {
            if (t < this.workStart - 45) {
               return Types.Activity.HOME;
            } else if (t < this.workStart) {
               return Types.Activity.COMMUTE_WORK;
            } else if (t >= this.breakStart && t < this.breakEnd) {
               return Types.Activity.BREAK;
            } else if (t < this.workEnd) {
               return Types.Activity.WORK;
            } else {
               return t > this.bed - 180 ? Types.Activity.HOME : Types.Activity.LEISURE;
            }
         } else {
            return t >= 90 && t <= this.bed - 180 ? Types.Activity.LEISURE : Types.Activity.HOME;
         }
      }
   }

   public static enum Mood {
      NEUTRAL,
      HAPPY,
      SAD,
      ANGRY,
      TIRED,
      FRUSTRATED,
      RELAXED;
   }

   public static enum Pizza {
      MARGHERITA(3, 9),
      PEPPERONI(4, 11),
      MUSHROOM(4, 10),
      VEGGIE(4, 10);

      public final int cost;
      public final int basePrice;

      private Pizza(int cost, int basePrice) {
         this.cost = cost;
         this.basePrice = basePrice;
      }
   }

   public static enum Trait {
      FRIENDLY,
      SHY,
      IMPATIENT,
      PATIENT,
      HARDWORKING,
      LAZY,
      SUSPICIOUS,
      TRUSTING,
      GENEROUS,
      GREEDY,
      EXTROVERTED,
      INTROVERTED;
   }
}

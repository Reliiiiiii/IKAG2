package com.underworld.mod.core;

/** Skin chosen only from saved data (id, job), so it is the same after every reload. */
public final class Appearance {
   private Appearance() {}

   public static final String[] SKINS = {"civilian_1", "civilian_2", "civilian_3", "civilian_4", "customer_1", "customer_2",
      "employee_1", "employee_2", "police_1", "police_2", "mechanic_1", "mechanic_2", "criminal_1", "owner_1", "office_1", "office_2"};

   public static int skin(Simulation s, int id) {
      Npc n = s.npc(id);
      if (id == s.underground.contact) return 12;
      return switch (n.job) {
         case POLICE -> 8 + (id / 10) % 2;
         case RESTAURANT -> 6 + (id / 10) % 2;
         case WAREHOUSE -> 10 + (id / 10) % 2;
         case SHOPKEEPER -> 13;
         case OFFICE -> 14 + (id / 4) % 2;
         default -> id % 6;
      };
   }
}

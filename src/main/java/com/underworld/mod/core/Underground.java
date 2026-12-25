package com.underworld.mod.core;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class Underground {
   public static final List<Underground.Mission> STORY = List.of(
      new Underground.Mission("Extra Toppings", "Vic: 'This box goes to the warehouse. Don't open it.'", CityPlan.Kind.WAREHOUSE, 120, 20),
      new Underground.Mission("Night Delivery", "Vic: 'Someone at the bar is waiting. Be discreet.'", CityPlan.Kind.BAR, 200, 30),
      new Underground.Mission("Under Their Noses", "Vic: 'Drop it in the park by the offices.'", CityPlan.Kind.PARK, 350, 40)
   );
   public int contact;
   public int stage;
   public boolean active;
   public double suspicion;
   public final List<Underground.Sighting> pending = new ArrayList<>();

   public boolean contactAvailable(Simulation s) {
      int m = s.minuteOfDay();
      return m >= 1320 || m < 120;
   }

   public String accept(Simulation s, int playerLot) {
      if (this.stage >= STORY.size()) {
         return "Vic has nothing more for you.";
      } else if (this.active) {
         return "You already have a job.";
      } else if (this.contactAvailable(s) && playerLot == s.city.first(CityPlan.Kind.HIDEOUT).id()) {
         this.active = true;
         return STORY.get(this.stage).briefing();
      } else {
         return "Vic is only at the hideout between 22:00 and 02:00.";
      }
   }

   public String deliver(Simulation s, int playerLot) {
      if (!this.active) {
         return "You have nothing to deliver.";
      } else {
         Underground.Mission m = STORY.get(this.stage);
         if (playerLot >= 0 && s.city.lots.get(playerLot).kind() == m.destination()) {
            this.active = false;
            this.stage++;
            s.shop.cash = s.shop.cash + m.reward();
            int door = s.door(playerLot);

            for (Npc n : s.npcs) {
               if (n.node == door && n.activity != Types.Activity.SLEEP && n.id != this.contact) {
                  double p = n.has(Types.Trait.SUSPICIOUS) ? 0.9 : (n.has(Types.Trait.TRUSTING) ? 0.2 : 0.5);
                  if (n.job == Types.Job.POLICE) {
                     p = 1.0;
                  }

                  if (s.relation(0, n.id).level().ordinal() >= Relationship.Level.FRIEND.ordinal() && n.job != Types.Job.POLICE) {
                     p *= 0.3;
                  }

                  if (s.rng.chance(p)) {
                     n.remember("saw_delivery", 8, s.minute, 5);
                     this.pending.add(new Underground.Sighting(s.minute + (long)(n.job == Types.Job.POLICE ? 0 : 60), n.id));
                  }
               }
            }

            return m.title() + " complete. +" + m.reward();
         } else {
            return "This isn't the drop.";
         }
      }
   }

   void investigate(Simulation s) {
      Iterator<Underground.Sighting> it = this.pending.iterator();

      while (it.hasNext()) {
         if (it.next().reportAt() <= s.minute) {
            this.suspicion = Npc.clamp(this.suspicion + (double)STORY.get(Math.max(0, this.stage - 1)).risk());
            it.remove();
         }
      }

      if (this.suspicion >= 75.0) {
         s.shop.cash -= 250;
         s.shop.reputation = Npc.clamp(s.shop.reputation - 15.0);
         this.suspicion = 30.0;
      }
   }

   public static record Mission(String title, String briefing, CityPlan.Kind destination, int reward, int risk) {
   }

   public static record Sighting(long reportAt, int witness) {
   }
}

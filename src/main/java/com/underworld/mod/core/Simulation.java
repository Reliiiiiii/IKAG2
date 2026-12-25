package com.underworld.mod.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class Simulation {
   public static final int PLAYER = 0;
   static final double WALK_SPEED = 4.0;
   public final CityPlan city = new CityPlan();
   public final List<Npc> npcs = new ArrayList<>();
   public final Shop shop = new Shop();
   public final Underground underground = new Underground();
   final Map<Long, Relationship> relations = new TreeMap<>();
   public final Set<Long> blockedEdges = new HashSet<>();
   public Rng rng;
   public long minute = 360L;

   Simulation(long seed) {
      this.rng = new Rng(seed);
   }

   public static Simulation create(long seed, int population) {
      Simulation s = new Simulation(seed);
      String[] names = new String[]{
         "Daniel",
         "Marcus",
         "Priya",
         "Elena",
         "Tomas",
         "Yuki",
         "Amara",
         "Leo",
         "Nadia",
         "Oscar",
         "Ines",
         "Ravi",
         "Mira",
         "Felix",
         "Sana",
         "Jonah",
         "Dewi",
         "Hugo",
         "Lena",
         "Bima"
      };
      String[] surnames = new String[]{"Ward", "Okafor", "Santos", "Novak", "Hale", "Kim", "Moreau", "Reyes"};
      Types.Job[] jobs = new Types.Job[]{
         Types.Job.OFFICE,
         Types.Job.WAREHOUSE,
         Types.Job.SHOPKEEPER,
         Types.Job.STUDENT,
         Types.Job.OFFICE,
         Types.Job.RESTAURANT,
         Types.Job.POLICE,
         Types.Job.UNEMPLOYED,
         Types.Job.RETIRED,
         Types.Job.NIGHT
      };
      List<CityPlan.Lot> homes = new ArrayList<>(s.city.ofKind(CityPlan.Kind.APARTMENT));
      homes.addAll(s.city.ofKind(CityPlan.Kind.HOUSE));

      for (int i = 0; i < population; i++) {
         Npc n = new Npc();
         n.id = i + 1;
         n.name = names[i % names.length] + " " + surnames[(i + i / names.length) % surnames.length];
         n.job = jobs[i % jobs.length];
         n.age = n.job == Types.Job.STUDENT ? 18 + s.rng.nextInt(6) : (n.job == Types.Job.RETIRED ? 65 + s.rng.nextInt(15) : 23 + s.rng.nextInt(35));
         Types.Trait[] all = Types.Trait.values();

         while (n.traits.size() < 3) {
            Types.Trait t = all[s.rng.nextInt(all.length)];
            if (!n.has(all[t.ordinal() ^ 1])) {
               n.traits.add(t);
            }
         }

         n.favourite = Types.Pizza.values()[s.rng.nextInt(Types.Pizza.values().length)];
         n.home = homes.get(i % homes.size()).id();
         n.work = s.workplaceFor(n.job, n.home, i);
         n.scheduleOffset = s.rng.nextInt(41) - 20;
         n.node = n.destination = s.door(n.home);
         n.money = 40 + s.rng.nextInt(120);
         n.hunger = (double)(20 + s.rng.nextInt(40));
         s.npcs.add(n);
      }

      s.underground.contact = 10;
      return s;
   }

   private int workplaceFor(Types.Job job, int home, int i) {
      CityPlan.Kind k = switch (job) {
         case OFFICE, STUDENT -> CityPlan.Kind.OFFICE;
         case WAREHOUSE -> CityPlan.Kind.WAREHOUSE;
         case SHOPKEEPER, RESTAURANT -> CityPlan.Kind.SHOP;
         case POLICE -> CityPlan.Kind.POLICE;
         case NIGHT -> CityPlan.Kind.BAR;
         default -> null;
      };
      if (k == null) {
         return home;
      } else {
         List<CityPlan.Lot> l = this.city.ofKind(k);
         return l.get(i % l.size()).id();
      }
   }

   public int door(int lot) {
      return this.city.lots.get(lot).door();
   }

   public Npc npc(int id) {
      return this.npcs.get(id - 1);
   }

   public long day() {
      return this.minute / 1440L;
   }

   public int minuteOfDay() {
      return (int)(this.minute % 1440L);
   }

   public Relationship relation(int a, int b) {
      return this.relations.computeIfAbsent(CityPlan.edgeKey(a, b), k -> new Relationship());
   }

   public void step() {
      this.minute++;

      for (Npc n : this.npcs) {
         n.tickNeeds(this.minute);
         this.decide(n);
         this.move(n);
      }

      this.serve();
      if (this.minute % 15L == 0L) {
         this.socialise();
      }

      if (this.minute % 30L == 0L) {
         this.underground.investigate(this);
      }

      if (this.minuteOfDay() == 0) {
         this.endOfDay();
      }
   }

   private Shop.Order orderOf(int npc) {
      return this.shop.orders.stream().filter(o -> o.customer == npc).findFirst().orElse(null);
   }

   private void decide(Npc n) {
      if (this.orderOf(n.id) == null) {
         Types.Activity planned = n.job.activityAt(this.minuteOfDay(), n.scheduleOffset);
         Shop.Staff staff = this.shop.staffFor(n.id);
         if (n.activity != Types.Activity.DINING || planned == Types.Activity.SLEEP || !this.shop.isOpen(this.minuteOfDay())) {
            n.activity = planned;

            int lot = switch (planned) {
               case COMMUTE_WORK, WORK -> n.work;
               case BREAK -> n.work;
               case LEISURE -> this.leisureSpot(n);
               default -> n.home;
            };
            if (staff == null && this.wantsPizza(n)) {
               n.activity = Types.Activity.DINING;
               lot = this.city.first(CityPlan.Kind.PIZZA).id();
            } else if ((planned == Types.Activity.BREAK || planned == Types.Activity.HOME) && n.hunger > 55.0) {
               n.hunger = 10.0;
               n.lastMeal = this.minute;
            }

            this.goTo(n, this.door(lot));
         } else if (n.node == n.destination) {
            this.placeOrder(n);
         }
      }
   }

   private int leisureSpot(Npc n) {
      List<CityPlan.Lot> spots = new ArrayList<>(this.city.ofKind(CityPlan.Kind.PARK));
      if (n.has(Types.Trait.EXTROVERTED)) {
         spots.addAll(this.city.ofKind(CityPlan.Kind.BAR));
      }

      return n.has(Types.Trait.INTROVERTED) ? n.home : spots.get(Math.floorMod(this.day() + (long)n.id, spots.size())).id();
   }

   private boolean wantsPizza(Npc n) {
      boolean free = n.activity == Types.Activity.BREAK || n.activity == Types.Activity.LEISURE;
      if (!free || !this.shop.isOpen(this.minuteOfDay()) || n.hunger < 50.0 || this.minute - n.lastMeal < 240L) {
         return false;
      } else if (!this.shop.enabled.contains(n.favourite) && this.shop.enabled.isEmpty()) {
         return false;
      } else {
         int price = this.shop.price.getOrDefault(n.favourite, Integer.valueOf(10));
         if (n.money < price) {
            return false;
         } else {
            double p = 0.01 + this.shop.reputation / 4000.0 + (double)n.loyalty / 2000.0;
            p *= Math.min(1.0, (double)n.favourite.basePrice / (double)price);
            p /= 1.0 + this.city.distance(n.node, this.door(this.city.first(CityPlan.Kind.PIZZA).id())) / 200.0;
            if (n.remembers("walkout") || n.remembers("bad_meal")) {
               p *= 0.3;
            }

            return this.rng.chance(p);
         }
      }
   }

   private void placeOrder(Npc n) {
      Types.Pizza choice = null;

      for (Types.Pizza p : this.shop.enabled) {
         if (this.shop.stock.get(p) > 0 && this.shop.price.get(p) <= n.money && (choice == null || p == n.favourite)) {
            choice = p;
         }
      }

      if (choice == null) {
         this.shop.recordWalkout();
         this.giveUp(n);
      } else {
         Shop.Order o = new Shop.Order();
         o.customer = n.id;
         o.pizza = choice;
         o.price = this.shop.price.get(choice);
         o.cost = choice.cost;
         this.shop.stock.merge(choice, Integer.valueOf(-1), Integer::sum);
         this.shop.orders.add(o);
      }
   }

   private void giveUp(Npc n) {
      n.feel(Types.Mood.FRUSTRATED, this.minute, 180);
      n.remember("walkout", 6, this.minute, 3);
      n.loyalty = Math.max(0, n.loyalty - 10);
      n.lastMeal = this.minute;
      n.activity = Types.Activity.LEISURE;
      this.relation(0, n.id).interact(-1.0);
   }

   public void cook(double skill, int effort) {
      for (Shop.Order o : this.shop.orders) {
         if (o.state == Shop.State.WAITING) {
            o.cookProgress += effort;
            if (o.cookProgress >= 100) {
               o.quality = Npc.clamp(50.0 + skill * 10.0 + (double)(this.shop.cleanliness - 70) * 0.5);
               o.state = Shop.State.EATING;
               this.shop.cleanliness = Math.max(0, this.shop.cleanliness - 1);
            }

            return;
         }
      }
   }

   public void clean(int amount) {
      this.shop.cleanliness = Math.min(100, this.shop.cleanliness + amount);
   }

   public boolean onDuty(Shop.Staff s) {
      Npc n = this.npc(s.npc);
      return n.activity == Types.Activity.WORK && n.node == n.destination;
   }

   private void serve() {
      for (Shop.Staff s : this.shop.staff) {
         if (this.onDuty(s)) {
            Npc n = this.npc(s.npc);
            double efficiency = (0.5 + n.energy / 200.0)
               * (n.has(Types.Trait.HARDWORKING) ? 1.25 : (n.has(Types.Trait.LAZY) ? 0.75 : 1.0))
               * (1.0 - n.stress / 300.0);
            if (this.shop.orders.stream().anyMatch(ox -> ox.state == Shop.State.WAITING)) {
               this.cook((double)s.skill, (int)Math.round(8.0 * efficiency));
            } else if (this.minute % 10L == 0L) {
               this.clean(1);
            }
         }
      }

      Iterator<Shop.Order> it = this.shop.orders.iterator();

      while (it.hasNext()) {
         Shop.Order o = it.next();
         Npc n = this.npc(o.customer);
         if (o.state == Shop.State.WAITING) {
            if (++o.waited > n.patienceMinutes()) {
               this.shop.recordWalkout();
               this.giveUp(n);
               it.remove();
            }
         } else if (++o.eating >= 20) {
            double sat = Npc.clamp(
               o.quality
                  - (double)o.waited * 0.5
                  + (double)(this.shop.decoration * 5)
                  + (double)(o.pizza == n.favourite ? 15 : 0)
                  - (double)(Math.max(0, o.price - o.pizza.basePrice) * 4)
            );
            this.shop.recordServed(o, sat, n.visits > 0);
            n.visits++;
            n.money = n.money - o.price;
            n.hunger = 5.0;
            n.lastMeal = this.minute;
            n.happiness = Npc.clamp(n.happiness + (sat - 50.0) * 0.2);
            if (sat >= 70.0) {
               n.loyalty += 5;
               n.remember("great_meal", 7, this.minute, 7);
               n.feel(Types.Mood.HAPPY, this.minute, 240);
            } else if (sat < 40.0) {
               n.remember("bad_meal", 6, this.minute, 5);
               n.feel(Types.Mood.ANGRY, this.minute, 180);
            }

            this.relation(0, n.id).interact((sat - 55.0) / 25.0);
            n.activity = Types.Activity.LEISURE;
            it.remove();
         }
      }
   }

   private void goTo(Npc n, int target) {
      if (n.destination != target || n.node != target && n.path.isEmpty()) {
         n.destination = target;
         int from = n.edgeProgress > 0.0 && !n.path.isEmpty() ? n.path.get(0) : n.node;
         List<Integer> route = this.city.path(from, target, this.blockedEdges);
         if (from != n.node) {
            route.add(0, from);
         }

         n.path = route;
      }
   }

   private void move(Npc n) {
      double step = 4.0 * (n.energy < 25.0 ? 0.6 : 1.0);

      while (step > 0.0 && !n.path.isEmpty()) {
         int next = n.path.get(0);
         if (this.blockedEdges.contains(CityPlan.edgeKey(n.node, next))) {
            n.edgeProgress = 0.0;
            n.path = this.city.path(n.node, n.destination, this.blockedEdges);
            return;
         }

         double left = this.city.distance(n.node, next) - n.edgeProgress;
         if (step < left) {
            n.edgeProgress += step;
            return;
         }

         step -= left;
         n.node = next;
         n.edgeProgress = 0.0;
         n.path.remove(0);
      }
   }

   private void socialise() {
      Map<Integer, List<Npc>> here = new TreeMap<>();

      for (Npc n : this.npcs) {
         if (n.activity != Types.Activity.SLEEP && n.node == n.destination) {
            here.computeIfAbsent(n.node, k -> new ArrayList<>()).add(n);
         }
      }

      for (List<Npc> group : here.values()) {
         if (group.size() >= 2) {
            int i = this.rng.nextInt(group.size());
            Npc a = group.get(i);
            Npc b = group.get((i + 1 + this.rng.nextInt(group.size() - 1)) % group.size());
            boolean clash = a.has(Types.Trait.IMPATIENT) && b.stress > 60.0 || a.mood == Types.Mood.ANGRY;
            this.relation(a.id, b.id).interact(clash ? -1.0 : (!a.has(Types.Trait.FRIENDLY) && !b.has(Types.Trait.FRIENDLY) ? 0.8 : 1.5));
            a.social = Npc.clamp(a.social + 15.0);
            b.social = Npc.clamp(b.social + 15.0);
         }
      }
   }

   public String talk(int id) {
      Npc n = this.npc(id);
      Relationship r = this.relation(0, id);
      String line = Dialogue.greet(n, r, this.minuteOfDay(), this.rng);
      if (!n.remembers("chatted")) {
         r.interact(n.has(Types.Trait.SHY) ? 0.5 : 1.0);
         n.remember("chatted", 2, this.minute, 1);
      }

      return line;
   }

   public boolean hire(int id) {
      Npc n = this.npc(id);
      if (this.shop.staff.size() < 4 && this.shop.staffFor(id) == null && id != this.underground.contact && n.job != Types.Job.POLICE) {
         Shop.Staff s = new Shop.Staff();
         s.npc = id;
         this.shop.staff.add(s);
         n.job = Types.Job.RESTAURANT;
         n.work = this.city.first(CityPlan.Kind.PIZZA).id();
         return true;
      } else {
         return false;
      }
   }

   public boolean giveRaise(int id) {
      Shop.Staff s = this.shop.staffFor(id);
      if (s == null) {
         return false;
      } else {
         s.wage += 10;
         s.raiseRequested = false;
         s.unhappyDays = 0;
         this.npc(id).happiness = Npc.clamp(this.npc(id).happiness + 20.0);
         return true;
      }
   }

   private void endOfDay() {
      Iterator<Shop.Staff> it = this.shop.staff.iterator();

      while (it.hasNext()) {
         Shop.Staff s = it.next();
         Npc n = this.npc(s.npc);
         boolean unhappy = n.happiness < 40.0 || n.stress > 70.0 || this.shop.cash < 0;
         s.unhappyDays = unhappy ? s.unhappyDays + 1 : 0;
         if (s.unhappyDays >= 2) {
            s.raiseRequested = true;
         }

         if (s.unhappyDays >= 5) {
            n.job = Types.Job.UNEMPLOYED;
            n.work = n.home;
            it.remove();
         }
      }

      this.shop.closeDay(this.day() - 1L);

      for (Npc nx : this.npcs) {
         if (nx.job != Types.Job.UNEMPLOYED) {
            nx.money += 25;
         }
      }

      this.underground.suspicion = Math.max(0.0, this.underground.suspicion - 5.0);
   }
}

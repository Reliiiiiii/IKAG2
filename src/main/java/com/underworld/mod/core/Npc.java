package com.underworld.mod.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;

public final class Npc {
   public static final int MAX_MEMORIES = 20;
   public int id;
   public int age;
   public int home;
   public int work;
   public String name;
   public Types.Job job;
   public final EnumSet<Types.Trait> traits = EnumSet.noneOf(Types.Trait.class);
   public Types.Pizza favourite;
   public double hunger = 30.0;
   public double energy = 90.0;
   public double social = 70.0;
   public double comfort = 70.0;
   public double happiness = 60.0;
   public double stress = 20.0;
   public int money = 80;
   public int loyalty;
   public int visits;
   public Types.Mood mood = Types.Mood.NEUTRAL;
   public long moodUntil;
   public long lastMeal = -10000L;
   public Types.Activity activity = Types.Activity.SLEEP;
   public final List<Npc.Memory> memories = new ArrayList<>();
   public final Deque<String> recentLines = new ArrayDeque<>();
   public int node;
   public int destination;
   public int scheduleOffset;
   public List<Integer> path = new ArrayList<>();
   public double edgeProgress;

   public boolean has(Types.Trait t) {
      return this.traits.contains(t);
   }

   public int patienceMinutes() {
      return this.has(Types.Trait.IMPATIENT) ? 25 : (this.has(Types.Trait.PATIENT) ? 70 : 45);
   }

   public void feel(Types.Mood m, long now, int minutes) {
      this.mood = m;
      this.moodUntil = now + (long)minutes;
   }

   public void remember(String kind, int importance, long now, int days) {
      this.memories.add(new Npc.Memory(kind, importance, now, now + (long)days * 1440L));

      while (this.memories.size() > 20) {
         this.memories.remove(this.memories.stream().min(Comparator.comparingInt(Npc.Memory::importance).thenComparingLong(Npc.Memory::minute)).get());
      }
   }

   public boolean remembers(String kind) {
      return this.memories.stream().anyMatch(m -> m.kind().equals(kind));
   }

   public void tickNeeds(long now) {
      this.hunger = clamp(this.hunger + 0.1);
      boolean asleep = this.activity == Types.Activity.SLEEP && this.node == this.destination;
      this.energy = clamp(this.energy + (asleep ? 0.22 : -0.08));
      this.social = clamp(this.social - (this.has(Types.Trait.EXTROVERTED) ? 0.09 : (this.has(Types.Trait.INTROVERTED) ? 0.03 : 0.06)));
      this.comfort = clamp(this.comfort + (this.activity != Types.Activity.HOME && !asleep ? -0.04 : 0.2));
      this.stress = clamp(this.stress + (this.activity == Types.Activity.WORK ? 0.05 : -0.08) + (this.hunger > 80.0 ? 0.05 : 0.0));
      double target = 100.0 - (this.hunger * 0.25 + this.stress * 0.35 + (100.0 - this.energy) * 0.2 + (100.0 - this.social) * 0.2);
      this.happiness = clamp(this.happiness + (target - this.happiness) * 0.005);
      this.memories.removeIf(m -> m.expires() <= now);
      if (now >= this.moodUntil) {
         this.mood = this.energy < 25.0 ? Types.Mood.TIRED : (this.happiness > 75.0 ? Types.Mood.HAPPY : Types.Mood.NEUTRAL);
      }
   }

   static double clamp(double v) {
      return Math.max(0.0, Math.min(100.0, v));
   }

   public static record Memory(String kind, int importance, long minute, long expires) {
   }
}

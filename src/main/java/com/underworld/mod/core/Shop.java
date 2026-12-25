package com.underworld.mod.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map.Entry;

public final class Shop {
   public String name = "Slice of the Underworld";
   public int cash = 500;
   public int cleanliness = 90;
   public int decoration = 0;
   public double reputation = 40.0;
   public final EnumMap<Types.Pizza, Integer> price = new EnumMap<>(Types.Pizza.class);
   public final EnumSet<Types.Pizza> enabled = EnumSet.allOf(Types.Pizza.class);
   public final EnumMap<Types.Pizza, Integer> stock = new EnumMap<>(Types.Pizza.class);
   public final List<Shop.Order> orders = new ArrayList<>();
   public final List<Shop.Staff> staff = new ArrayList<>();
   public final List<Shop.Report> reports = new ArrayList<>();
   int served;
   int sales;
   int ingredientCost;
   int complaints;
   int returning;
   double satisfactionSum;
   final EnumMap<Types.Pizza, Integer> sold = new EnumMap<>(Types.Pizza.class);

   public Shop() {
      for (Types.Pizza p : Types.Pizza.values()) {
         this.price.put(p, p.basePrice);
         this.stock.put(p, 10);
      }
   }

   public boolean restock(Types.Pizza p, int n) {
      int total = p.cost * n;
      if (n > 0 && total <= this.cash) {
         this.cash -= total;
         this.ingredientCost += total;
         this.stock.merge(p, Integer.valueOf(n), Integer::sum);
         return true;
      } else {
         return false;
      }
   }

   public boolean upgradeDecoration() {
      int cost = 200 * (this.decoration + 1);
      if (this.decoration < 3 && this.cash >= cost) {
         this.cash -= cost;
         this.decoration++;
         return true;
      } else {
         return false;
      }
   }

   public boolean isOpen(int minuteOfDay) {
      return minuteOfDay >= 600 && minuteOfDay < 1320;
   }

   public Shop.Staff staffFor(int npc) {
      return this.staff.stream().filter(s -> s.npc == npc).findFirst().orElse(null);
   }

   void recordServed(Shop.Order o, double satisfaction, boolean isReturning) {
      this.cash = this.cash + o.price;
      this.sales = this.sales + o.price;
      this.served++;
      this.satisfactionSum += satisfaction;
      this.sold.merge(o.pizza, Integer.valueOf(1), Integer::sum);
      if (isReturning) {
         this.returning++;
      }

      if (satisfaction < 40.0) {
         this.complaints++;
      }

      this.reputation = Npc.clamp(this.reputation + (satisfaction - 60.0) * 0.03);
   }

   void recordWalkout() {
      this.complaints++;
      this.reputation = Npc.clamp(this.reputation - 2.0);
   }

   Shop.Report closeDay(long day) {
      int wages = this.staff.stream().mapToInt(s -> s.wage).sum();
      this.cash -= wages;
      String top = this.sold.entrySet().stream().max(Entry.comparingByValue()).map(e -> e.getKey().name()).orElse("-");
      Shop.Report r = new Shop.Report(
         day,
         this.served,
         this.sales,
         this.ingredientCost,
         wages,
         this.sales - this.ingredientCost - wages,
         this.served == 0 ? 0.0 : this.satisfactionSum / (double)this.served,
         top,
         this.complaints,
         this.returning
      );
      this.reports.add(r);
      if (this.reports.size() > 30) {
         this.reports.remove(0);
      }

      this.served = this.sales = this.ingredientCost = this.complaints = this.returning = 0;
      this.satisfactionSum = 0.0;
      this.sold.clear();
      this.cleanliness = Math.max(0, this.cleanliness - 3);
      return r;
   }

   public static final class Order {
      public int customer;
      public int price;
      public int cost;
      public int waited;
      public int cookProgress;
      public int eating;
      public Types.Pizza pizza;
      public double quality;
      public Shop.State state = Shop.State.WAITING;
   }

   public static record Report(
      long day, int served, int sales, int ingredientCost, int wages, int profit, double satisfaction, String topPizza, int complaints, int returning
   ) {
   }

   public static final class Staff {
      public int npc;
      public int wage = 40;
      public int skill = 1;
      public int unhappyDays;
      public boolean raiseRequested;
   }

   public static enum State {
      WAITING,
      EATING;
   }
}

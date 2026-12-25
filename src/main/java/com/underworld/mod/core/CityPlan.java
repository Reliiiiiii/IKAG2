package com.underworld.mod.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public final class CityPlan {
   public static final int CELL = 32;
   public static final int LOT = 20;
   public static final int COLS = 5;
   public static final int ROWS = 4;
   public final List<CityPlan.Lot> lots = new ArrayList<>();
   public final List<CityPlan.Node> nodes = new ArrayList<>();
   private final Map<Integer, List<Integer>> edges = new HashMap<>();

   public CityPlan() {
      for (int[] p : MapData.NODES) this.nodes.add(new CityPlan.Node(this.nodes.size(), p[0], p[1], p[2]));
      for (int[] e : MapData.EDGES) this.link(e[0], e[1]);
      for (int i = 0; i < MapData.KINDS.length; i++) {
         CityPlan.Kind k = CityPlan.Kind.valueOf(MapData.KINDS[i]);
         CityPlan.Node d = this.nodes.get(MapData.DOORS[i]);
         String title = MapData.TITLES[i] != null ? MapData.TITLES[i]
            : k.name().charAt(0) + k.name().substring(1).toLowerCase(Locale.ROOT) + " " + (i + 1) + " (assigned spot)";
         this.lots.add(new CityPlan.Lot(i, k, title, "Midtown", d.x(), d.z(), d.id()));
      }
   }

   private void link(int a, int b) {
      this.edges.computeIfAbsent(a, k -> new ArrayList<>()).add(b);
      this.edges.computeIfAbsent(b, k -> new ArrayList<>()).add(a);
   }

   public List<CityPlan.Lot> ofKind(CityPlan.Kind k) {
      return this.lots.stream().filter(l -> l.kind() == k).toList();
   }

   public CityPlan.Lot first(CityPlan.Kind k) {
      return this.ofKind(k).get(0);
   }

   public double distance(int a, int b) {
      CityPlan.Node p = this.nodes.get(a);
      CityPlan.Node q = this.nodes.get(b);
      return Math.hypot((double)(p.x() - q.x()), (double)(p.z() - q.z()));
   }

   public List<Integer> path(int from, int to, Set<Long> blocked) {
      Map<Integer, Double> cost = new HashMap<>();
      Map<Integer, Integer> parent = new HashMap<>();
      PriorityQueue<double[]> open = new PriorityQueue<>((a, b) -> Double.compare(a[1], b[1]));
      cost.put(from, 0.0);
      open.add(new double[]{(double)from, this.distance(from, to)});

      while (!open.isEmpty()) {
         int cur = (int)open.poll()[0];
         if (cur == to) {
            LinkedList<Integer> out = new LinkedList<>();

            for (int n = to; n != from; n = parent.get(n)) {
               out.addFirst(n);
            }

            return new ArrayList<>(out);
         }

         for (int next : this.edges.getOrDefault(cur, List.of())) {
            if (!blocked.contains(edgeKey(cur, next))) {
               double g = cost.get(cur) + this.distance(cur, next);
               if (g < cost.getOrDefault(next, Double.MAX_VALUE)) {
                  cost.put(next, g);
                  parent.put(next, cur);
                  open.add(new double[]{(double)next, g + this.distance(next, to)});
               }
            }
         }
      }

      return new ArrayList<>();
   }

   public static long edgeKey(int a, int b) {
      return (long)Math.min(a, b) << 32 | (long)Math.max(a, b);
   }

   public static enum Kind {
      PIZZA,
      APARTMENT,
      HOUSE,
      OFFICE,
      WAREHOUSE,
      PARK,
      POLICE,
      SHOP,
      BAR,
      HIDEOUT,
      PARKING;
   }

   public static record Lot(int id, CityPlan.Kind kind, String name, String district, int x, int z, int door) {
   }

   public static record Node(int id, int x, int y, int z) {
   }
}

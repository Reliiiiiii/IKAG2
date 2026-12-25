package com.underworld.mod;

import com.underworld.mod.core.*;
import com.underworld.mod.core.AnimationController.Gesture;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Server side: simulation clock, NPC bodies, dialogue and business actions. */
public final class Game {
   private Game() {}

   public static final Identifier DIALOGUE = UnderworldMod.id("dialogue"), CHOOSE = UnderworldMod.id("choose"),
      HUD = UnderworldMod.id("hud"), BUSINESS = UnderworldMod.id("business"), ACTION = UnderworldMod.id("action");
   private static final int MAX_BODIES = 30;
   private static final Map<Integer, NpcEntity> bodies = new HashMap<>();
   private static final Map<Integer, Integer> talkingTo = new HashMap<>(); // entity id -> resident id
   private static boolean checked, active;
   private static int cleanCooldown;

   static void reset() {
      bodies.clear();
      talkingTo.clear();
      checked = active = false;
   }

   private static BlockPos pos(int[] p) { return new BlockPos(p[0], p[1], p[2]); }

   /** Only runs on the prepared Manhattan save, recognised by the cashier lectern and oven. */
   private static void firstRun(MinecraftServer server, ServerPlayerEntity player) {
      ServerWorld w = server.getOverworld();
      checked = true;
      w.getChunk(MapData.CASHIER[0] >> 4, MapData.CASHIER[2] >> 4);
      w.getChunk(MapData.OVEN[0] >> 4, MapData.OVEN[2] >> 4);
      if (!w.getBlockState(pos(MapData.CASHIER)).isOf(Blocks.LECTERN) || !w.getBlockState(pos(MapData.OVEN)).isOf(Blocks.SMOKER)) {
         player.sendMessage(Text.literal("Underworld: this is not the prepared Midtown map. Nothing was changed."), false);
         return;
      }
      SimState state = SimState.get(server);
      if (state.unreadable != null) {
         player.sendMessage(Text.literal("The city save could not be read. Nothing was changed; see latest.log."), false);
         return;
      }
      if (state.sim == null) {
         state.sim = Simulation.create(w.getSeed(), 30);
         w.setTimeOfDay(0L);
         state.lastTime = 0L;
         state.markDirty();
         int[] p = MapData.SPAWN;
         player.teleport(w, p[0] + 0.5, p[1], p[2] + 0.5, -90f, 10f);
         player.sendMessage(Text.literal("Welcome to Uncle Paul's. Right-click people to talk. Press B for your business."), false);
      }
      active = true;
   }

   static void tick(MinecraftServer server) {
      List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
      if (players.isEmpty()) return;
      ServerPlayerEntity player = players.get(0);
      if (!checked && server.getTicks() > 20) firstRun(server, player);
      if (!active) return;
      SimState state = SimState.get(server);
      ServerWorld world = server.getOverworld();
      long now = world.getTimeOfDay();
      long delta = now - state.lastTime;
      if (delta < 0) delta = Math.floorMod(delta, 24000L);
      state.lastTime = now;
      state.ticks += Math.min(delta, 24000L) * 60L;
      for (int i = 0; i < 100 && state.ticks >= 1000L; i++) {
         state.ticks -= 1000L;
         state.sim.step();
         state.markDirty();
      }
      if (cleanCooldown > 0) cleanCooldown--;
      if (server.getTicks() % 10 == 0) {
         updateBodies(world, state.sim, player);
         sendHud(player, state.sim);
      }
   }

   private static void updateBodies(ServerWorld world, Simulation sim, ServerPlayerEntity player) {
      int seat = 0, worker = 0;
      Map<Integer, NpcEntity> standing = new HashMap<>(); // node -> first person there, for chats
      for (Npc n : sim.npcs) {
         boolean arrived = n.node == n.destination;
         boolean staff = sim.shop.staffFor(n.id) != null;
         boolean atShop = arrived && n.node == sim.door(sim.city.first(CityPlan.Kind.PIZZA).id());
         CityPlan.Node a = sim.city.nodes.get(n.node);
         double x = a.x() + 0.5, y = a.y(), z = a.z() + 0.5;
         if (!n.path.isEmpty()) {
            CityPlan.Node b = sim.city.nodes.get(n.path.get(0));
            double f = Math.min(1, n.edgeProgress / Math.max(1, sim.city.distance(n.node, b.id())));
            x += (b.x() - a.x()) * f;
            z += (b.z() - a.z()) * f;
            if (f > 0.5) y = b.y();
         }
         boolean sit = false;
         if (atShop && staff && n.activity == Types.Activity.WORK) {
            int[] s = MapData.WORK_SPOTS[worker++ % MapData.WORK_SPOTS.length];
            x = s[0] + 0.5; y = s[1]; z = s[2] + 0.5;
         } else if (atShop && n.activity == Types.Activity.DINING && seat < MapData.SEATS.length) {
            int[] s = MapData.SEATS[seat++];
            x = s[0] + 0.5; y = s[1] + 0.5; z = s[2] + 0.5;
            sit = true;
         } else if (arrived && !atShop) {
            x += (n.id % 3 - 1) * 0.8;
            z += (n.id / 3 % 3 - 1) * 0.8;
         }
         // asleep, at home or working indoors: no body outside (police patrol, the contact waits at night)
         boolean indoors = arrived && !atShop && (n.activity == Types.Activity.SLEEP || n.activity == Types.Activity.HOME
            || n.activity == Types.Activity.WORK && n.job != Types.Job.POLICE);
         if (n.id == sim.underground.contact && sim.underground.contactAvailable(sim)) {
            CityPlan.Node h = sim.city.nodes.get(sim.door(sim.city.first(CityPlan.Kind.HIDEOUT).id()));
            x = h.x() + 0.5; y = h.y(); z = h.z() + 0.5; indoors = false; sit = false;
         } else if (arrived && n.job == Types.Job.POLICE && n.activity == Types.Activity.WORK) {
            long leg = world.getTime() / 300 + n.id;
            CityPlan.Node p = sim.city.nodes.get((int) Math.floorMod(leg * 31, (long) sim.city.nodes.size()));
            x = p.x() + 0.5; y = p.y(); z = p.z() + 0.5;
         }
         NpcEntity body = bodies.get(n.id);
         if (body != null && body.isRemoved()) {
            bodies.remove(n.id);
            body = null;
         }
         boolean visible = !indoors && player.squaredDistanceTo(x, y, z) < 64 * 64
            && world.isChunkLoaded((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4);
         if (!visible) {
            if (body != null) {
               body.discard();
               bodies.remove(n.id);
            }
            continue;
         }
         if (body == null) {
            if (bodies.size() >= MAX_BODIES) continue;
            body = new NpcEntity(UnderworldMod.NPC, world);
            body.npcId = n.id;
            body.setCustomName(Text.literal(n.name));
            body.refreshPositionAndAngles(x, y, z, 0, 0);
            if (!world.spawnEntity(body)) continue;
            bodies.put(n.id, body);
         }
         body.skin(Appearance.skin(sim, n.id));
         if (body.talker != null) continue;
         body.sit(sit);
         if (sit) {
            body.getNavigation().stop();
            body.refreshPositionAndAngles(x, y, z, body.getYaw(), 0);
            Shop.Order o = sim.shop.orders.stream().filter(q -> q.customer == n.id).findFirst().orElse(null);
            if (o != null && o.state == Shop.State.EATING && world.random.nextInt(5) == 0) body.play(Gesture.EAT);
         } else if (body.squaredDistanceTo(x, y, z) > 24 * 24) {
            body.refreshPositionAndAngles(x, y, z, body.getYaw(), 0);
         } else if (body.squaredDistanceTo(x, y, z) > 1) {
            body.getNavigation().startMovingTo(x, y, z, 0.8);
         } else if (arrived) {
            NpcEntity friend = standing.putIfAbsent(n.node, body);
            if (friend != null && world.random.nextInt(8) == 0) {
               body.getLookControl().lookAt(friend, 30f, 30f);
               friend.getLookControl().lookAt(body, 30f, 30f);
               body.play(world.random.nextBoolean() ? Gesture.TALK : Gesture.NOD);
            }
         }
         // reactions to the player walking past
         if (body.greetCooldown == 0 && body.squaredDistanceTo(player) < 16) {
            Relationship.Level lv = sim.relation(0, n.id).level();
            if (lv != Relationship.Level.STRANGER) {
               body.getLookControl().lookAt(player, 30f, 30f);
               body.play(lv == Relationship.Level.RIVAL ? Gesture.SHAKE : Gesture.GREET);
               body.greetCooldown = 600;
            }
         }
      }
   }

   static void openDialogue(ServerPlayerEntity player, NpcEntity npc) {
      if (!active) return;
      SimState state = SimState.get(player.getServer());
      npc.talker = player;
      talkingTo.put(npc.getId(), npc.npcId);
      sendTurn(player, npc, state.sim, Conversation.open(state.sim, npc.npcId));
      state.markDirty();
   }

   private static void sendTurn(ServerPlayerEntity player, NpcEntity npc, Simulation sim, Conversation.Turn t) {
      npc.play(t.gesture());
      PacketByteBuf b = PacketByteBufs.create();
      b.writeVarInt(npc.getId());
      b.writeString(sim.npc(npc.npcId).name);
      b.writeString(t.line());
      b.writeString(t.emotion().name());
      b.writeString(t.about());
      b.writeBoolean(t.end());
      b.writeVarInt(t.choices().size());
      for (Conversation.Choice c : t.choices()) {
         b.writeString(c.id());
         b.writeString(c.label());
      }
      ServerPlayNetworking.send(player, DIALOGUE, b);
   }

   static void registerNetworking() {
      ServerPlayNetworking.registerGlobalReceiver(CHOOSE, (server, player, handler, buf, sender) -> {
         int entity = buf.readVarInt();
         String choice = buf.readString(32);
         server.execute(() -> {
            if (!active || !(player.getServerWorld().getEntityById(entity) instanceof NpcEntity npc)
                  || !talkingTo.containsKey(entity)) return;
            if (choice.equals("close")) {
               npc.talker = null;
               talkingTo.remove(entity);
               return;
            }
            SimState state = SimState.get(server);
            sendTurn(player, npc, state.sim, Conversation.choose(state.sim, npc.npcId, choice));
            state.markDirty();
         });
      });
      ServerPlayNetworking.registerGlobalReceiver(ACTION, (server, player, handler, buf, sender) -> {
         String action = buf.readString(64);
         server.execute(() -> {
            if (!active) return;
            SimState state = SimState.get(server);
            String message = act(player, state.sim, action);
            state.markDirty();
            sendBusiness(player, state.sim, message);
            sendHud(player, state.sim);
         });
      });
   }

   /** Which city lot the player is standing at, or -1. */
   private static int lotAt(PlayerEntity p, Simulation sim) {
      for (CityPlan.Lot l : sim.city.lots) {
         CityPlan.Node d = sim.city.nodes.get(l.door());
         if (p.squaredDistanceTo(d.x() + 0.5, d.y(), d.z() + 0.5) < 64) return l.id();
      }
      return -1;
   }

   private static String act(ServerPlayerEntity player, Simulation sim, String action) {
      String[] a = action.split(":");
      if (a[0].equals("open")) return "";
      int lot = lotAt(player, sim);
      boolean inShop = lot == sim.city.first(CityPlan.Kind.PIZZA).id();
      switch (a[0]) {
         case "restock", "up", "down", "toggle" -> {
            Types.Pizza p;
            try {
               p = Types.Pizza.valueOf(a[1]);
            } catch (RuntimeException e) {
               return "Unknown pizza.";
            }
            if (a[0].equals("restock")) return sim.shop.restock(p, 5) ? "Bought 5 sets of ingredients." : "Not enough cash.";
            if (a[0].equals("toggle")) {
               if (!sim.shop.enabled.remove(p)) sim.shop.enabled.add(p);
               return "Menu updated.";
            }
            sim.shop.price.put(p, Math.max(1, Math.min(100, sim.shop.price.get(p) + (a[0].equals("up") ? 1 : -1))));
            return "Price updated.";
         }
         case "cook" -> {
            if (!inShop) return "You need to be at the pizza shop.";
            if (sim.shop.orders.stream().noneMatch(o -> o.state == Shop.State.WAITING)) return "No orders waiting.";
            sim.cook(2.0, 50);
            return "You worked on the oldest order.";
         }
         case "clean" -> {
            if (!inShop) return "You need to be at the pizza shop.";
            if (cleanCooldown > 0) return "You just cleaned.";
            sim.clean(10);
            cleanCooldown = 200;
            return "You tidied up.";
         }
         case "upgrade" -> { return sim.shop.upgradeDecoration() ? "Redecorated." : "Not enough cash, or fully upgraded."; }
         case "job" -> { return sim.underground.accept(sim, lot); }
         case "deliver" -> { return sim.underground.deliver(sim, lot); }
         default -> { return ""; }
      }
   }

   private static void sendHud(ServerPlayerEntity player, Simulation sim) {
      PacketByteBuf b = PacketByteBufs.create();
      b.writeLong(sim.minute);
      b.writeInt(sim.shop.cash);
      b.writeInt((int) sim.shop.reputation);
      b.writeInt((int) sim.shop.orders.stream().filter(o -> o.state == Shop.State.WAITING).count());
      b.writeInt(sim.shop.cleanliness);
      b.writeInt((int) sim.underground.suspicion);
      String mission = "";
      if (sim.underground.active) {
         Underground.Mission m = Underground.STORY.get(sim.underground.stage);
         mission = m.title() + ": deliver to " + sim.city.first(m.destination()).name();
      }
      b.writeString(mission);
      ServerPlayNetworking.send(player, HUD, b);
   }

   private static void sendBusiness(ServerPlayerEntity player, Simulation sim, String message) {
      PacketByteBuf b = PacketByteBufs.create();
      b.writeString(message);
      b.writeInt(sim.shop.cash);
      b.writeInt(sim.shop.cleanliness);
      b.writeInt(sim.shop.decoration);
      for (Types.Pizza p : Types.Pizza.values()) {
         b.writeInt(sim.shop.stock.get(p));
         b.writeInt(sim.shop.price.get(p));
         b.writeBoolean(sim.shop.enabled.contains(p));
      }
      StringBuilder staff = new StringBuilder("Staff: ");
      if (sim.shop.staff.isEmpty()) staff.append("none (ask someone in conversation)");
      for (Shop.Staff s : sim.shop.staff)
         staff.append(sim.npc(s.npc).name).append(" $").append(s.wage).append(s.raiseRequested ? " (wants a raise)  " : "  ");
      b.writeString(staff.toString());
      String report = "No business day has closed yet.";
      if (!sim.shop.reports.isEmpty()) {
         Shop.Report r = sim.shop.reports.get(sim.shop.reports.size() - 1);
         report = "Last day: " + r.served() + " served, sales $" + r.sales() + ", wages $" + r.wages() + ", profit $" + r.profit();
      }
      b.writeString(report);
      ServerPlayNetworking.send(player, BUSINESS, b);
   }

   static ActionResult useBlock(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
      if (!active || hand != Hand.MAIN_HAND || player.isSneaking()) return ActionResult.PASS;
      BlockPos p = hit.getBlockPos();
      boolean oven = p.equals(pos(MapData.OVEN));
      if (!oven && !p.equals(pos(MapData.CASHIER)) && !p.equals(pos(MapData.STORAGE))) return ActionResult.PASS;
      if (player instanceof ServerPlayerEntity sp) {
         SimState state = SimState.get(sp.getServer());
         String message = oven ? act(sp, state.sim, "cook") : "";
         state.markDirty();
         sendBusiness(sp, state.sim, message);
      }
      return ActionResult.success(world.isClient);
   }
}

package com.underworld.mod.client;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.network.PacketByteBuf;

public final class Hud {
   private Hud() {}

   private record Note(String text, int color, long time) {}
   private static final Deque<Note> notes = new ArrayDeque<>();
   private static final String[] DAYS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
   private static boolean ready;
   public static boolean visible = true;
   private static long minute;
   private static int cash, reputation, waiting, clean, suspicion;
   private static float shownCash;
   private static String mission = "";

   public static void reset() {
      ready = false;
      notes.clear();
   }

   private static void note(String text, int color) {
      notes.addLast(new Note(text, color, System.currentTimeMillis()));
      while (notes.size() > 4) notes.removeFirst();
   }

   public static void update(PacketByteBuf b) {
      long m = b.readLong();
      int c = b.readInt(), r = b.readInt(), w = b.readInt(), cl = b.readInt(), s = b.readInt();
      String task = b.readString();
      if (ready) {
         if (c != cash) note((c > cash ? "+$" : "-$") + Math.abs(c - cash), c > cash ? 0x77EE77 : 0xEE7766);
         if (w > waiting) note("New order in the kitchen", 0xFFE070);
         if (cl < 40 && clean >= 40) note("The shop needs cleaning", 0xEE9955);
         if (s > suspicion) note("Police suspicion is rising", 0xEE5555);
         if (!mission.isEmpty() && task.isEmpty()) note("Delivery complete", 0x77EE77);
      } else {
         shownCash = c;
      }
      minute = m;
      cash = c;
      reputation = r;
      waiting = w;
      clean = cl;
      suspicion = s;
      mission = task;
      ready = true;
   }

   public static void render(DrawContext ctx, float tickDelta) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (!ready || !visible || mc.options.debugEnabled || mc.options.hudHidden) return;
      TextRenderer tr = mc.textRenderer;
      shownCash += (cash - shownCash) * 0.08f;
      if (Math.abs(cash - shownCash) < 1) shownCash = cash;
      int mod = (int) (minute % 1440), hour = mod / 60;
      String period = hour < 5 ? "Night" : hour < 12 ? "Morning" : hour < 17 ? "Afternoon" : hour < 21 ? "Evening" : "Night";
      int x = 6;
      ctx.fill(x, 6, x + 150, suspicion > 0 ? 76 : 64, 0xA0101018);
      ctx.drawTextWithShadow(tr, String.format("%02d:%02d  %s", hour, mod % 60, period), x + 6, 11, 0xFFFFFF);
      ctx.drawTextWithShadow(tr, DAYS[(int) (minute / 1440 % 7)] + ", day " + (minute / 1440 + 1), x + 6, 23, 0xAAAAAA);
      ctx.drawTextWithShadow(tr, "$ " + Math.round(shownCash), x + 6, 37, 0xFFE070);
      ctx.drawTextWithShadow(tr, "Rep", x + 6, 50, 0xAAAAAA);
      ctx.fill(x + 30, 52, x + 140, 57, 0xFF333340);
      ctx.fill(x + 30, 52, x + 30 + 110 * reputation / 100, 57, 0xFF5AC878);
      if (suspicion > 0) ctx.drawTextWithShadow(tr, "Suspicion " + suspicion + "%", x + 6, 63, 0xEE7766);
      String task = mission.isEmpty() ? (waiting > 0 ? waiting + " order(s) waiting" : "Run your pizza shop") : mission;
      ctx.drawTextWithShadow(tr, task, x, suspicion > 0 ? 82 : 70, 0xDDDDFF);
      long now = System.currentTimeMillis();
      notes.removeIf(n -> now - n.time() > 4000);
      int y = 6;
      for (Note n : notes) {
         int w = tr.getWidth(n.text()) + 12;
         int left = ctx.getScaledWindowWidth() - w - 6;
         ctx.fill(left, y, left + w, y + 16, 0xB0101018);
         ctx.drawTextWithShadow(tr, n.text(), left + 6, y + 4, n.color());
         y += 19;
      }
   }
}

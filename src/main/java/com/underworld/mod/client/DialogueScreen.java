package com.underworld.mod.client;

import com.underworld.mod.Game;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

public class DialogueScreen extends Screen {
   private final int entityId;
   private String line = "", emotion = "NEUTRAL", about = "";
   private boolean end, showHistory;
   private final List<String[]> choices = new ArrayList<>();
   private final List<String> history = new ArrayList<>();
   private long lineStart, openedAt = System.currentTimeMillis();

   public DialogueScreen(int entityId, String name) {
      super(Text.literal(name));
      this.entityId = entityId;
   }

   public int entityId() { return entityId; }

   public void turn(String line, String emotion, String about, boolean end, List<String[]> options) {
      this.line = line;
      this.emotion = emotion;
      this.about = about;
      this.end = end;
      choices.clear();
      choices.addAll(options);
      history.add(title.getString() + ": " + line);
      lineStart = System.currentTimeMillis();
      if (client != null) clearAndInit();
   }

   private void send(String choice) {
      PacketByteBuf b = PacketByteBufs.create();
      b.writeVarInt(entityId);
      b.writeString(choice);
      ClientPlayNetworking.send(Game.CHOOSE, b);
   }

   @Override
   protected void init() {
      int bw = Math.min(150, (width - 40) / 3);
      int left = (width - bw * 3 - 8) / 2;
      for (int i = 0; i < choices.size(); i++) {
         String[] c = choices.get(i);
         addDrawableChild(ButtonWidget.builder(Text.literal(c[1]), btn -> {
            history.add("You: " + c[1]);
            send(c[0]);
         }).dimensions(left + i % 3 * (bw + 4), height - 52 + i / 3 * 24, bw, 20).build());
      }
      addDrawableChild(ButtonWidget.builder(Text.literal("History"), b -> showHistory = !showHistory).dimensions(width - 128, 8, 60, 20).build());
      addDrawableChild(ButtonWidget.builder(Text.literal("Close"), b -> close()).dimensions(width - 64, 8, 56, 20).build());
   }

   private int visibleChars() {
      return (int) Math.min(line.length(), (System.currentTimeMillis() - lineStart) / 25);
   }

   @Override
   public boolean mouseClicked(double x, double y, int button) {
      if (super.mouseClicked(x, y, button)) return true;
      lineStart = 0; // skip the typewriter effect
      return true;
   }

   @Override
   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      float open = Math.min(1f, (System.currentTimeMillis() - openedAt) / 250f);
      int top = height - 140 + (int) ((1 - open) * 60);
      ctx.fill(12, top, width - 12, height - 58, 0xD0101018);
      int color = switch (emotion) {
         case "HAPPY" -> 0xFF6BD46B;
         case "ANGRY" -> 0xFFE0524A;
         case "NERVOUS" -> 0xFFE0B64A;
         case "CONFUSED" -> 0xFFB07AE0;
         case "SERIOUS" -> 0xFF8899AA;
         default -> 0xFF66AADD;
      };
      ctx.fill(12, top, width - 12, top + 2, color);
      ctx.fill(18, top + 8, 74, top + 76, 0x40FFFFFF);
      if (client.world.getEntityById(entityId) instanceof LivingEntity e)
         InventoryScreen.drawEntity(ctx, 46, top + 72, 31, 46 - mouseX, top + 20 - mouseY, e);
      ctx.drawTextWithShadow(textRenderer, title.getString(), 82, top + 10, 0xFFFFFF);
      ctx.drawTextWithShadow(textRenderer, "● " + emotion.toLowerCase(), 90 + textRenderer.getWidth(title), top + 10, color);
      ctx.drawTextWithShadow(textRenderer, about, 82, top + 22, 0x999999);
      int y = top + 38;
      for (OrderedText t : textRenderer.wrapLines(Text.literal(line.substring(0, visibleChars())), width - 104)) {
         ctx.drawTextWithShadow(textRenderer, t, 82, y, 0xEEEEEE);
         y += 11;
      }
      if (showHistory) {
         ctx.fill(12, 34, width - 12, top - 6, 0xD0101018);
         int hy = top - 18;
         for (int i = history.size() - 1; i >= 0 && hy > 38; i--, hy -= 11)
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(history.get(i), width - 40), 18, hy, 0xCCCCCC);
      }
      super.render(ctx, mouseX, mouseY, delta);
      if (end && visibleChars() == line.length() && System.currentTimeMillis() - lineStart > 1800) close();
   }

   @Override
   public void removed() { send("close"); }

   @Override
   public boolean shouldPause() { return false; }
}

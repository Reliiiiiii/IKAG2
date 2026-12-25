package com.underworld.mod.client;

import com.underworld.mod.Game;
import com.underworld.mod.core.Types;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;

public class BusinessScreen extends Screen {
   private String message = "", staff = "", report = "";
   private int cash, clean, decoration;
   private final int[] stock = new int[4], price = new int[4];
   private final boolean[] on = new boolean[4];

   public BusinessScreen() { super(Text.literal("Uncle Paul's Pizza")); }

   public void update(PacketByteBuf b) {
      message = b.readString();
      cash = b.readInt();
      clean = b.readInt();
      decoration = b.readInt();
      for (int i = 0; i < 4; i++) {
         stock[i] = b.readInt();
         price[i] = b.readInt();
         on[i] = b.readBoolean();
      }
      staff = b.readString();
      report = b.readString();
      if (client != null) clearAndInit();
   }

   public static void send(String action) {
      PacketByteBuf b = PacketByteBufs.create();
      b.writeString(action);
      ClientPlayNetworking.send(Game.ACTION, b);
   }

   private void button(String label, String action, int x, int y, int w) {
      addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> send(action)).dimensions(x, y, w, 18).build());
   }

   @Override
   protected void init() {
      int x = width / 2 - 150;
      for (Types.Pizza p : Types.Pizza.values()) {
         int y = 52 + p.ordinal() * 22;
         button("Buy 5 ($" + p.cost * 5 + ")", "restock:" + p, x + 110, y, 80);
         button("-", "down:" + p, x + 194, y, 20);
         button("+", "up:" + p, x + 216, y, 20);
         button(on[p.ordinal()] ? "On menu" : "Off", "toggle:" + p, x + 240, y, 60);
      }
      String[][] actions = {{"Cook", "cook"}, {"Clean", "clean"}, {"Upgrade", "upgrade"}, {"Take job", "job"}, {"Deliver", "deliver"}};
      for (int i = 0; i < actions.length; i++) button(actions[i][0], actions[i][1], x + i * 61, 146, 57);
   }

   @Override
   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      renderBackground(ctx);
      int x = width / 2 - 150;
      ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 14, 0xFFFFFF);
      ctx.drawTextWithShadow(textRenderer, "Cash $" + cash + "   Clean " + clean + "%   Decor " + decoration + "/3", x, 32, 0xFFE070);
      for (Types.Pizza p : Types.Pizza.values()) {
         int i = p.ordinal();
         ctx.drawTextWithShadow(textRenderer, p.name().toLowerCase() + " x" + stock[i] + " $" + price[i], x, 57 + i * 22, 0xEEEEEE);
      }
      ctx.drawTextWithShadow(textRenderer, message, x, 170, 0x88FF88);
      ctx.drawTextWithShadow(textRenderer, staff, x, 184, 0xCCCCCC);
      ctx.drawTextWithShadow(textRenderer, report, x, 198, 0xAAAAAA);
      super.render(ctx, mouseX, mouseY, delta);
   }

   @Override
   public boolean shouldPause() { return false; }
}

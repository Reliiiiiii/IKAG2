package com.underworld.mod.client;

import com.underworld.mod.Game;
import com.underworld.mod.UnderworldMod;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class UnderworldClient implements ClientModInitializer {
   private static KeyBinding key(String name, int code) {
      return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.underworld." + name, InputUtil.Type.KEYSYM, code, "category.underworld"));
   }

   @Override
   public void onInitializeClient() {
      EntityRendererRegistry.register(UnderworldMod.NPC, NpcRenderer::new);
      HudRenderCallback.EVENT.register(Hud::render);
      KeyBinding business = key("business", GLFW.GLFW_KEY_B);
      KeyBinding hud = key("hud", GLFW.GLFW_KEY_H);
      ClientTickEvents.END_CLIENT_TICK.register(client -> {
         while (business.wasPressed()) BusinessScreen.send("open");
         while (hud.wasPressed()) Hud.visible = !Hud.visible;
      });
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Hud.reset());

      ClientPlayNetworking.registerGlobalReceiver(Game.HUD, (client, handler, buf, sender) -> {
         var copy = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.copy(buf);
         client.execute(() -> Hud.update(copy));
      });
      ClientPlayNetworking.registerGlobalReceiver(Game.BUSINESS, (client, handler, buf, sender) -> {
         var copy = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.copy(buf);
         client.execute(() -> {
            if (client.currentScreen instanceof BusinessScreen s) {
               s.update(copy);
            } else {
               BusinessScreen s = new BusinessScreen();
               s.update(copy);
               client.setScreen(s);
            }
         });
      });
      ClientPlayNetworking.registerGlobalReceiver(Game.DIALOGUE, (client, handler, buf, sender) -> {
         int entity = buf.readVarInt();
         String name = buf.readString(), line = buf.readString(), emotion = buf.readString(), about = buf.readString();
         boolean end = buf.readBoolean();
         List<String[]> choices = new ArrayList<>();
         for (int i = buf.readVarInt(); i > 0; i--) choices.add(new String[]{buf.readString(), buf.readString()});
         client.execute(() -> {
            if (client.currentScreen instanceof DialogueScreen s && s.entityId() == entity) {
               s.turn(line, emotion, about, end, choices);
            } else {
               DialogueScreen s = new DialogueScreen(entity, name);
               s.turn(line, emotion, about, end, choices);
               client.setScreen(s);
            }
         });
      });
   }
}

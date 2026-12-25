package com.underworld.mod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class UnderworldMod implements ModInitializer {
   public static final EntityType<NpcEntity> NPC = FabricEntityTypeBuilder.<NpcEntity>create(SpawnGroup.MISC, NpcEntity::new)
      .dimensions(EntityDimensions.fixed(0.6f, 1.95f)).disableSummon().build();

   public static Identifier id(String path) { return new Identifier("underworld", path); }

   @Override
   public void onInitialize() {
      Registry.register(Registries.ENTITY_TYPE, id("npc"), NPC);
      FabricDefaultAttributeRegistry.register(NPC, MobEntity.createMobAttributes()
         .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0));
      Game.registerNetworking();
      ServerTickEvents.END_SERVER_TICK.register(Game::tick);
      UseBlockCallback.EVENT.register(Game::useBlock);
      ServerLifecycleEvents.SERVER_STOPPED.register(server -> Game.reset());
   }
}

package com.underworld.mod.client;

import com.underworld.mod.NpcEntity;
import com.underworld.mod.UnderworldMod;
import com.underworld.mod.core.Appearance;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class NpcRenderer extends MobEntityRenderer<NpcEntity, NpcModel> {
   public NpcRenderer(EntityRendererFactory.Context ctx) {
      super(ctx, new NpcModel(ctx.getPart(EntityModelLayers.PLAYER)), 0.5f);
   }

   @Override
   public Identifier getTexture(NpcEntity e) {
      return UnderworldMod.id("textures/entity/" + Appearance.SKINS[Math.floorMod(e.skin(), Appearance.SKINS.length)] + ".png");
   }

   @Override
   public void render(NpcEntity e, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertices, int light) {
      matrices.push();
      if (e.sitting()) matrices.translate(0.0, -0.6, 0.0);
      super.render(e, yaw, tickDelta, matrices, vertices, light);
      matrices.pop();
   }
}

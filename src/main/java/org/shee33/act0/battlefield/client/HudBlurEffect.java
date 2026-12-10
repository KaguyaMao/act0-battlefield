package org.shee33.act0.battlefield.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class HudBlurEffect {
   private static PostChain chain;
   private static int lastWidth;
   private static int lastHeight;
   private static boolean unavailable;

   private HudBlurEffect() {
   }

   @SubscribeEvent
   public static void onRenderGuiPre(Pre event) {
      Minecraft mc = Minecraft.getInstance();
      boolean held = mc.player != null
         && !mc.options.hideGui
         && ClientBattleTab.isShown()
         && ClientBattleTab.tab() != null
         && mc.options.keyPlayerList.isDown();
      ClientTabFocus.update(held);
      if (ClientTabFocus.dim() > 0.02F) {
         apply(mc, event.getPartialTick());
      }
   }

   private static void apply(Minecraft mc, float partialTick) {
      if (!unavailable) {
         try {
            RenderTarget target = mc.getMainRenderTarget();
            if (chain == null || target.width != lastWidth || target.height != lastHeight) {
               rebuild(mc, target);
            }

            if (chain == null) {
               return;
            }

            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.resetTextureMatrix();
            chain.process(partialTick);
            mc.getMainRenderTarget().bindWrite(true);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
         } catch (Throwable t) {
            unavailable = true;
            dispose();
            mc.getMainRenderTarget().bindWrite(true);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
         }
      }
   }

   private static void rebuild(Minecraft mc, RenderTarget target) throws Exception {
      dispose();
      chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), target, new ResourceLocation("minecraft", "shaders/post/blur.json"));
      chain.resize(target.width, target.height);
      lastWidth = target.width;
      lastHeight = target.height;
   }

   private static void dispose() {
      if (chain != null) {
         try {
            chain.close();
         } catch (Throwable var1) {
         }

         chain = null;
      }
   }
}

package org.shee33.act0.battlefield.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class OutOfBoundsGrayscale {
   private static final float MIN_INTENSITY = 0.004F;
   private static PostChain chain;
   private static int lastWidth;
   private static int lastHeight;
   private static boolean unavailable;
   private static Field passesField;
   private static boolean passesFieldResolved;

   private OutOfBoundsGrayscale() {
   }

   @SubscribeEvent
   public static void onRenderGuiPre(Pre event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.options.hideGui) {
         float intensity = ClientOutOfBounds.intensity();
         if (!(intensity < 0.004F)) {
            apply(mc, event.getPartialTick(), intensity);
         }
      }
   }

   private static void apply(Minecraft mc, float partialTick, float intensity) {
      if (!unavailable) {
         try {
            RenderTarget target = mc.getMainRenderTarget();
            if (chain == null || target.width != lastWidth || target.height != lastHeight) {
               rebuild(mc, target);
            }

            if (chain == null) {
               return;
            }

            setIntensity(intensity);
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

   private static void setIntensity(float intensity) throws ReflectiveOperationException {
      List<PostPass> passes = passes();
      if (passes != null) {
         for (PostPass pass : passes) {
            EffectInstance effect = pass.getEffect();
            if (effect != null) {
               Uniform uniform = effect.getUniform("Intensity");
               if (uniform != null) {
                  uniform.set(intensity);
               }
            }
         }
      }
   }

   private static List<PostPass> passes() throws ReflectiveOperationException {
      if (!passesFieldResolved) {
         passesFieldResolved = true;
         passesField = findPassesField();
      }

      return passesField == null ? null : (List)passesField.get(chain);
   }

   private static Field findPassesField() {
      for (Field field : PostChain.class.getDeclaredFields()) {
         if (List.class.isAssignableFrom(field.getType()) && field.getGenericType() instanceof ParameterizedType parameterized) {
            Type[] args = parameterized.getActualTypeArguments();
            if (args.length == 1 && args[0] == PostPass.class) {
               field.setAccessible(true);
               return field;
            }
         }
      }

      return null;
   }

   private static void rebuild(Minecraft mc, RenderTarget target) throws Exception {
      dispose();
      chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), target, new ResourceLocation("act0_battlefield", "shaders/post/grayscale.json"));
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

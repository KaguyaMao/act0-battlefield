package org.shee33.act0.battlefield.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Post;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.gui.overlay.NamedGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class VanillaHotbarOverlayHandler {
   private static final int RIGHT_MARGIN = 8;
   private static final int HOTBAR_W = 182;

   private VanillaHotbarOverlayHandler() {
   }

   @SubscribeEvent
   public static void onOverlayPre(Pre event) {
      if (ClientVanillaHud.isVanillaHud() && inMatch() && isHotbarFamily(event.getOverlay())) {
         float dx = event.getWindow().getGuiScaledWidth() / 2.0F - 8.0F - 91.0F;
         event.getGuiGraphics().pose().pushPose();
         event.getGuiGraphics().pose().translate(dx, 0.0F, 0.0F);
      }
   }

   @SubscribeEvent
   public static void onOverlayPost(Post event) {
      if (ClientVanillaHud.isVanillaHud() && inMatch() && isHotbarFamily(event.getOverlay())) {
         event.getGuiGraphics().pose().popPose();
      }
   }

   private static boolean isHotbarFamily(NamedGuiOverlay overlay) {
      if (overlay == null) {
         return false;
      }

      for (VanillaGuiOverlay vanilla : new VanillaGuiOverlay[]{VanillaGuiOverlay.HOTBAR, VanillaGuiOverlay.ITEM_NAME}) {
         if (vanilla.type() == overlay) {
            return true;
         }
      }

      return false;
   }

   private static boolean inMatch() {
      return ClientBattleHud.isShown() || ClientBreakthroughHud.isShown();
   }
}

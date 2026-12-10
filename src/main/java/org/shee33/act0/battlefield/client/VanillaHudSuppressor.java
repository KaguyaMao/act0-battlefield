package org.shee33.act0.battlefield.client;

import java.util.EnumSet;
import java.util.Set;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.gui.overlay.NamedGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class VanillaHudSuppressor {
   private static final Set<VanillaGuiOverlay> SUPPRESSED = EnumSet.of(
      VanillaGuiOverlay.HOTBAR,
      VanillaGuiOverlay.ITEM_NAME,
      VanillaGuiOverlay.PLAYER_HEALTH,
      VanillaGuiOverlay.FOOD_LEVEL,
      VanillaGuiOverlay.ARMOR_LEVEL,
      VanillaGuiOverlay.EXPERIENCE_BAR
   );
   private static final Set<String> SUPPRESSED_TACZ_OVERLAYS = Set.of("tac_gun_hud_overlay", "tac_kill_amount_overlay");

   private VanillaHudSuppressor() {
   }

   @SubscribeEvent
   public static void onRenderOverlayPre(Pre event) {
      if (inMatch()) {
         if (isSuppressedVanilla(event.getOverlay()) || isReplacedTaczOverlay(event.getOverlay())) {
            event.setCanceled(true);
         }
      }
   }

   private static boolean isSuppressedVanilla(NamedGuiOverlay overlay) {
      if (overlay == null) {
         return false;
      }

      for (VanillaGuiOverlay vanilla : SUPPRESSED) {
         if (vanilla.type() == overlay) {
            if (!ClientVanillaHud.isVanillaHud() || vanilla != VanillaGuiOverlay.HOTBAR && vanilla != VanillaGuiOverlay.ITEM_NAME) {
               return true;
            }

            return false;
         }
      }

      return false;
   }

   private static boolean isReplacedTaczOverlay(NamedGuiOverlay overlay) {
      if (overlay == null || overlay.id() == null) {
         return false;
      }

      if (!"tacz".equals(overlay.id().getNamespace())) {
         return false;
      }

      String path = overlay.id().getPath();
      return "tac_gun_hud_overlay".equals(path) && ClientVanillaHud.isVanillaHud() ? false : SUPPRESSED_TACZ_OVERLAYS.contains(path);
   }

   private static boolean inMatch() {
      return ClientBattleHud.isShown() || ClientBreakthroughHud.isShown();
   }
}

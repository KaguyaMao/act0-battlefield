package org.shee33.act0.battlefield.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.shee33.act0.battlefield.network.BattleHudDto;
import org.shee33.act0.battlefield.network.BreakthroughHudDto;
import org.shee33.act0.battlefield.network.SquadMateHudDto;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class CombatHudOverlay {
   private static final int MINIMAP_SIZE = 84;
   private static final int MARGIN = 8;
   private static final int PANEL_GAP = 12;
   private static boolean wasShown;
   private static int lastSelfHpPct = -1;

   private CombatHudOverlay() {
   }

   static int minimapSize() {
      return 84;
   }

   static int margin() {
      return 8;
   }

   @SubscribeEvent
   public static void onRenderGui(Post event) {
      Minecraft mc = Minecraft.m_91087_();
      LocalPlayer player = mc.f_91074_;
      if (player != null && !mc.f_91066_.f_92062_) {
         List<SquadMateHudDto> squad = activeSquad();
         if (squad == null) {
            if (wasShown) {
               onHudHidden();
            }
         } else {
            long now = Tween.now();
            if (!wasShown) {
               wasShown = true;
               WeaponBarAnimator.playIntro(now);
               HealthPanelAnimator.playIntro(now);
            }

            int selfHpPct = selfHealthPct(player);
            trackSelfDamage(selfHpPct, now);
            CombatFeedbackAnimator.pollHitFeedback(now);
            KillPromptAnimator.poll(player.m_36316_().getName(), now);
            GuiGraphics gg = event.getGuiGraphics();
            Font font = mc.f_91062_;
            boolean downed = ClientDownedFeedback.isDowned();
            float vignette = CombatFeedbackAnimator.vignetteAlpha(now, selfHpPct, downed);
            if (vignette > 0.005F) {
               HudShapes.edgeVignette(gg, gg.m_280182_(), gg.m_280206_(), -3662306, vignette, 0.55F);
            }

            renderHitMarker(gg, now);
            float[] shake = CombatFeedbackAnimator.shakeOffset(now);
            gg.m_280168_().m_85836_();
            gg.m_280168_().m_252880_(shake[0], shake[1], 0.0F);
            KillPromptRenderer.render(gg, font, now);
            int bottomY = gg.m_280206_() - 8;
            boolean vanillaHotbar = ClientVanillaHud.isVanillaHud();
            int weaponLeft;
            if (vanillaHotbar) {
               weaponLeft = gg.m_280182_() - 8 - 182;
            } else {
               weaponLeft = WeaponBarRenderer.render(gg, font, player, gg.m_280182_() - 8, bottomY, now);
            }

            int panelLeft = 104;
            int panelMaxRight = Math.min(weaponLeft - 6, CombatHudMath.squadPanelMaxRight(gg.m_280182_(), 8, panelLeft));
            HealthPanelRenderer.render(gg, font, squad, selfHpPct, panelLeft, bottomY, Math.max(panelLeft + 24, panelMaxRight), now);
            gg.m_280168_().m_85849_();
         }
      }
   }

   private static List<SquadMateHudDto> activeSquad() {
      BattleHudDto conquest = ClientBattleHud.hud();
      if (ClientBattleHud.isShown() && conquest != null) {
         return conquest.squad();
      }

      BreakthroughHudDto bt = ClientBreakthroughHud.hud();
      return ClientBreakthroughHud.isShown() && bt != null && bt.show() ? bt.squad() : null;
   }

   private static void onHudHidden() {
      wasShown = false;
      lastSelfHpPct = -1;
      ClientGunStatus.clear();
      KillPromptAnimator.clear();
      WeaponBarAnimator.clear();
      HealthPanelAnimator.clear();
      CombatFeedbackAnimator.clear();
   }

   private static void trackSelfDamage(int hpPct, long now) {
      if (lastSelfHpPct >= 0 && hpPct < lastSelfHpPct) {
         CombatFeedbackAnimator.onSelfHurt(now);
      }

      lastSelfHpPct = hpPct;
   }

   private static int selfHealthPct(LocalPlayer player) {
      float max = Math.max(1.0F, player.m_21233_());
      return Math.max(0, Math.min(100, Math.round(player.m_21223_() / max * 100.0F)));
   }

   private static void renderHitMarker(GuiGraphics gg, long now) {
      float hm = CombatFeedbackAnimator.hitmarkAlpha(now);
      if (!(hm <= 0.01F)) {
         int cx = gg.m_280182_() / 2;
         int cy = gg.m_280206_() / 2;
         float s = CombatFeedbackAnimator.hitmarkScale(now);
         int color = CombatFeedbackAnimator.hitmarkIsKill() ? -38306 : -1;
         int argb = color & 16777215 | Math.round(255.0F * hm) << 24;
         gg.m_280168_().m_85836_();
         gg.m_280168_().m_252880_(cx, cy, 0.0F);
         gg.m_280168_().m_85841_(s, s, 1.0F);

         for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
               for (int i = 0; i < 5; i++) {
                  gg.m_280509_(sx * (4 + i), sy * (4 + i), sx * (4 + i) + 1, sy * (4 + i) + 1, argb);
               }
            }
         }

         gg.m_280168_().m_85849_();
      }
   }
}

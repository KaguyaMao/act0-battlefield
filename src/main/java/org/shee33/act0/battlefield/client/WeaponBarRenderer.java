package org.shee33.act0.battlefield.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.shee33.act0.battlefield.integration.TaczGunBridge;

final class WeaponBarRenderer {
   private static final int KEY_ROW_H = 9;
   private static final int ICON = 16;
   private static final int INFO_GAP = 10;
   private static final int INFO_W = 68;

   private WeaponBarRenderer() {
   }

   static int render(GuiGraphics gg, Font font, LocalPlayer player, int rightX, int bottomY, long now) {
      int rowW = CombatHudMath.slotRowWidth();
      int totalW = rowW + 10 + 68;
      int left = rightX - totalW;
      int slotsLeft = left;
      int baseline = bottomY - 9;
      syncSelection(player, now);
      float underlineTargetLeft = slotsLeft;
      float underlineTargetWidth = 0.0F;
      int x = slotsLeft;

      for (int i = 0; i < 6; i++) {
         float raise = WeaponBarAnimator.raise(i, now);
         float intro = WeaponBarAnimator.introSlotProgress(i, now);
         int w = CombatHudMath.slotWidth(i);
         float aw = w * (1.0F + 0.120000005F * raise);
         float ah = 17.0F + 8.0F * raise;
         float top = baseline - ah + 10.0F * (1.0F - intro);
         float alpha = intro;
         if (alpha > 0.01F) {
            drawSlot(gg, font, player, i, x, top, aw, ah, raise, alpha, now);
         }

         if (i == WeaponBarAnimator.selected()) {
            underlineTargetLeft = x;
            underlineTargetWidth = aw;
         }

         x += w + 4;
      }

      drawUnderline(gg, underlineTargetLeft, underlineTargetWidth, baseline, now);
      drawInfoBlock(gg, font, rightX, baseline, now);
      return left;
   }

   private static void syncSelection(LocalPlayer player, long now) {
      int sel = player.getInventory().selected;
      ItemStack stack = player.getInventory().getItem(sel);
      String name = stack.isEmpty() ? "空槽位" : stack.getHoverName().getString();
      WeaponBarAnimator.select(sel, name, ClientGunStatus.ammoText(player, stack), now);
   }

   private static void drawSlot(
      GuiGraphics gg, Font font, LocalPlayer player, int index, float x, float y, float w, float h, float raise, float alpha, long now
   ) {
      float bgAlpha = (0.5F + 0.32F * raise) * alpha;
      int bg = Math.round(16.0F + 16.0F * raise) << 16 | Math.round(21.0F + 18.0F * raise) << 8 | Math.round(27.0F + 20.0F * raise);
      HudShapes.fillSkewedRect(gg, x, y, w, h, -8.0F, 0xFF000000 | bg, bgAlpha);
      ItemStack stack = player.getInventory().getItem(index);
      if (!stack.isEmpty()) {
         int ix = Math.round(x + (w - 16.0F) / 2.0F);
         int iy = Math.round(y + (h - 16.0F) / 2.0F);
         if (hasUsableIcon(stack)) {
            gg.renderItem(stack, ix, iy);
         } else {
            drawIconPlaceholder(gg, x, y, w, h);
         }

         float dim = (1.0F - raise) * 0.55F * alpha;
         if (dim > 0.01F) {
            HudShapes.fillSkewedRect(gg, x, y, w, h, -8.0F, -16118254, dim);
         }
      }

      String key = String.valueOf(index + 1);
      int keyColor = raise > 0.5F ? -10390 : -1511950;
      float keyAlpha = raise > 0.5F ? alpha : alpha * 0.45F;
      gg.drawString(font, key, Math.round(x + w / 2.0F - font.width(key) / 2.0F), Math.round(y + h + 2.0F), withAlpha(keyColor, keyAlpha), false);
   }

   private static boolean hasUsableIcon(ItemStack stack) {
      if (IClientItemExtensions.of(stack).getCustomRenderer() != null) {
         return TaczGunBridge.isGun(stack) ? TaczGunBridge.isClientRenderable(stack) : true;
      }

      Minecraft mc = Minecraft.getInstance();
      BakedModel model = mc.getItemRenderer().getItemModelShaper().getItemModel(stack);
      return model != null && model != mc.getModelManager().getMissingModel() ? !MissingTextureAtlasSprite.getLocation().equals(model.getParticleIcon().atlasLocation()) : false;
   }

   private static void drawIconPlaceholder(GuiGraphics gg, float x, float y, float w, float h) {
      float cx = x + w / 2.0F;
      float cy = y + h / 2.0F;
      HudShapes.fillSkewedRect(gg, cx - 4.0F, cy - 1.0F, 8.0F, 2.0F, -8.0F, -5197648, 1.0F);
      HudShapes.fillSkewedRect(gg, cx - 5.0F, cy - 5.0F, 2.0F, 3.0F, -8.0F, -12961222, 1.0F);
      HudShapes.fillSkewedRect(gg, cx + 3.0F, cy - 5.0F, 2.0F, 3.0F, -8.0F, -12961222, 1.0F);
      HudShapes.fillSkewedRect(gg, cx - 5.0F, cy + 2.0F, 2.0F, 3.0F, -8.0F, -12961222, 1.0F);
      HudShapes.fillSkewedRect(gg, cx + 3.0F, cy + 2.0F, 2.0F, 3.0F, -8.0F, -12961222, 1.0F);
   }

   private static void drawUnderline(GuiGraphics gg, float targetLeft, float targetWidth, int baseline, long now) {
      float[] u = WeaponBarAnimator.underline(targetLeft, targetWidth, now);
      float w = u[1] * WeaponBarAnimator.introUnderlineFactor(now);
      if (!(w <= 0.5F)) {
         HudShapes.fillSkewedRect(gg, u[0], baseline + 1.0F, w, 2.0F, -8.0F, -10390, 1.0F);
      }
   }

   private static void drawInfoBlock(GuiGraphics gg, Font font, int rightX, int baseline, long now) {
      int nameY = baseline - 34;
      int lineH = 9;
      float[] shake = CombatFeedbackAnimator.shakeOffset(now);
      int sx = Math.round(shake[0]);
      int sy = Math.round(shake[1]);
      gg.enableScissor(rightX - 68 - 4 + sx, nameY + sy, rightX + sx, nameY + lineH + 1 + sy);
      String name = WeaponBarAnimator.weaponName();
      float off = WeaponBarAnimator.nameOffsetRatio(now) * lineH;
      gg.drawString(font, name, rightX - font.width(name), Math.round(nameY + off), withAlpha(-1511950, 0.85F), false);
      gg.disableScissor();
      int ammoY = baseline - 22;
      int ammoH = 12;
      gg.enableScissor(rightX - 68 - 4 + sx, ammoY + sy, rightX + sx, ammoY + ammoH + sy);
      float roll = WeaponBarAnimator.ammoRoll(now);
      int dir = WeaponBarAnimator.ammoDir();
      String mag = WeaponBarAnimator.ammoText();
      String old = WeaponBarAnimator.oldAmmoText();
      String reserve = WeaponBarAnimator.reserveText();
      int reserveW = Math.round(font.width(reserve) * 1.6F);
      float amp = ammoH * 0.5F;
      if (roll < 1.0F && !old.isEmpty()) {
         drawScaled(gg, font, old, rightX - reserveW, ammoY - dir * amp * roll, 1.6F, -1, 1.0F);
      }

      drawScaled(gg, font, mag, rightX - reserveW, ammoY + dir * amp * (1.0F - roll), 1.6F, -1, 1.0F);
      if (!reserve.isEmpty()) {
         drawScaled(gg, font, reserve, rightX, ammoY, 1.6F, -1, 1.0F);
      }

      gg.disableScissor();
      float cooldown = ClientGunStatus.progress();
      int barY = baseline - 6;
      gg.fill(rightX - 68, barY, rightX, barY + 1, 536870911);
      if (cooldown > 0.0F) {
         gg.fill(rightX - 68, barY, rightX - 68 + Math.round(68.0F * cooldown), barY + 2, -10390);
      }
   }

   private static void drawScaled(GuiGraphics gg, Font font, String text, int rightX, float y, float scale, int color, float alpha) {
      gg.pose().pushPose();
      gg.pose().translate(rightX - font.width(text) * scale, y, 0.0F);
      gg.pose().scale(scale, scale, 1.0F);
      gg.drawString(font, text, 0, 0, withAlpha(color, alpha), false);
      gg.pose().popPose();
   }

   private static int withAlpha(int color, float alpha) {
      int a = Math.max(0, Math.min(255, Math.round(255.0F * alpha)));
      return color & 16777215 | a << 24;
   }
}

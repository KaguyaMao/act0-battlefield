package org.shee33.act0.battlefield.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.shee33.act0.battlefield.integration.TaczGunBridge;

final class ClientGunStatus {
   private static final long RESERVE_TTL_MS = 200L;
   private static int cachedReserve = -1;
   private static long reserveComputedAtMs;
   private static int reserveCachedSlot = -1;
   private static long reloadTotalMs;
   private static boolean wasReloading;

   private ClientGunStatus() {
   }

   static void clear() {
      cachedReserve = -1;
      reserveCachedSlot = -1;
      reserveComputedAtMs = 0L;
      reloadTotalMs = 0L;
      wasReloading = false;
   }

   static String ammoText(LocalPlayer player, ItemStack stack) {
      if (stack.isEmpty()) {
         return "—";
      }

      if (TaczGunBridge.isGun(stack)) {
         int mag = TaczGunBridge.currentAmmo(stack);
         if (mag >= 0) {
            if (TaczGunBridge.hasBulletInBarrel(stack) && !TaczGunBridge.isOpenBolt(stack)) {
               mag++;
            }

            int reserve = reserveFor(player, stack);
            return reserve < 0 ? String.valueOf(mag) : mag + " / " + reserve;
         }
      }

      if (stack.getCount() > 1) {
         return "×" + stack.getCount();
      } else {
         return stack.isDamageableItem() ? String.valueOf(stack.getMaxDamage() - stack.getDamageValue()) : "∞";
      }
   }

   private static int reserveFor(LocalPlayer player, ItemStack stack) {
      long now = System.currentTimeMillis();
      int slot = player.getInventory().selected;
      if (slot == reserveCachedSlot && now - reserveComputedAtMs < 200L) {
         return cachedReserve;
      }

      cachedReserve = TaczGunBridge.reserveAmmo(player, stack);
      reserveCachedSlot = slot;
      reserveComputedAtMs = now;
      return cachedReserve;
   }

   static float progress() {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player == null) {
         return 0.0F;
      }

      if (TaczGunBridge.isReloading(player)) {
         long remaining = TaczGunBridge.reloadCountDownMs(player);
         if (remaining > 0L) {
            if (!wasReloading || remaining > reloadTotalMs) {
               reloadTotalMs = remaining;
            }

            wasReloading = true;
            return 1.0F - Math.max(0.0F, Math.min(1.0F, (float)remaining / (float)reloadTotalMs));
         }
      }

      wasReloading = false;
      ItemStack stack = player.getMainHandItem();
      if (stack.isEmpty()) {
         return 0.0F;
      }

      float remaining = player.getCooldowns().getCooldownPercent(stack.getItem(), mc.getFrameTime());
      return remaining <= 0.0F ? 0.0F : 1.0F - remaining;
   }
}

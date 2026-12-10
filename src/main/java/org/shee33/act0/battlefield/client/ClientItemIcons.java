package org.shee33.act0.battlefield.client;

import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.loadout.LoadoutStacks;

/**
 * Display stacks for loadout entries, built with the same {@link LoadoutStacks} the server uses to
 * issue them, so an icon shows exactly what will be given (TaCZ gun with attachments, etc.).
 * Cached per (slot, item, SNBT); the cache is small and bounded.
 */
public final class ClientItemIcons {
   /** Bound on cached stacks; a formation offers at most a few hundred options. */
   private static final int MAX_CACHED = 512;
   private static final Map<String, ItemStack> CACHE = new LinkedHashMap<>(64, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Map.Entry<String, ItemStack> eldest) {
         return this.size() > MAX_CACHED;
      }
   };

   private ClientItemIcons() {
   }

   /** The stack to draw, {@link ItemStack#EMPTY} when the item is unknown on this client. */
   public static ItemStack stack(@Nullable String slotId, String itemId, @Nullable String snbt) {
      LoadoutSlot slot = LoadoutSlot.byId(slotId);
      if (slot == null || itemId == null || itemId.isBlank()) {
         return ItemStack.EMPTY;
      }

      String key = slot.id() + "|" + itemId + "|" + (snbt == null ? "" : snbt);
      ItemStack cached = CACHE.get(key);
      if (cached == null) {
         cached = LoadoutStacks.build(slot, itemId, 0, snbt).stack();
         CACHE.put(key, cached);
      }

      return cached;
   }

   /** Armor and other plain registry items. */
   public static ItemStack plain(String itemId) {
      return stack(LoadoutSlot.MELEE.id(), itemId, null);
   }

   /**
    * Draws a 16 px icon at (x, y) scaled by {@code scale}; a dim placeholder square when the item
    * cannot be built (e.g. TaCZ missing on this client).
    */
   public static void draw(GuiGraphics gg, ItemStack stack, int x, int y, float scale) {
      int size = Math.round(16 * scale);
      if (stack.isEmpty()) {
         gg.fill(x + 2, y + 2, x + size - 2, y + size - 2, 0x40FFFFFF);
         return;
      }

      gg.pose().pushPose();
      gg.pose().translate(x, y, 0.0F);
      gg.pose().scale(scale, scale, 1.0F);
      gg.renderItem(stack, 0, 0);
      gg.pose().popPose();
   }

   /** Option label: the configured one, else TaCZ's localized gun name, else the item's name. */
   public static String label(String configured, @Nullable String slotId, String itemId, @Nullable String snbt) {
      if (configured != null && !configured.isBlank()) {
         return configured;
      }

      ItemStack stack = stack(slotId, itemId, snbt);
      if (!stack.isEmpty()) {
         return stack.getHoverName().getString();
      }

      return itemId;
   }

   public static void clear() {
      CACHE.clear();
   }
}

package org.shee33.act0.battlefield.loadout;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.integration.TaczGunBridge;

/**
 * Turns a real item stack into a loadout entry: the inverse of {@link LoadoutStacks#build}.
 * Used by {@code /aew1 loadout} (server, held item) and the formation editor (client, hand and
 * hotbar), so both record items the same way.
 *
 * <p>Weapon slots take only TaCZ guns: the gun id plus the gun's SNBT without per-shot state
 * (attachments survive, current ammo does not). Other slots take any registered item with its
 * full stack SNBT.
 */
public final class LoadoutCapture {
   private LoadoutCapture() {
   }

   public enum Error {
      /** Weapon slot, but the stack is not a TaCZ gun. */
      NOT_A_GUN,
      /** A gun whose id cannot be read. */
      NO_GUN_ID,
      /** The item has no registry id. */
      NO_ITEM_ID
   }

   /**
    * @param itemId    gun id (weapon slots) or registry id
    * @param snbt      SNBT to restore the exact item, or null
    * @param nameKey   translation key of the item's name (a readable default label)
    * @param count     stack size (1 for guns)
    */
   public record Captured(String itemId, @Nullable String snbt, String nameKey, int count) {
   }

   /** Exactly one of {@code captured} and {@code error} is set. */
   public record Result(@Nullable Captured captured, @Nullable Error error) {
      static Result failed(Error error) {
         return new Result(null, error);
      }
   }

   /** Captures a non-empty stack for a slot. */
   public static Result capture(LoadoutSlot slot, ItemStack stack) {
      if (LoadoutPresetDef.isWeaponSlot(slot)) {
         if (!TaczGunBridge.isGun(stack)) {
            return Result.failed(Error.NOT_A_GUN);
         }

         String gunId = TaczGunBridge.gunId(stack);
         if (gunId == null) {
            return Result.failed(Error.NO_GUN_ID);
         }

         return new Result(new Captured(gunId, TaczGunBridge.snapshotGunNbt(stack), stack.getItem().getDescriptionId(stack), 1), null);
      }

      ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
      if (key == null) {
         return Result.failed(Error.NO_ITEM_ID);
      }

      return new Result(new Captured(key.toString(), snapshotItemNbt(stack), stack.getItem().getDescriptionId(stack), stack.getCount()), null);
   }

   /** Full stack SNBT ({@code id}, {@code Count}, {@code tag}), or null when it cannot be saved. */
   @Nullable
   public static String snapshotItemNbt(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return null;
      }

      try {
         CompoundTag tag = new CompoundTag();
         stack.save(tag);
         return tag.toString();
      } catch (Throwable e) {
         return null;
      }
   }
}

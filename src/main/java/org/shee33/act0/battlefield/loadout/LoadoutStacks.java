package org.shee33.act0.battlefield.loadout;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.integration.TaczGunBridge;

/**
 * Builds the item stack a loadout entry stands for. Shared by the server (issuing gear) and the
 * client (icons in deploy/customize screens), so both sides show and give the same thing.
 *
 * <p>Weapon slots: {@code itemId} is a TaCZ gun id; the stored SNBT is merged onto the built gun
 * (attachments etc.) and {@code ammo > 0} sets the magazine. Other slots: a full item SNBT wins,
 * else the registry item.
 */
public final class LoadoutStacks {
   private LoadoutStacks() {
   }

   /**
    * @param stack   the built stack, {@link ItemStack#EMPTY} on failure
    * @param failure human-readable reason when the stack is empty, else null
    */
   public record Built(ItemStack stack, @Nullable String failure) {
   }

   public static Built build(LoadoutSlot slot, String itemId, int ammo, @Nullable String snbt) {
      if (LoadoutPresetDef.isWeaponSlot(slot)) {
         ItemStack gun = TaczGunBridge.createGun(itemId);
         if (gun.isEmpty()) {
            String reason = TaczGunBridge.isAvailable() ? "TaCZ 里没有这把枪，可能是资源包变更后配装未更新" : "服务器未安装 TaCZ，无法发放枪械";
            return new Built(ItemStack.EMPTY, reason);
         }

         TaczGunBridge.applyGunSnapshot(gun, snbt);
         if (ammo > 0) {
            TaczGunBridge.setDummyAmmo(gun, ammo);
         }

         return new Built(gun, null);
      }

      ItemStack fromSnapshot = restoreFromSnapshot(snbt);
      if (!fromSnapshot.isEmpty()) {
         return new Built(fromSnapshot, null);
      }

      ResourceLocation id = ResourceLocation.tryParse(itemId);
      Item item = id == null ? null : ForgeRegistries.ITEMS.getValue(id);
      if (item == null) {
         return new Built(ItemStack.EMPTY, "物品注册表里没有这个 ID");
      }

      return new Built(new ItemStack(item), null);
   }

   private static ItemStack restoreFromSnapshot(@Nullable String snbt) {
      if (snbt == null || snbt.isBlank()) {
         return ItemStack.EMPTY;
      }

      try {
         CompoundTag tag = TagParser.parseTag(snbt);
         return ItemStack.of(tag);
      } catch (Throwable e) {
         return ItemStack.EMPTY;
      }
   }
}

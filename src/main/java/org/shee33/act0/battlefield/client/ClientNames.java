package org.shee33.act0.battlefield.client;

import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.shee33.act0.battlefield.integration.TaczGunBridge;

public final class ClientNames {
   private ClientNames() {
   }

   public static String resolve(String name) {
      return name != null && !name.isEmpty() ? Component.translatable(name).getString() : name;
   }

   public static String itemName(@Nullable String itemId) {
      return itemName(itemId, null);
   }

   public static String itemName(@Nullable String itemId, @Nullable String displayKey) {
      if (itemId != null && !itemId.isEmpty()) {
         String gunName = TaczGunBridge.clientGunDisplayName(itemId);
         if (gunName != null) {
            return gunName;
         }

         if (displayKey != null && !displayKey.isBlank()) {
            return Component.translatable(displayKey).getString();
         }

         ResourceLocation id = ResourceLocation.tryParse(itemId);
         Item item = id == null ? null : (Item)ForgeRegistries.ITEMS.getValue(id);
         return item == null ? itemId : new ItemStack(item).getHoverName().getString();
      } else {
         return "空槽位";
      }
   }
}

package org.shee33.act0.battlefield.network;

import net.minecraft.network.FriendlyByteBuf;

public record DeploySlotDto(int slotIndex, String itemId, int ammo, String displayKey) {
   public DeploySlotDto {
      itemId = itemId == null ? "" : itemId;
      displayKey = displayKey == null ? "" : displayKey;
   }

   public boolean isEmpty() {
      return this.itemId.isEmpty();
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.slotIndex);
      buf.writeUtf(this.itemId);
      buf.writeVarInt(this.ammo);
      buf.writeUtf(this.displayKey);
   }

   public static DeploySlotDto decode(FriendlyByteBuf buf) {
      return new DeploySlotDto(buf.readVarInt(), buf.readUtf(), buf.readVarInt(), buf.readUtf());
   }
}

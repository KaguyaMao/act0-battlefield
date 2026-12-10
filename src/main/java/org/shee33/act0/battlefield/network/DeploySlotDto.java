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
      buf.m_130130_(this.slotIndex);
      buf.m_130070_(this.itemId);
      buf.m_130130_(this.ammo);
      buf.m_130070_(this.displayKey);
   }

   public static DeploySlotDto decode(FriendlyByteBuf buf) {
      return new DeploySlotDto(buf.m_130242_(), buf.m_130277_(), buf.m_130242_(), buf.m_130277_());
   }
}

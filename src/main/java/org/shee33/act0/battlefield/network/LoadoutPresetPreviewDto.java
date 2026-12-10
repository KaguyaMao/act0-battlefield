package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record LoadoutPresetPreviewDto(String id, String displayName, List<DeploySlotDto> slots, List<String> armor) {
   private static final int MAX_SLOTS = 16;
   private static final int ARMOR_SLOTS = 4;

   public LoadoutPresetPreviewDto {
      armor = armor == null ? List.of() : List.copyOf(armor);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130070_(this.id);
      buf.m_130070_(this.displayName);
      buf.m_130130_(this.slots.size());

      for (DeploySlotDto slot : this.slots) {
         slot.encode(buf);
      }

      buf.m_130130_(this.armor.size());

      for (String a : this.armor) {
         buf.m_130070_(a == null ? "" : a);
      }
   }

   public static LoadoutPresetPreviewDto decode(FriendlyByteBuf buf) {
      String id = buf.m_130277_();
      String displayName = buf.m_130277_();
      int n = Math.max(0, Math.min(buf.m_130242_(), 16));
      List<DeploySlotDto> slots = new ArrayList<>(n);

      for (int i = 0; i < n; i++) {
         slots.add(DeploySlotDto.decode(buf));
      }

      int armorCount = Math.max(0, Math.min(buf.m_130242_(), 4));
      List<String> armor = new ArrayList<>(armorCount);

      for (int i = 0; i < armorCount; i++) {
         armor.add(buf.m_130277_());
      }

      return new LoadoutPresetPreviewDto(id, displayName, slots, armor);
   }
}

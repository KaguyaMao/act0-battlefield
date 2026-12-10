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
      buf.writeUtf(this.id);
      buf.writeUtf(this.displayName);
      buf.writeVarInt(this.slots.size());

      for (DeploySlotDto slot : this.slots) {
         slot.encode(buf);
      }

      buf.writeVarInt(this.armor.size());

      for (String a : this.armor) {
         buf.writeUtf(a == null ? "" : a);
      }
   }

   public static LoadoutPresetPreviewDto decode(FriendlyByteBuf buf) {
      String id = buf.readUtf();
      String displayName = buf.readUtf();
      int n = Math.max(0, Math.min(buf.readVarInt(), 16));
      List<DeploySlotDto> slots = new ArrayList<>(n);

      for (int i = 0; i < n; i++) {
         slots.add(DeploySlotDto.decode(buf));
      }

      int armorCount = Math.max(0, Math.min(buf.readVarInt(), 4));
      List<String> armor = new ArrayList<>(armorCount);

      for (int i = 0; i < armorCount; i++) {
         armor.add(buf.readUtf());
      }

      return new LoadoutPresetPreviewDto(id, displayName, slots, armor);
   }
}

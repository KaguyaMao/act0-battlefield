package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record DeployLoadoutDto(String classId, String presetId, String presetName, List<DeploySlotDto> slots) {
   private static final int MAX_SLOTS = 16;

   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.classId);
      buf.writeUtf(this.presetId);
      buf.writeUtf(this.presetName);
      buf.writeVarInt(this.slots.size());

      for (DeploySlotDto slot : this.slots) {
         slot.encode(buf);
      }
   }

   public static DeployLoadoutDto decode(FriendlyByteBuf buf) {
      String classId = buf.readUtf();
      String presetId = buf.readUtf();
      String presetName = buf.readUtf();
      int n = Math.max(0, Math.min(buf.readVarInt(), 16));
      List<DeploySlotDto> slots = new ArrayList<>(n);

      for (int i = 0; i < n; i++) {
         slots.add(DeploySlotDto.decode(buf));
      }

      return new DeployLoadoutDto(classId, presetId, presetName, slots);
   }

   public static DeployLoadoutDto empty() {
      return new DeployLoadoutDto("", "", "", List.of());
   }
}

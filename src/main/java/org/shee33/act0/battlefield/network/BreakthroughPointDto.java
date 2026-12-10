package org.shee33.act0.battlefield.network;

import net.minecraft.network.FriendlyByteBuf;

public record BreakthroughPointDto(
   int pointId, String name, int owner, int pressure, int progress, boolean locked, int sectorIndex, double x, double y, double z
) {
   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.pointId);
      buf.writeUtf(this.name);
      buf.writeVarInt(this.owner);
      buf.writeVarInt(this.pressure);
      buf.writeVarInt(this.progress);
      buf.writeBoolean(this.locked);
      buf.writeVarInt(this.sectorIndex);
      buf.writeDouble(this.x);
      buf.writeDouble(this.y);
      buf.writeDouble(this.z);
   }

   public static BreakthroughPointDto decode(FriendlyByteBuf buf) {
      return new BreakthroughPointDto(
         buf.readVarInt(),
         buf.readUtf(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readBoolean(),
         buf.readVarInt(),
         buf.readDouble(),
         buf.readDouble(),
         buf.readDouble()
      );
   }
}

package org.shee33.act0.battlefield.network;

import net.minecraft.network.FriendlyByteBuf;

public record BreakthroughPointDto(
   int pointId, String name, int owner, int pressure, int progress, boolean locked, int sectorIndex, double x, double y, double z
) {
   public void encode(FriendlyByteBuf buf) {
      buf.m_130130_(this.pointId);
      buf.m_130070_(this.name);
      buf.m_130130_(this.owner);
      buf.m_130130_(this.pressure);
      buf.m_130130_(this.progress);
      buf.writeBoolean(this.locked);
      buf.m_130130_(this.sectorIndex);
      buf.writeDouble(this.x);
      buf.writeDouble(this.y);
      buf.writeDouble(this.z);
   }

   public static BreakthroughPointDto decode(FriendlyByteBuf buf) {
      return new BreakthroughPointDto(
         buf.m_130242_(),
         buf.m_130277_(),
         buf.m_130242_(),
         buf.m_130242_(),
         buf.m_130242_(),
         buf.readBoolean(),
         buf.m_130242_(),
         buf.readDouble(),
         buf.readDouble(),
         buf.readDouble()
      );
   }
}

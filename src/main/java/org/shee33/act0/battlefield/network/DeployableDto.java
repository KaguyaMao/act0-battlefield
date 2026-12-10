package org.shee33.act0.battlefield.network;

import net.minecraft.network.FriendlyByteBuf;

public record DeployableDto(int kind, double x, double y, double z, int remainingTicks) {
   public void encode(FriendlyByteBuf buf) {
      buf.m_130130_(this.kind);
      buf.writeDouble(this.x);
      buf.writeDouble(this.y);
      buf.writeDouble(this.z);
      buf.m_130130_(this.remainingTicks);
   }

   public static DeployableDto decode(FriendlyByteBuf buf) {
      return new DeployableDto(buf.m_130242_(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.m_130242_());
   }
}

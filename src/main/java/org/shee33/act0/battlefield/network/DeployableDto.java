package org.shee33.act0.battlefield.network;

import net.minecraft.network.FriendlyByteBuf;

public record DeployableDto(int kind, double x, double y, double z, int remainingTicks) {
   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.kind);
      buf.writeDouble(this.x);
      buf.writeDouble(this.y);
      buf.writeDouble(this.z);
      buf.writeVarInt(this.remainingTicks);
   }

   public static DeployableDto decode(FriendlyByteBuf buf) {
      return new DeployableDto(buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt());
   }
}

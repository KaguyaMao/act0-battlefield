package org.shee33.act0.battlefield.network;

import net.minecraft.network.FriendlyByteBuf;

public record DownedMateDto(String name, double x, double y, double z, int remainingSeconds) {
   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.name);
      buf.writeDouble(this.x);
      buf.writeDouble(this.y);
      buf.writeDouble(this.z);
      buf.writeVarInt(this.remainingSeconds);
   }

   public static DownedMateDto decode(FriendlyByteBuf buf) {
      return new DownedMateDto(buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt());
   }
}

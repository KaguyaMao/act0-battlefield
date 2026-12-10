package org.shee33.act0.battlefield.network;

import net.minecraft.network.FriendlyByteBuf;

public record DeployAllyDto(String id, String name, int entityId, double x, double y, double z) {
   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.id);
      buf.writeUtf(this.name);
      buf.writeVarInt(this.entityId);
      buf.writeDouble(this.x);
      buf.writeDouble(this.y);
      buf.writeDouble(this.z);
   }

   public static DeployAllyDto decode(FriendlyByteBuf buf) {
      return new DeployAllyDto(buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble());
   }
}

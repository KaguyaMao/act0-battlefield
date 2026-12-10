package org.shee33.act0.battlefield.network;

import net.minecraft.network.FriendlyByteBuf;

public record DeploySquadMateDto(String id, String name, int entityId, boolean deployable, double x, double y, double z) {
   public void encode(FriendlyByteBuf buf) {
      buf.m_130070_(this.id);
      buf.m_130070_(this.name);
      buf.m_130130_(this.entityId);
      buf.writeBoolean(this.deployable);
      buf.writeDouble(this.x);
      buf.writeDouble(this.y);
      buf.writeDouble(this.z);
   }

   public static DeploySquadMateDto decode(FriendlyByteBuf buf) {
      return new DeploySquadMateDto(buf.m_130277_(), buf.m_130277_(), buf.m_130242_(), buf.readBoolean(), buf.readDouble(), buf.readDouble(), buf.readDouble());
   }
}

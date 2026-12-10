package org.shee33.act0.battlefield.network;

import net.minecraft.network.FriendlyByteBuf;

public record SquadMateHudDto(String name, int healthPct, boolean alive, boolean self, boolean downed, boolean isSquadLeader, double x, double z) {
   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.name);
      buf.writeVarInt(this.healthPct);
      buf.writeBoolean(this.alive);
      buf.writeBoolean(this.self);
      buf.writeBoolean(this.downed);
      buf.writeBoolean(this.isSquadLeader);
      buf.writeDouble(this.x);
      buf.writeDouble(this.z);
   }

   public static SquadMateHudDto decode(FriendlyByteBuf buf) {
      return new SquadMateHudDto(
         buf.readUtf(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readDouble(), buf.readDouble()
      );
   }
}

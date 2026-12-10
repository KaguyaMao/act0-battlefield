package org.shee33.act0.battlefield.network;

import net.minecraft.network.FriendlyByteBuf;

public record TabEntryDto(String name, int faction, int kills, int deaths, int ping, int state, int squad) {
   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.name);
      buf.writeVarInt(this.faction);
      buf.writeVarInt(this.kills);
      buf.writeVarInt(this.deaths);
      buf.writeVarInt(this.ping);
      buf.writeVarInt(this.state);
      buf.writeVarInt(this.squad);
   }

   public static TabEntryDto decode(FriendlyByteBuf buf) {
      return new TabEntryDto(buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
   }
}

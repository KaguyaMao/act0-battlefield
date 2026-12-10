package org.shee33.act0.battlefield.network;

import net.minecraft.network.FriendlyByteBuf;

public record BattlefieldRoomDto(
   String roomKey,
   String displayName,
   boolean breakthrough,
   String mapName,
   boolean running,
   int cur,
   int max,
   int minToStart,
   boolean viewerIn,
   String faction1Name,
   String faction2Name,
   int tickets1,
   int tickets2,
   int ticketsMax,
   int elapsedSeconds
) {
   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.roomKey);
      buf.writeUtf(this.displayName);
      buf.writeBoolean(this.breakthrough);
      buf.writeUtf(this.mapName);
      buf.writeBoolean(this.running);
      buf.writeVarInt(this.cur);
      buf.writeVarInt(this.max);
      buf.writeVarInt(this.minToStart);
      buf.writeBoolean(this.viewerIn);
      buf.writeUtf(this.faction1Name);
      buf.writeUtf(this.faction2Name);
      buf.writeVarInt(this.tickets1);
      buf.writeVarInt(this.tickets2);
      buf.writeVarInt(this.ticketsMax);
      buf.writeVarInt(this.elapsedSeconds);
   }

   public static BattlefieldRoomDto decode(FriendlyByteBuf buf) {
      return new BattlefieldRoomDto(
         buf.readUtf(),
         buf.readUtf(),
         buf.readBoolean(),
         buf.readUtf(),
         buf.readBoolean(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readBoolean(),
         buf.readUtf(),
         buf.readUtf(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readVarInt()
      );
   }
}

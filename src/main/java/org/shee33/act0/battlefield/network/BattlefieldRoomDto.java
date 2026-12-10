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
      buf.m_130070_(this.roomKey);
      buf.m_130070_(this.displayName);
      buf.writeBoolean(this.breakthrough);
      buf.m_130070_(this.mapName);
      buf.writeBoolean(this.running);
      buf.m_130130_(this.cur);
      buf.m_130130_(this.max);
      buf.m_130130_(this.minToStart);
      buf.writeBoolean(this.viewerIn);
      buf.m_130070_(this.faction1Name);
      buf.m_130070_(this.faction2Name);
      buf.m_130130_(this.tickets1);
      buf.m_130130_(this.tickets2);
      buf.m_130130_(this.ticketsMax);
      buf.m_130130_(this.elapsedSeconds);
   }

   public static BattlefieldRoomDto decode(FriendlyByteBuf buf) {
      return new BattlefieldRoomDto(
         buf.m_130277_(),
         buf.m_130277_(),
         buf.readBoolean(),
         buf.m_130277_(),
         buf.readBoolean(),
         buf.m_130242_(),
         buf.m_130242_(),
         buf.m_130242_(),
         buf.readBoolean(),
         buf.m_130277_(),
         buf.m_130277_(),
         buf.m_130242_(),
         buf.m_130242_(),
         buf.m_130242_(),
         buf.m_130242_()
      );
   }
}

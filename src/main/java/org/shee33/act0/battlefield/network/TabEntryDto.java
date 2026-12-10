package org.shee33.act0.battlefield.network;

import net.minecraft.network.FriendlyByteBuf;

public record TabEntryDto(String name, int faction, int kills, int deaths, int ping, int state, int squad) {
   public void encode(FriendlyByteBuf buf) {
      buf.m_130070_(this.name);
      buf.m_130130_(this.faction);
      buf.m_130130_(this.kills);
      buf.m_130130_(this.deaths);
      buf.m_130130_(this.ping);
      buf.m_130130_(this.state);
      buf.m_130130_(this.squad);
   }

   public static TabEntryDto decode(FriendlyByteBuf buf) {
      return new TabEntryDto(buf.m_130277_(), buf.m_130242_(), buf.m_130242_(), buf.m_130242_(), buf.m_130242_(), buf.m_130242_(), buf.m_130242_());
   }
}

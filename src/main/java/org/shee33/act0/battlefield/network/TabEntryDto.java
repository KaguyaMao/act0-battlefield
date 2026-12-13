package org.shee33.act0.battlefield.network;

import net.minecraft.network.FriendlyByteBuf;

/**
 * One scoreboard row.
 *
 * @param state  0 alive, 1 deploying, 2 offline, 3 downed
 * @param squad  1-based squad number, 0 = none
 * @param score  round score ({@link org.shee33.act0.battlefield.match.MatchScore})
 */
public record TabEntryDto(String name, int faction, int kills, int deaths, int ping, int state, int squad, int score, int assists) {
   /** Scoreboard order: score, then kills, then fewer deaths, then name. */
   public static final java.util.Comparator<TabEntryDto> BY_SCORE = java.util.Comparator.comparingInt(TabEntryDto::score)
      .reversed()
      .thenComparing(java.util.Comparator.comparingInt(TabEntryDto::kills).reversed())
      .thenComparingInt(TabEntryDto::deaths)
      .thenComparing(TabEntryDto::name);

   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.name);
      buf.writeVarInt(this.faction);
      buf.writeVarInt(this.kills);
      buf.writeVarInt(this.deaths);
      buf.writeVarInt(this.ping);
      buf.writeVarInt(this.state);
      buf.writeVarInt(this.squad);
      buf.writeVarInt(this.score);
      buf.writeVarInt(this.assists);
   }

   public static TabEntryDto decode(FriendlyByteBuf buf) {
      return new TabEntryDto(
         buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()
      );
   }
}

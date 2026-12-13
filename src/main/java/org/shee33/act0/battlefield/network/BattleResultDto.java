package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record BattleResultDto(
   int winnerFaction,
   int myFaction,
   int alphaTickets,
   int bravoTickets,
   String alphaName,
   String bravoName,
   int myKills,
   int myDeaths,
   List<TabEntryDto> leaderboard,
   String topCapturer,
   int topCapturerTime,
   String bestSquad,
   int bestSquadScore,
   int matchSeconds,
   int sectorsCaptured,
   int totalSectors,
   String modeLabel,
   String mapLabel
) {
   private static final int MAX_LIST_ENTRIES = 256;

   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.winnerFaction);
      buf.writeVarInt(this.myFaction);
      buf.writeVarInt(this.alphaTickets);
      buf.writeVarInt(this.bravoTickets);
      buf.writeUtf(this.alphaName);
      buf.writeUtf(this.bravoName);
      buf.writeVarInt(this.myKills);
      buf.writeVarInt(this.myDeaths);
      buf.writeVarInt(this.leaderboard.size());

      for (TabEntryDto entry : this.leaderboard) {
         entry.encode(buf);
      }

      buf.writeUtf(this.topCapturer);
      buf.writeVarInt(this.topCapturerTime);
      buf.writeUtf(this.bestSquad);
      buf.writeVarInt(this.bestSquadScore);
      buf.writeVarInt(this.matchSeconds);
      buf.writeVarInt(this.sectorsCaptured);
      buf.writeVarInt(this.totalSectors);
      buf.writeUtf(this.modeLabel, 16);
      buf.writeUtf(this.mapLabel, 64);
   }

   public static BattleResultDto decode(FriendlyByteBuf buf) {
      int winner = buf.readVarInt();
      int mine = buf.readVarInt();
      int alpha = buf.readVarInt();
      int bravo = buf.readVarInt();
      String alphaName = buf.readUtf();
      String bravoName = buf.readUtf();
      int myKills = buf.readVarInt();
      int myDeaths = buf.readVarInt();
      int n = Math.max(0, Math.min(buf.readVarInt(), 256));
      List<TabEntryDto> entries = new ArrayList<>(n);

      for (int i = 0; i < n; i++) {
         entries.add(TabEntryDto.decode(buf));
      }

      String tc = buf.readUtf();
      int tct = buf.readVarInt();
      String bs = buf.readUtf();
      int bsk = buf.readVarInt();
      int matchSeconds = buf.readVarInt();
      int sectorsCaptured = buf.readVarInt();
      int totalSectors = buf.readVarInt();
      String modeLabel = buf.readUtf(16);
      String mapLabel = buf.readUtf(64);
      return new BattleResultDto(
         winner, mine, alpha, bravo, alphaName, bravoName, myKills, myDeaths, entries, tc, tct, bs, bsk, matchSeconds, sectorsCaptured, totalSectors, modeLabel, mapLabel);
   }
}

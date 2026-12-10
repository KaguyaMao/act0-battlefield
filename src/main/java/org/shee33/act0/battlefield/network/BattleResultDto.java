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
   int bestSquadKills,
   int matchSeconds,
   int sectorsCaptured,
   int totalSectors
) {
   private static final int MAX_LIST_ENTRIES = 256;

   public void encode(FriendlyByteBuf buf) {
      buf.m_130130_(this.winnerFaction);
      buf.m_130130_(this.myFaction);
      buf.m_130130_(this.alphaTickets);
      buf.m_130130_(this.bravoTickets);
      buf.m_130070_(this.alphaName);
      buf.m_130070_(this.bravoName);
      buf.m_130130_(this.myKills);
      buf.m_130130_(this.myDeaths);
      buf.m_130130_(this.leaderboard.size());

      for (TabEntryDto entry : this.leaderboard) {
         entry.encode(buf);
      }

      buf.m_130070_(this.topCapturer);
      buf.m_130130_(this.topCapturerTime);
      buf.m_130070_(this.bestSquad);
      buf.m_130130_(this.bestSquadKills);
      buf.m_130130_(this.matchSeconds);
      buf.m_130130_(this.sectorsCaptured);
      buf.m_130130_(this.totalSectors);
   }

   public static BattleResultDto decode(FriendlyByteBuf buf) {
      int winner = buf.m_130242_();
      int mine = buf.m_130242_();
      int alpha = buf.m_130242_();
      int bravo = buf.m_130242_();
      String alphaName = buf.m_130277_();
      String bravoName = buf.m_130277_();
      int myKills = buf.m_130242_();
      int myDeaths = buf.m_130242_();
      int n = Math.max(0, Math.min(buf.m_130242_(), 256));
      List<TabEntryDto> entries = new ArrayList<>(n);

      for (int i = 0; i < n; i++) {
         entries.add(TabEntryDto.decode(buf));
      }

      String tc = buf.m_130277_();
      int tct = buf.m_130242_();
      String bs = buf.m_130277_();
      int bsk = buf.m_130242_();
      int matchSeconds = buf.m_130242_();
      int sectorsCaptured = buf.m_130242_();
      int totalSectors = buf.m_130242_();
      return new BattleResultDto(
         winner, mine, alpha, bravo, alphaName, bravoName, myKills, myDeaths, entries, tc, tct, bs, bsk, matchSeconds, sectorsCaptured, totalSectors
      );
   }
}

package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record BattleTabDto(
   int myFaction, int alphaTickets, int bravoTickets, String alphaName, String bravoName, List<TabEntryDto> alpha, List<TabEntryDto> bravo
) {
   private static final int MAX_LIST_ENTRIES = 256;

   public void encode(FriendlyByteBuf buf) {
      buf.m_130130_(this.myFaction);
      buf.m_130130_(this.alphaTickets);
      buf.m_130130_(this.bravoTickets);
      buf.m_130070_(this.alphaName);
      buf.m_130070_(this.bravoName);
      buf.m_130130_(this.alpha.size());

      for (TabEntryDto e : this.alpha) {
         e.encode(buf);
      }

      buf.m_130130_(this.bravo.size());

      for (TabEntryDto e : this.bravo) {
         e.encode(buf);
      }
   }

   public static BattleTabDto decode(FriendlyByteBuf buf) {
      int myFaction = buf.m_130242_();
      int alphaTickets = buf.m_130242_();
      int bravoTickets = buf.m_130242_();
      String alphaName = buf.m_130277_();
      String bravoName = buf.m_130277_();
      int an = Math.max(0, Math.min(buf.m_130242_(), 256));
      List<TabEntryDto> alpha = new ArrayList<>(an);

      for (int i = 0; i < an; i++) {
         alpha.add(TabEntryDto.decode(buf));
      }

      int bn = Math.max(0, Math.min(buf.m_130242_(), 256));
      List<TabEntryDto> bravo = new ArrayList<>(bn);

      for (int i = 0; i < bn; i++) {
         bravo.add(TabEntryDto.decode(buf));
      }

      return new BattleTabDto(myFaction, alphaTickets, bravoTickets, alphaName, bravoName, alpha, bravo);
   }
}

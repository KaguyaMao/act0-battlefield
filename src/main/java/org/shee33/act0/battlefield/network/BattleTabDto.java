package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record BattleTabDto(
   int myFaction, int alphaTickets, int bravoTickets, String alphaName, String bravoName, List<TabEntryDto> alpha, List<TabEntryDto> bravo
) {
   private static final int MAX_LIST_ENTRIES = 256;

   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.myFaction);
      buf.writeVarInt(this.alphaTickets);
      buf.writeVarInt(this.bravoTickets);
      buf.writeUtf(this.alphaName);
      buf.writeUtf(this.bravoName);
      buf.writeVarInt(this.alpha.size());

      for (TabEntryDto e : this.alpha) {
         e.encode(buf);
      }

      buf.writeVarInt(this.bravo.size());

      for (TabEntryDto e : this.bravo) {
         e.encode(buf);
      }
   }

   public static BattleTabDto decode(FriendlyByteBuf buf) {
      int myFaction = buf.readVarInt();
      int alphaTickets = buf.readVarInt();
      int bravoTickets = buf.readVarInt();
      String alphaName = buf.readUtf();
      String bravoName = buf.readUtf();
      int an = Math.max(0, Math.min(buf.readVarInt(), 256));
      List<TabEntryDto> alpha = new ArrayList<>(an);

      for (int i = 0; i < an; i++) {
         alpha.add(TabEntryDto.decode(buf));
      }

      int bn = Math.max(0, Math.min(buf.readVarInt(), 256));
      List<TabEntryDto> bravo = new ArrayList<>(bn);

      for (int i = 0; i < bn; i++) {
         bravo.add(TabEntryDto.decode(buf));
      }

      return new BattleTabDto(myFaction, alphaTickets, bravoTickets, alphaName, bravoName, alpha, bravo);
   }
}

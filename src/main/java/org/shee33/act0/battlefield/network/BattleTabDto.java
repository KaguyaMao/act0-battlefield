package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Scoreboard snapshot for one viewer.
 *
 * @param alphaTickets tickets, or -1 when that side has none (Breakthrough defenders)
 * @param modeLabel    "征服" / "突破"
 * @param mapLabel     arena name
 */
public record BattleTabDto(
   int myFaction,
   int alphaTickets,
   int bravoTickets,
   String alphaName,
   String bravoName,
   List<TabEntryDto> alpha,
   List<TabEntryDto> bravo,
   String modeLabel,
   String mapLabel
) {
   private static final int MAX_LIST_ENTRIES = 256;

   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.myFaction);
      buf.writeInt(this.alphaTickets);
      buf.writeInt(this.bravoTickets);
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
      buf.writeUtf(this.modeLabel, 16);
      buf.writeUtf(this.mapLabel, 64);
   }

   public static BattleTabDto decode(FriendlyByteBuf buf) {
      int myFaction = buf.readVarInt();
      int alphaTickets = buf.readInt();
      int bravoTickets = buf.readInt();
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

      String modeLabel = buf.readUtf(16);
      String mapLabel = buf.readUtf(64);
      return new BattleTabDto(myFaction, alphaTickets, bravoTickets, alphaName, bravoName, alpha, bravo, modeLabel, mapLabel);
   }
}

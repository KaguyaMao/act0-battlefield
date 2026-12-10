package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;

public record BreakthroughHudDto(
   boolean show,
   int attackerTickets,
   int maxTickets,
   int currentSectorId,
   int totalSectors,
   List<BreakthroughPointDto> points,
   List<SquadMateHudDto> squad,
   int phase,
   int winner,
   String focusName,
   int focusState,
   int focusProgress,
   String beingRevivedByName,
   int beingRevivedProgress
) {
   private static final int MAX_LIST_ENTRIES = 256;

   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.show);
      buf.m_130130_(this.attackerTickets);
      buf.m_130130_(this.maxTickets);
      buf.m_130130_(this.currentSectorId);
      buf.m_130130_(this.totalSectors);
      buf.m_130130_(this.points.size());

      for (BreakthroughPointDto p : this.points) {
         p.encode(buf);
      }

      buf.m_130130_(this.squad.size());

      for (SquadMateHudDto s : this.squad) {
         s.encode(buf);
      }

      buf.m_130130_(this.phase);
      buf.m_130130_(this.winner);
      buf.m_130070_(this.focusName);
      buf.m_130130_(this.focusState);
      buf.m_130130_(this.focusProgress);
      buf.m_130070_(this.beingRevivedByName);
      buf.m_130130_(this.beingRevivedProgress);
   }

   public static BreakthroughHudDto decode(FriendlyByteBuf buf) {
      boolean show = buf.readBoolean();
      if (!show) {
         return new BreakthroughHudDto(false, 0, 0, 0, 0, List.of(), List.of(), 0, 0, "", 0, 0, "", 0);
      }

      int attackerTickets = buf.m_130242_();
      int maxTickets = buf.m_130242_();
      int currentSectorId = buf.m_130242_();
      int totalSectors = buf.m_130242_();
      List<BreakthroughPointDto> points = readList(buf, BreakthroughPointDto::decode);
      List<SquadMateHudDto> squad = readList(buf, SquadMateHudDto::decode);
      int phase = buf.m_130242_();
      int winner = buf.m_130242_();
      String focusName = buf.m_130277_();
      int focusState = buf.m_130242_();
      int focusProgress = buf.m_130242_();
      String beingRevivedByName = buf.m_130277_();
      int beingRevivedProgress = buf.m_130242_();
      return new BreakthroughHudDto(
         true,
         attackerTickets,
         maxTickets,
         currentSectorId,
         totalSectors,
         points,
         squad,
         phase,
         winner,
         focusName,
         focusState,
         focusProgress,
         beingRevivedByName,
         beingRevivedProgress
      );
   }

   private static <T> List<T> readList(FriendlyByteBuf buf, Function<FriendlyByteBuf, T> reader) {
      int size = Math.max(0, Math.min(buf.m_130242_(), 256));
      List<T> list = new ArrayList<>(size);

      for (int i = 0; i < size; i++) {
         list.add(reader.apply(buf));
      }

      return list;
   }
}

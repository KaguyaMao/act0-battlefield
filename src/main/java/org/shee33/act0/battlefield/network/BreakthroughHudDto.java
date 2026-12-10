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
      buf.writeVarInt(this.attackerTickets);
      buf.writeVarInt(this.maxTickets);
      buf.writeVarInt(this.currentSectorId);
      buf.writeVarInt(this.totalSectors);
      buf.writeVarInt(this.points.size());

      for (BreakthroughPointDto p : this.points) {
         p.encode(buf);
      }

      buf.writeVarInt(this.squad.size());

      for (SquadMateHudDto s : this.squad) {
         s.encode(buf);
      }

      buf.writeVarInt(this.phase);
      buf.writeVarInt(this.winner);
      buf.writeUtf(this.focusName);
      buf.writeVarInt(this.focusState);
      buf.writeVarInt(this.focusProgress);
      buf.writeUtf(this.beingRevivedByName);
      buf.writeVarInt(this.beingRevivedProgress);
   }

   public static BreakthroughHudDto decode(FriendlyByteBuf buf) {
      boolean show = buf.readBoolean();
      if (!show) {
         return new BreakthroughHudDto(false, 0, 0, 0, 0, List.of(), List.of(), 0, 0, "", 0, 0, "", 0);
      }

      int attackerTickets = buf.readVarInt();
      int maxTickets = buf.readVarInt();
      int currentSectorId = buf.readVarInt();
      int totalSectors = buf.readVarInt();
      List<BreakthroughPointDto> points = readList(buf, BreakthroughPointDto::decode);
      List<SquadMateHudDto> squad = readList(buf, SquadMateHudDto::decode);
      int phase = buf.readVarInt();
      int winner = buf.readVarInt();
      String focusName = buf.readUtf();
      int focusState = buf.readVarInt();
      int focusProgress = buf.readVarInt();
      String beingRevivedByName = buf.readUtf();
      int beingRevivedProgress = buf.readVarInt();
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
      int size = Math.max(0, Math.min(buf.readVarInt(), 256));
      List<T> list = new ArrayList<>(size);

      for (int i = 0; i < size; i++) {
         list.add(reader.apply(buf));
      }

      return list;
   }
}

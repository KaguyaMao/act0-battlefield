package org.shee33.act0.battlefield.network;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Per-viewer snapshot of the formation flow: what the vote / reveal screens and the flow line draw.
 *
 * <p>Information hiding follows Espetro: a side only sees its own candidates and vote counts, and
 * the opponent's formation stays hidden until the reveal.
 *
 * @param active         false tells the client to close formation screens
 * @param stage          {@code FormationFlow.Stage} ordinal; DONE once the vote part is over
 * @param flowStep       {@code FlowStep} ordinal for the flow line (continues into deploy/battle/result)
 * @param modeLabel      match mode shown in the header, e.g. "征服"
 * @param mySide         viewer's side ({@code ALPHA}/{@code BRAVO}), blank for spectators
 * @param firstSide      side that votes first
 * @param votingSide     side voting now, blank during reveal/after
 * @param remainingTicks ticks left in the current stage (20 per second)
 * @param stageTicks     full length of the current stage, for the countdown bar
 * @param candidates     viewer's own candidates while their side votes; otherwise empty
 * @param voteCounts     votes per candidate, same order as {@code candidates}
 * @param myVote         candidate id the viewer voted for, blank if none
 * @param votersVoted    players of the voting side who have voted (viewer's side only)
 * @param votersTotal    players of the voting side eligible to vote (viewer's side only)
 */
public record FormationFlowDto(
   boolean active,
   int stage,
   int flowStep,
   String modeLabel,
   String mySide,
   String firstSide,
   String votingSide,
   int remainingTicks,
   int stageTicks,
   String alphaName,
   String bravoName,
   List<FormationCardDto> candidates,
   List<Integer> voteCounts,
   String myVote,
   int votersVoted,
   int votersTotal,
   @Nullable FormationCardDto alphaDecision,
   @Nullable FormationCardDto bravoDecision
) {
   private static final int MAX_CANDIDATES = 32;

   public static FormationFlowDto inactive() {
      return new FormationFlowDto(false, 3, 0, "", "", "", "", 0, 0, "", "", List.of(), List.of(), "", 0, 0, null, null);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.active);
      buf.writeVarInt(this.stage);
      buf.writeVarInt(this.flowStep);
      buf.writeUtf(this.modeLabel);
      buf.writeUtf(this.mySide);
      buf.writeUtf(this.firstSide);
      buf.writeUtf(this.votingSide);
      buf.writeVarInt(this.remainingTicks);
      buf.writeVarInt(this.stageTicks);
      buf.writeUtf(this.alphaName);
      buf.writeUtf(this.bravoName);
      NetLists.write(buf, this.candidates, FormationCardDto::encode);
      NetLists.write(buf, this.voteCounts, (count, out) -> out.writeVarInt(count));
      buf.writeUtf(this.myVote);
      buf.writeVarInt(this.votersVoted);
      buf.writeVarInt(this.votersTotal);
      writeOptional(buf, this.alphaDecision);
      writeOptional(buf, this.bravoDecision);
   }

   public static FormationFlowDto decode(FriendlyByteBuf buf) {
      return new FormationFlowDto(
         buf.readBoolean(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readUtf(),
         buf.readUtf(),
         buf.readUtf(),
         buf.readUtf(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readUtf(),
         buf.readUtf(),
         NetLists.read(buf, MAX_CANDIDATES, FormationCardDto::decode),
         NetLists.read(buf, MAX_CANDIDATES, FriendlyByteBuf::readVarInt),
         buf.readUtf(),
         buf.readVarInt(),
         buf.readVarInt(),
         readOptional(buf),
         readOptional(buf)
      );
   }

   private static void writeOptional(FriendlyByteBuf buf, @Nullable FormationCardDto card) {
      buf.writeBoolean(card != null);
      if (card != null) {
         card.encode(buf);
      }
   }

   @Nullable
   private static FormationCardDto readOptional(FriendlyByteBuf buf) {
      return buf.readBoolean() ? FormationCardDto.decode(buf) : null;
   }
}

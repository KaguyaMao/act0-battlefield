package org.shee33.act0.battlefield.formation;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import javax.annotation.Nullable;
import org.shee33.act0.battlefield.core.Faction;

/**
 * Pre-match formation selection state machine (the part of Espetro's phase chain that ACT0 lacked):
 *
 * <pre>
 *   FIRST_VOTE ──timeout──▶ SECOND_VOTE ──timeout──▶ REVEAL ──timeout──▶ DONE
 * </pre>
 *
 * <p>The first side votes among the pool; its winner is fixed at the end of its phase. The second
 * side then votes among candidates that exclude the first side's {@code faction_id}. REVEAL shows
 * both results before the deploy countdown starts. A side without any candidate keeps
 * {@code null} (the match then falls back to the map's legacy presets for that side) and its vote
 * phase is skipped.
 *
 * <p>Time is counted in server ticks (20 per second). Pure logic: the match feeds ticks, votes and
 * "everyone has voted" signals, and reads {@link #stage()} to drive screens and messages.
 */
public final class FormationFlow {
   /** Ticks per second on a Minecraft server. */
   public static final int TICKS_PER_SECOND = 20;

   public enum Stage {
      FIRST_VOTE,
      SECOND_VOTE,
      REVEAL,
      DONE
   }

   /**
    * @param voteTicks        duration of each side's vote
    * @param revealTicks      duration of the reveal screen
    * @param earlyFinishTicks remaining time a vote is cut to once every voter of the side has voted
    */
   public record Timing(int voteTicks, int revealTicks, int earlyFinishTicks) {
      public Timing {
         voteTicks = Math.max(1, voteTicks);
         revealTicks = Math.max(1, revealTicks);
         earlyFinishTicks = Math.max(1, earlyFinishTicks);
      }
   }

   private final FormationPool pool;
   private final Faction firstSide;
   private final Timing timing;
   private final Random random;
   private final Map<Faction, FormationVote> votes = new EnumMap<>(Faction.class);
   private final Map<Faction, FormationDef> decisions = new EnumMap<>(Faction.class);
   private Stage stage;
   private int remainingTicks;
   private int stageDurationTicks;

   public FormationFlow(FormationPool pool, Faction firstSide, Timing timing, Random random) {
      this.pool = pool;
      this.firstSide = firstSide;
      this.timing = timing;
      this.random = random;
      for (Faction side : Faction.values()) {
         this.votes.put(side, new FormationVote());
      }

      this.enter(Stage.FIRST_VOTE);
      this.skipVoteWithoutCandidates();
   }

   public Stage stage() {
      return this.stage;
   }

   public boolean isDone() {
      return this.stage == Stage.DONE;
   }

   public Faction firstSide() {
      return this.firstSide;
   }

   public Faction secondSide() {
      return this.firstSide.opponent();
   }

   /** Side currently voting, or null during reveal / after the flow. */
   @Nullable
   public Faction votingSide() {
      return switch (this.stage) {
         case FIRST_VOTE -> this.firstSide;
         case SECOND_VOTE -> this.secondSide();
         default -> null;
      };
   }

   public int remainingTicks() {
      return this.remainingTicks;
   }

   public int stageDurationTicks() {
      return this.stageDurationTicks;
   }

   /** Whole seconds left in the current stage, rounded up (what a countdown should show). */
   public int remainingSeconds() {
      return (this.remainingTicks + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
   }

   /** Candidates for a side given what is decided so far (the second side excludes the first's faction). */
   public List<FormationDef> candidatesFor(Faction side) {
      return this.pool.candidatesFor(side, this.decisions.get(side.opponent()));
   }

   @Nullable
   public FormationDef decision(Faction side) {
      return this.decisions.get(side);
   }

   public FormationVote votesOf(Faction side) {
      return this.votes.get(side);
   }

   /**
    * Records a vote.
    *
    * @return null when accepted, otherwise the reason it was refused (shown to the player)
    */
   @Nullable
   public String vote(UUID voter, Faction voterSide, String formationId) {
      Faction voting = this.votingSide();
      if (voting == null) {
         return "编制投票已结束";
      }

      if (voterSide != voting) {
         return "现在是对方的编制投票时间";
      }

      if (!this.pool.isCandidate(voterSide, this.decisions.get(voterSide.opponent()), formationId)) {
         return "该编制不在本方候选池中";
      }

      this.votes.get(voterSide).cast(voter, formationId);
      return null;
   }

   public void retract(UUID voter) {
      for (FormationVote vote : this.votes.values()) {
         vote.retract(voter);
      }
   }

   /** Shortens the current vote once every eligible voter has voted (never lengthens it). */
   public void everyoneVoted() {
      if (this.votingSide() != null) {
         this.remainingTicks = Math.min(this.remainingTicks, this.timing.earlyFinishTicks());
      }
   }

   /**
    * Advances one server tick.
    *
    * @return true when the stage changed during this tick
    */
   public boolean tick() {
      if (this.stage == Stage.DONE) {
         return false;
      }

      this.remainingTicks--;
      if (this.remainingTicks > 0) {
         return false;
      }

      this.advance();
      return true;
   }

   /** Ends the current stage now (admin skip); returns the new stage. */
   public Stage skipStage() {
      if (this.stage != Stage.DONE) {
         this.advance();
      }

      return this.stage;
   }

   private void advance() {
      switch (this.stage) {
         case FIRST_VOTE -> {
            this.decide(this.firstSide);
            this.enter(Stage.SECOND_VOTE);
            this.skipVoteWithoutCandidates();
         }
         case SECOND_VOTE -> {
            this.decide(this.secondSide());
            this.enter(Stage.REVEAL);
         }
         case REVEAL -> this.enter(Stage.DONE);
         case DONE -> {
         }
      }
   }

   private void decide(Faction side) {
      List<FormationDef> candidates = this.candidatesFor(side);
      List<String> ids = new ArrayList<>(candidates.size());
      for (FormationDef def : candidates) {
         ids.add(def.id());
      }

      String winnerId = this.votes.get(side).winner(ids, this.random);
      for (FormationDef def : candidates) {
         if (def.id().equals(winnerId)) {
            this.decisions.put(side, def);
            return;
         }
      }
   }

   /** A side with no candidate cannot vote: record no decision and move on immediately. */
   private void skipVoteWithoutCandidates() {
      Faction voting = this.votingSide();
      if (voting != null && this.candidatesFor(voting).isEmpty()) {
         this.advance();
      }
   }

   private void enter(Stage next) {
      this.stage = next;
      this.stageDurationTicks = switch (next) {
         case FIRST_VOTE, SECOND_VOTE -> this.timing.voteTicks();
         case REVEAL -> this.timing.revealTicks();
         case DONE -> 0;
      };
      this.remainingTicks = this.stageDurationTicks;
   }
}

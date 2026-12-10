package org.shee33.act0.battlefield.formation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.shee33.act0.battlefield.core.Faction;

class FormationFlowTest {
   private static final FormationFlow.Timing TIMING = new FormationFlow.Timing(100, 40, 20);

   private static FormationFlow flow(List<FormationDef> all, Faction first, long seed) {
      return new FormationFlow(FormationPool.create(all, "map", 6, seed), first, TIMING, new Random(seed));
   }

   private static void runTicks(FormationFlow flow, int ticks) {
      for (int i = 0; i < ticks; i++) {
         flow.tick();
      }
   }

   @Test
   void stagesAdvanceOnTimeout() {
      FormationFlow flow = flow(FormationTestData.formations(4), Faction.ALPHA, 1L);

      assertEquals(FormationFlow.Stage.FIRST_VOTE, flow.stage());
      assertEquals(Faction.ALPHA, flow.votingSide());
      assertEquals(5, flow.remainingSeconds());
      runTicks(flow, 99);
      assertEquals(FormationFlow.Stage.FIRST_VOTE, flow.stage());
      assertTrue(flow.tick());
      assertEquals(FormationFlow.Stage.SECOND_VOTE, flow.stage());
      assertEquals(Faction.BRAVO, flow.votingSide());
      assertNotNull(flow.decision(Faction.ALPHA));
      runTicks(flow, 100);
      assertEquals(FormationFlow.Stage.REVEAL, flow.stage());
      assertNull(flow.votingSide());
      runTicks(flow, 40);
      assertTrue(flow.isDone());
      assertFalse(flow.tick());
   }

   @Test
   void majorityVoteWinsAndSecondSideCannotPickSameFaction() {
      List<FormationDef> all = List.of(
         FormationTestData.formation("pla_heavy", "PLA"),
         FormationTestData.formation("pla_light", "PLA"),
         FormationTestData.formation("us", "USA"),
         FormationTestData.formation("ru", "RU")
      );
      FormationFlow flow = flow(all, Faction.BRAVO, 5L);
      UUID a = UUID.randomUUID();
      UUID b = UUID.randomUUID();
      UUID c = UUID.randomUUID();

      assertNull(flow.vote(a, Faction.BRAVO, "pla_heavy"));
      assertNull(flow.vote(b, Faction.BRAVO, "pla_heavy"));
      assertNull(flow.vote(c, Faction.BRAVO, "us"));
      runTicks(flow, 100);

      assertEquals("pla_heavy", flow.decision(Faction.BRAVO).id());
      assertNotNull(flow.vote(a, Faction.ALPHA, "pla_light"), "same faction_id must be refused");
      assertNull(flow.vote(a, Faction.ALPHA, "us"));
      runTicks(flow, 100);
      assertEquals("us", flow.decision(Faction.ALPHA).id());
   }

   @Test
   void votesFromTheWrongSideOrAfterVotingAreRefused() {
      FormationFlow flow = flow(FormationTestData.formations(4), Faction.ALPHA, 2L);
      UUID voter = UUID.randomUUID();

      assertEquals("现在是对方的编制投票时间", flow.vote(voter, Faction.BRAVO, "f0"));
      assertEquals("该编制不在本方候选池中", flow.vote(voter, Faction.ALPHA, "missing"));
      runTicks(flow, 200);
      assertEquals("编制投票已结束", flow.vote(voter, Faction.ALPHA, "f0"));
   }

   @Test
   void changedVoteCountsOnlyOnce() {
      FormationFlow flow = flow(FormationTestData.formations(4), Faction.ALPHA, 3L);
      UUID voter = UUID.randomUUID();

      flow.vote(voter, Faction.ALPHA, "f0");
      flow.vote(voter, Faction.ALPHA, "f1");
      runTicks(flow, 100);

      assertEquals("f1", flow.decision(Faction.ALPHA).id());
   }

   @Test
   void noVotesStillDecidesFromCandidates() {
      Set<String> seen = new HashSet<>();
      for (long seed = 0; seed < 40; seed++) {
         FormationFlow flow = flow(FormationTestData.formations(4), Faction.ALPHA, seed);
         runTicks(flow, 200);
         assertNotNull(flow.decision(Faction.ALPHA));
         assertNotNull(flow.decision(Faction.BRAVO));
         assertNotEquals(flow.decision(Faction.ALPHA).factionId(), flow.decision(Faction.BRAVO).factionId());
         seen.add(flow.decision(Faction.ALPHA).id());
      }

      assertTrue(seen.size() > 1, "random draw should not always pick the same formation");
   }

   @Test
   void everyoneVotedShortensButNeverLengthens() {
      FormationFlow flow = flow(FormationTestData.formations(4), Faction.ALPHA, 4L);

      flow.everyoneVoted();
      assertEquals(20, flow.remainingTicks());
      runTicks(flow, 15);
      flow.everyoneVoted();
      assertEquals(5, flow.remainingTicks());
   }

   @Test
   void sideWithoutCandidatesIsSkipped() {
      List<FormationDef> all = List.of(FormationTestData.formation("alpha_only", "A", Set.of(), Set.of(Faction.ALPHA)));

      FormationFlow flow = flow(all, Faction.BRAVO, 1L);

      assertEquals(FormationFlow.Stage.SECOND_VOTE, flow.stage());
      assertEquals(Faction.ALPHA, flow.votingSide());
      assertNull(flow.decision(Faction.BRAVO));
      runTicks(flow, 100);
      assertEquals("alpha_only", flow.decision(Faction.ALPHA).id());
   }

   @Test
   void skipStageEndsCurrentStageImmediately() {
      FormationFlow flow = flow(FormationTestData.formations(4), Faction.ALPHA, 9L);

      assertEquals(FormationFlow.Stage.SECOND_VOTE, flow.skipStage());
      assertEquals(FormationFlow.Stage.REVEAL, flow.skipStage());
      assertEquals(FormationFlow.Stage.DONE, flow.skipStage());
      assertEquals(FormationFlow.Stage.DONE, flow.skipStage());
   }
}

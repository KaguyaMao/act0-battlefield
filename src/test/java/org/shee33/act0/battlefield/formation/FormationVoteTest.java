package org.shee33.act0.battlefield.formation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FormationVoteTest {
   @Test
   void tiesAreBrokenBetweenLeadersOnly() {
      FormationVote vote = new FormationVote();
      vote.cast(UUID.randomUUID(), "a");
      vote.cast(UUID.randomUUID(), "b");
      Set<String> winners = new HashSet<>();
      // One generator, many draws: java.util.Random's first nextInt(2) is identical for
      // consecutive small seeds, so per-seed generators would not exercise the tie-break.
      Random random = new Random(12345L);

      for (int draw = 0; draw < 64; draw++) {
         winners.add(vote.winner(List.of("a", "b", "c"), random));
      }

      assertEquals(Set.of("a", "b"), winners);
   }

   @Test
   void votesForNonCandidatesAreIgnored() {
      FormationVote vote = new FormationVote();
      vote.cast(UUID.randomUUID(), "gone");
      vote.cast(UUID.randomUUID(), "gone");
      vote.cast(UUID.randomUUID(), "b");

      assertEquals("b", vote.winner(List.of("a", "b"), new Random(0)));
      assertEquals(0, vote.counts(List.of("a", "b")).get("a"));
   }

   @Test
   void retractRemovesTheBallot() {
      FormationVote vote = new FormationVote();
      UUID voter = UUID.randomUUID();
      vote.cast(voter, "a");

      assertTrue(vote.retract(voter));
      assertNull(vote.voteOf(voter));
      assertNull(vote.winner(List.of(), new Random(0)));
   }
}

package org.shee33.act0.battlefield.match;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class MatchScoreTest {
   private final UUID a = new UUID(0L, 1L);
   private final UUID b = new UUID(0L, 2L);

   @Test
   void awardsAccumulatePerPlayerAndReturnTheNewTotal() {
      MatchScore score = new MatchScore();
      assertEquals(100, score.award(this.a, MatchScore.Award.KILL));
      assertEquals(150, score.award(this.a, MatchScore.Award.ASSIST));
      assertEquals(350, score.award(this.a, MatchScore.Award.CAPTURE));
      assertEquals(100, score.award(this.b, MatchScore.Award.REVIVE));
      assertEquals(350, score.scoreOf(this.a));
      assertEquals(100, score.scoreOf(this.b));
   }

   @Test
   void assistsAndRevivesAreCountedSeparately() {
      MatchScore score = new MatchScore();
      score.award(this.a, MatchScore.Award.ASSIST);
      score.award(this.a, MatchScore.Award.ASSIST);
      score.award(this.a, MatchScore.Award.REVIVE);
      score.award(this.a, MatchScore.Award.KILL);
      assertEquals(2, score.assistsOf(this.a));
      assertEquals(1, score.revivesOf(this.a));
   }

   @Test
   void unknownAndRemovedPlayersHaveZero() {
      MatchScore score = new MatchScore();
      score.award(this.a, MatchScore.Award.ASSIST);
      score.remove(this.a);
      assertEquals(0, score.scoreOf(this.a));
      assertEquals(0, score.assistsOf(this.a));
      assertEquals(0, score.scoreOf(this.b));
   }
}

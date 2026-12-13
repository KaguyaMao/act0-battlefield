package org.shee33.act0.battlefield.match;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Per-player round score, BF4 style: points for kills, assists, revives and captures, plus counts
 * of assists and revives for the scoreboard.
 *
 * <p>The point values are this mod's choice, in BF4's proportions (a kill and a revive are worth
 * the same, a capture more, an assist half a kill); they are not BF4's exact table. Pure data:
 * {@link KillTracker} decides when an award applies and tells the player.
 */
public final class MatchScore {
   public enum Award {
      KILL("击杀", 100),
      ASSIST("助攻", 50),
      REVIVE("救援", 100),
      CAPTURE("占领", 200);

      private final String label;
      private final int points;

      Award(String label, int points) {
         this.label = label;
         this.points = points;
      }

      public String label() {
         return this.label;
      }

      public int points() {
         return this.points;
      }
   }

   private final Map<UUID, Integer> score = new HashMap<>();
   private final Map<UUID, Integer> assists = new HashMap<>();
   private final Map<UUID, Integer> revives = new HashMap<>();

   /** Adds the award's points; returns the player's new total. */
   public int award(UUID id, Award award) {
      if (award == Award.ASSIST) {
         this.assists.merge(id, 1, Integer::sum);
      } else if (award == Award.REVIVE) {
         this.revives.merge(id, 1, Integer::sum);
      }

      return this.score.merge(id, award.points(), Integer::sum);
   }

   public int scoreOf(UUID id) {
      return this.score.getOrDefault(id, 0);
   }

   public int assistsOf(UUID id) {
      return this.assists.getOrDefault(id, 0);
   }

   public int revivesOf(UUID id) {
      return this.revives.getOrDefault(id, 0);
   }

   /** Forgets a player who left the match. */
   public void remove(UUID id) {
      this.score.remove(id);
      this.assists.remove(id);
      this.revives.remove(id);
   }
}

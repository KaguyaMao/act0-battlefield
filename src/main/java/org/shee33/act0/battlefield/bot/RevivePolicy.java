package org.shee33.act0.battlefield.bot;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class RevivePolicy {
   public static final double REVIVE_RANGE_BLOCKS = 4.0;
   public static final double REVIVE_SECONDS = 3.0;
   public static final double SYRINGE_REVIVE_SECONDS = 1.0;
   public static final double MIN_HEALTH_FRACTION = 0.35;
   public static final double TRAVEL_SAFETY_FACTOR = 1.25;

   private RevivePolicy() {
   }

   public static double estimatedSeconds(RevivePolicy.Candidate candidate, RevivePolicy.Situation situation) {
      double speed = Math.max(0.1, situation.speedBlocksPerSecond());
      double travel = Math.max(0.0, candidate.distance() - 4.0) / speed;
      return travel * 1.25 + candidate.reviveSeconds();
   }

   public static boolean worthGoing(RevivePolicy.Candidate candidate, RevivePolicy.Situation situation) {
      if (candidate.permitted() && !candidate.closerAllyGoing()) {
         if (situation.healthFraction() < 0.35) {
            return false;
         } else {
            return candidate.secondsLeft() <= 0 ? false : estimatedSeconds(candidate, situation) <= candidate.secondsLeft();
         }
      } else {
         return false;
      }
   }

   public static Optional<RevivePolicy.Candidate> pick(List<RevivePolicy.Candidate> candidates, RevivePolicy.Situation situation) {
      RevivePolicy.Candidate best = null;

      for (RevivePolicy.Candidate candidate : candidates) {
         if (worthGoing(candidate, situation) && (best == null || candidate.secondsLeft() < best.secondsLeft())) {
            best = candidate;
         }
      }

      return Optional.ofNullable(best);
   }

   public static boolean inRange(double distance) {
      return distance <= 4.0;
   }

   public record Candidate(UUID targetId, double distance, int secondsLeft, boolean permitted, boolean hasSyringe, boolean closerAllyGoing) {
      public double reviveSeconds() {
         return this.hasSyringe ? 1.0 : 3.0;
      }
   }

   public record Situation(double healthFraction, double speedBlocksPerSecond, boolean engagedWithEnemy) {
   }
}

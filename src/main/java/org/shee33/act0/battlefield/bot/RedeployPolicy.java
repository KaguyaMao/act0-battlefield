package org.shee33.act0.battlefield.bot;

import java.util.List;
import java.util.Optional;

public final class RedeployPolicy {
   public static final double SQUADMATE_PREFERENCE = 0.85;
   public static final double BASE_PENALTY = 1.15;

   private RedeployPolicy() {
   }

   public static Optional<RedeployPolicy.Option> best(List<RedeployPolicy.Option> options) {
      RedeployPolicy.Option best = null;

      for (RedeployPolicy.Option option : options) {
         if (option.safe() && (best == null || option.weightedDistance() < best.weightedDistance())) {
            best = option;
         }
      }

      return Optional.ofNullable(best);
   }

   public static boolean shouldGiveUp(int secondsLeft, double rescuerSecondsAway) {
      if (secondsLeft <= 0) {
         return true;
      } else {
         return rescuerSecondsAway == Double.MAX_VALUE ? true : rescuerSecondsAway > secondsLeft;
      }
   }

   public enum Kind {
      SQUADMATE,
      POINT,
      BASE;
   }

   public record Option(RedeployPolicy.Kind kind, String targetId, double distanceToObjective, boolean safe) {
      public double weightedDistance() {
         double d = Math.max(0.0, this.distanceToObjective);

         return switch (this.kind) {
            case SQUADMATE -> d * 0.85;
            case POINT -> d;
            case BASE -> d * 1.15;
         };
      }
   }
}

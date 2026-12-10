package org.shee33.act0.battlefield.bot;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class TargetScoring {
   public static final double DISTANCE_SCALE = 24.0;
   public static final float CENTRALITY_WEIGHT = 0.4F;
   public static final float DEFAULT_STICKINESS = 0.3F;

   private TargetScoring() {
   }

   public static boolean isEngageable(TargetScoring.Candidate candidate, AimModel model) {
      return candidate.hasLineOfSight() && model.withinFov(candidate.angleFromFacing());
   }

   public static float score(TargetScoring.Candidate candidate, AimModel model, float stickiness) {
      if (!isEngageable(candidate, model)) {
         return 0.0F;
      }

      double proximity = 1.0 / (1.0 + Math.max(0.0, candidate.distance()) / 24.0);
      float centrality = 1.0F - Math.min(1.0F, Math.abs(candidate.angleFromFacing()) / model.fovHalfAngleDegrees());
      float base = (float)proximity * (0.6F + 0.4F * centrality);
      float weight = candidate.extraBonus() + (candidate.isCurrentTarget() ? Math.max(0.0F, stickiness) : 0.0F);
      return base * (1.0F + weight);
   }

   public static Optional<TargetScoring.Candidate> select(List<TargetScoring.Candidate> candidates, AimModel model, float stickiness) {
      TargetScoring.Candidate best = null;
      float bestScore = 0.0F;

      for (TargetScoring.Candidate candidate : candidates) {
         float score = score(candidate, model, stickiness);
         if (score > bestScore) {
            bestScore = score;
            best = candidate;
         }
      }

      return Optional.ofNullable(best);
   }

   public static Optional<TargetScoring.Candidate> select(List<TargetScoring.Candidate> candidates, AimModel model) {
      return select(candidates, model, 0.3F);
   }

   public record Candidate(UUID id, double distance, float angleFromFacing, boolean hasLineOfSight, boolean isCurrentTarget, float extraBonus) {
      public Candidate {
         extraBonus = Math.max(0.0F, extraBonus);
      }

      public Candidate(UUID id, double distance, float angleFromFacing, boolean hasLineOfSight, boolean isCurrentTarget) {
         this(id, distance, angleFromFacing, hasLineOfSight, isCurrentTarget, 0.0F);
      }
   }
}

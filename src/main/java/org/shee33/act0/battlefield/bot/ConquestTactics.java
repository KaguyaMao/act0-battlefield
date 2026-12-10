package org.shee33.act0.battlefield.bot;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ConquestTactics {
   public static final double DISTANCE_SCALE = 48.0;
   public static final double CROWD_PENALTY_PER_ALLY = 0.18;
   public static final double THREATENED_OWN_POINT_MULTIPLIER = 1.6;
   public static final double SECURE_OWN_POINT_BASE = 0.25;
   public static final double CHASE_MARGIN_BLOCKS = 6.0;

   private ConquestTactics() {
   }

   public static double value(ConquestTactics.PointAssessment point, ConquestTactics.Situation situation) {
      double base = switch (point.stance()) {
         case NEUTRAL -> 1.0;
         case ENEMY -> 0.85;
         case MINE -> point.enemiesInZone() > 0 ? 1.0 : 0.25;
      };
      if (point.stance() == ConquestTactics.PointStance.MINE && point.enemiesInZone() > 0) {
         base *= 1.6;
      }

      if (situation.bleeding() && point.stance() != ConquestTactics.PointStance.MINE) {
         base *= 1.0 + (1.0 - clamp01(situation.ticketRatio())) * 0.5;
      }

      double proximity = 1.0 / (1.0 + Math.max(0.0, point.distance()) / 48.0);
      double crowding = Math.max(0.0, 1.0 - 0.18 * Math.max(0, point.alliesInZone()));
      return base * proximity * crowding;
   }

   public static boolean worthChasingOffPoint(double enemyDistanceFromCenter, double pointHalfWidth) {
      return enemyDistanceFromCenter <= pointHalfWidth + 6.0;
   }

   public static boolean orderFulfilled(ConquestTactics.PointAssessment point) {
      return point.stance() == ConquestTactics.PointStance.MINE && point.enemiesInZone() == 0;
   }

   public static Optional<ConquestTactics.PointAssessment> pick(List<ConquestTactics.PointAssessment> points, ConquestTactics.Situation situation) {
      List<ConquestTactics.PointAssessment> ordered = new ArrayList<>();

      for (ConquestTactics.PointAssessment point : points) {
         if (point.squadOrdered() && !orderFulfilled(point)) {
            ordered.add(point);
         }
      }

      return bestByValue(ordered.isEmpty() ? points : ordered, situation);
   }

   private static Optional<ConquestTactics.PointAssessment> bestByValue(List<ConquestTactics.PointAssessment> points, ConquestTactics.Situation situation) {
      ConquestTactics.PointAssessment best = null;
      double bestValue = 0.0;

      for (ConquestTactics.PointAssessment point : points) {
         double v = value(point, situation);
         if (v > bestValue) {
            bestValue = v;
            best = point;
         }
      }

      return Optional.ofNullable(best);
   }

   public static boolean saturated(ConquestTactics.PointAssessment point, int squadSize) {
      return point.stance() == ConquestTactics.PointStance.MINE && point.enemiesInZone() == 0 && point.alliesInZone() >= Math.max(1, squadSize);
   }

   private static double clamp01(double v) {
      return Math.max(0.0, Math.min(1.0, v));
   }

   public record PointAssessment(
      int pointId, ConquestTactics.PointStance stance, double captureLevelForMe, double distance, int alliesInZone, int enemiesInZone, boolean squadOrdered
   ) {
      public boolean contested() {
         return this.alliesInZone > 0 && this.enemiesInZone > 0;
      }
   }

   public enum PointStance {
      MINE,
      ENEMY,
      NEUTRAL;
   }

   public record Situation(int myPoints, int enemyPoints, double ticketRatio) {
      public boolean bleeding() {
         return this.myPoints < this.enemyPoints;
      }
   }
}

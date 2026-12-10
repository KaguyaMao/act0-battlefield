package org.shee33.act0.battlefield.bot;

public final class SquadTactics {
   public static final float FOCUS_FIRE_BONUS = 0.25F;
   public static final double SPACING_MIN_BLOCKS = 4.0;
   public static final float FLANK_ROLE_MIN_BIAS = 0.3F;
   public static final float FLANK_OFFSET_DEGREES = 60.0F;

   private SquadTactics() {
   }

   public static float focusFireBonus(boolean teammateEngagingTarget) {
      return teammateEngagingTarget ? 0.25F : 0.0F;
   }

   public static double separationStrength(double distanceToNearestTeammate) {
      if (distanceToNearestTeammate >= 4.0) {
         return 0.0;
      } else {
         return distanceToNearestTeammate <= 0.0 ? 1.0 : 1.0 - distanceToNearestTeammate / 4.0;
      }
   }

   public static SquadTactics.Role roleFor(int rank, float flankBias) {
      if (flankBias < 0.3F) {
         return SquadTactics.Role.SUPPRESS;
      } else {
         return rank > 0 && rank % 2 == 1 ? SquadTactics.Role.FLANK : SquadTactics.Role.SUPPRESS;
      }
   }

   public static float flankOffsetDegrees(int rank, float flankBias) {
      if (roleFor(rank, flankBias) != SquadTactics.Role.FLANK) {
         return 0.0F;
      }

      boolean mirrored = rank / 2 % 2 == 1;
      return mirrored ? -60.0F : 60.0F;
   }

   public static double[] rotateApproach(double dirX, double dirZ, float offsetDegrees) {
      double rad = Math.toRadians(offsetDegrees);
      double cos = Math.cos(rad);
      double sin = Math.sin(rad);
      return new double[]{dirX * cos - dirZ * sin, dirX * sin + dirZ * cos};
   }

   public enum Role {
      SUPPRESS,
      FLANK;
   }
}

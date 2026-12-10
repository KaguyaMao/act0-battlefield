package org.shee33.act0.battlefield.bot;

public final class MarchTactics {
   public static final double SPRINT_MIN_DISTANCE = 24.0;
   public static final float SCAN_AMPLITUDE_DEGREES = 30.0F;
   public static final int SCAN_PERIOD_TICKS = 80;

   private MarchTactics() {
   }

   public static boolean shouldSprint(boolean engaged, double distanceToGoal) {
      return !engaged && distanceToGoal >= 24.0;
   }

   public static float scanOffsetDegrees(long tick, int phaseOffset) {
      double phase = (Math.PI * 2) * ((tick + phaseOffset) % 80L) / 80.0;
      return (float)(Math.sin(phase) * 30.0);
   }
}

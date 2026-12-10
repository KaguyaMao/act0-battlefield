package org.shee33.act0.battlefield.bot;

public record AimModel(
   int reactionTicks,
   float fovHalfAngleDegrees,
   float turnRateDegPerTick,
   float errorInitialDegrees,
   float errorSettledDegrees,
   int errorConvergeTicks,
   float errorPerShotDegrees,
   float errorRecoveryPerTick,
   int burstMinShots,
   int burstMaxShots,
   int burstPauseTicks,
   int reacquireTicks
) {
   public static final float MAX_ERROR_DEGREES = 20.0F;

   public AimModel(
      int reactionTicks,
      float fovHalfAngleDegrees,
      float turnRateDegPerTick,
      float errorInitialDegrees,
      float errorSettledDegrees,
      int errorConvergeTicks,
      float errorPerShotDegrees,
      float errorRecoveryPerTick,
      int burstMinShots,
      int burstMaxShots,
      int burstPauseTicks,
      int reacquireTicks
   ) {
      if (reactionTicks < 0) {
         throw new IllegalArgumentException("reactionTicks must be >= 0, got " + reactionTicks);
      }

      if (fovHalfAngleDegrees <= 0.0F || fovHalfAngleDegrees > 180.0F) {
         throw new IllegalArgumentException("fovHalfAngleDegrees must be in (0,180], got " + fovHalfAngleDegrees);
      }

      if (turnRateDegPerTick <= 0.0F) {
         throw new IllegalArgumentException("turnRateDegPerTick must be > 0, got " + turnRateDegPerTick);
      }

      if (errorInitialDegrees < errorSettledDegrees) {
         throw new IllegalArgumentException("误差必须随跟踪时间收敛，要求 initial >= settled");
      }

      if (errorSettledDegrees < 0.0F) {
         throw new IllegalArgumentException("errorSettledDegrees must be >= 0");
      }

      if (errorConvergeTicks <= 0) {
         throw new IllegalArgumentException("errorConvergeTicks must be > 0, got " + errorConvergeTicks);
      }

      if (burstMinShots < 1 || burstMaxShots < burstMinShots) {
         throw new IllegalArgumentException("要求 1 <= burstMinShots <= burstMaxShots");
      }

      if (burstPauseTicks >= 0 && reacquireTicks >= 0) {
         this.reactionTicks = reactionTicks;
         this.fovHalfAngleDegrees = fovHalfAngleDegrees;
         this.turnRateDegPerTick = turnRateDegPerTick;
         this.errorInitialDegrees = errorInitialDegrees;
         this.errorSettledDegrees = errorSettledDegrees;
         this.errorConvergeTicks = errorConvergeTicks;
         this.errorPerShotDegrees = errorPerShotDegrees;
         this.errorRecoveryPerTick = errorRecoveryPerTick;
         this.burstMinShots = burstMinShots;
         this.burstMaxShots = burstMaxShots;
         this.burstPauseTicks = burstPauseTicks;
         this.reacquireTicks = reacquireTicks;
      } else {
         throw new IllegalArgumentException("burstPauseTicks / reacquireTicks must be >= 0");
      }
   }

   public float baseErrorDegrees(int ticksOnTarget) {
      if (ticksOnTarget <= 0) {
         return this.errorInitialDegrees;
      }

      if (ticksOnTarget >= this.errorConvergeTicks) {
         return this.errorSettledDegrees;
      }

      float t = (float)ticksOnTarget / this.errorConvergeTicks;
      return this.errorInitialDegrees + (this.errorSettledDegrees - this.errorInitialDegrees) * t;
   }

   public float totalErrorDegrees(int ticksOnTarget, float recoilDegrees) {
      float total = this.baseErrorDegrees(ticksOnTarget) + Math.max(0.0F, recoilDegrees);
      return Math.min(20.0F, total);
   }

   public boolean withinFov(float angleToTargetDegrees) {
      return Math.abs(angleToTargetDegrees) <= this.fovHalfAngleDegrees;
   }

   public static double lateralOffsetBlocks(float errorDegrees, double distanceBlocks) {
      return distanceBlocks * Math.tan(Math.toRadians(errorDegrees));
   }

   public enum Difficulty {
      ROOKIE(12, 50.0F, 6.0F, 6.0F, 3.0F, 30, 1.2F, 0.15F, 2, 4, 18, 10),
      NORMAL(8, 60.0F, 10.0F, 4.0F, 1.5F, 24, 0.9F, 0.25F, 3, 5, 14, 20),
      ADVANCED(5, 70.0F, 16.0F, 3.0F, 0.7F, 16, 0.6F, 0.4F, 4, 7, 10, 40),
      REALISTIC(4, 60.0F, 20.0F, 2.5F, 0.4F, 14, 0.5F, 0.5F, 4, 6, 9, 24),
      ULTIMATE(3, 80.0F, 24.0F, 2.0F, 0.25F, 10, 0.35F, 0.6F, 5, 9, 7, 60);

      private final AimModel model;

      Difficulty(
         int reactionTicks,
         float fov,
         float turnRate,
         float errInit,
         float errSettled,
         int convergeTicks,
         float errPerShot,
         float errRecovery,
         int burstMin,
         int burstMax,
         int burstPause,
         int reacquire
      ) {
         this.model = new AimModel(
            reactionTicks, fov, turnRate, errInit, errSettled, convergeTicks, errPerShot, errRecovery, burstMin, burstMax, burstPause, reacquire
         );
      }

      public AimModel defaults() {
         return this.model;
      }

      public String displayName() {
         return switch (this) {
            case ROOKIE -> "新手";
            case NORMAL -> "普通";
            case ADVANCED -> "高级";
            case REALISTIC -> "写实";
            case ULTIMATE -> "终极";
         };
      }

      public boolean onEscalationLadder() {
         return this != REALISTIC;
      }
   }
}

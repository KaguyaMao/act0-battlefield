package org.shee33.act0.battlefield.bot;

import java.util.Objects;
import java.util.Random;

public final class AimTracker {
   private final AimModel model;
   private final Random random;
   private int ticksOnTarget;
   private int ticksSinceSeen;
   private float recoilDegrees;
   private int shotsInBurst;
   private int burstLength;
   private int burstPauseRemaining;

   public AimTracker(AimModel model, long seed) {
      this.model = Objects.requireNonNull(model, "model");
      this.random = new Random(seed);
      this.burstLength = this.rollBurstLength();
   }

   public void tick(boolean targetVisible) {
      if (targetVisible) {
         this.ticksSinceSeen = 0;
         this.ticksOnTarget++;
      } else {
         this.ticksSinceSeen++;
         if (this.ticksSinceSeen > this.model.reacquireTicks()) {
            this.ticksOnTarget = 0;
         }
      }

      this.recoilDegrees = Math.max(0.0F, this.recoilDegrees - this.model.errorRecoveryPerTick());
      if (this.burstPauseRemaining > 0) {
         this.burstPauseRemaining--;
      }
   }

   public boolean canFire() {
      return this.burstPauseRemaining <= 0 && this.ticksOnTarget >= this.model.reactionTicks();
   }

   public float errorDegrees() {
      return this.model.totalErrorDegrees(this.ticksOnTarget, this.recoilDegrees);
   }

   public void onShotFired() {
      this.shotsInBurst++;
      this.recoilDegrees = this.recoilDegrees + this.model.errorPerShotDegrees();
      if (this.shotsInBurst >= this.burstLength) {
         this.shotsInBurst = 0;
         this.burstLength = this.rollBurstLength();
         this.burstPauseRemaining = this.model.burstPauseTicks();
      }
   }

   public AimTracker.AimOffset rollAimOffset() {
      float radius = this.errorDegrees();
      double angle = this.random.nextDouble() * 2.0 * Math.PI;
      double r = radius * Math.sqrt(this.random.nextDouble());
      return new AimTracker.AimOffset((float)(Math.cos(angle) * r), (float)(Math.sin(angle) * r));
   }

   public boolean hasTargetMemory() {
      return this.ticksOnTarget > 0 && this.ticksSinceSeen <= this.model.reacquireTicks();
   }

   public void forgetTarget() {
      this.ticksOnTarget = 0;
      this.ticksSinceSeen = this.model.reacquireTicks() + 1;
      this.shotsInBurst = 0;
      this.burstPauseRemaining = 0;
   }

   public int ticksOnTarget() {
      return this.ticksOnTarget;
   }

   public float recoilDegrees() {
      return this.recoilDegrees;
   }

   public int burstPauseRemaining() {
      return this.burstPauseRemaining;
   }

   public AimModel model() {
      return this.model;
   }

   private int rollBurstLength() {
      int span = this.model.burstMaxShots() - this.model.burstMinShots() + 1;
      return this.model.burstMinShots() + this.random.nextInt(span);
   }

   public record AimOffset(float yawDegrees, float pitchDegrees) {
      public float magnitudeDegrees() {
         return (float)Math.hypot(this.yawDegrees, this.pitchDegrees);
      }
   }
}

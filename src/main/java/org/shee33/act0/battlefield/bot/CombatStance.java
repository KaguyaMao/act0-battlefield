package org.shee33.act0.battlefield.bot;

public final class CombatStance {
   public static final double DEFAULT_ENGAGE_RANGE = 16.0;
   public static final double DEFAULT_TOO_CLOSE_RANGE = 5.0;
   public static final int DEFAULT_STRAFE_FLIP_TICKS = 30;
   private final double engageRange;
   private final double tooCloseRange;
   private final int strafeFlipTicks;
   private int strafeSign = 1;
   private int ticksSinceFlip;

   public CombatStance() {
      this(16.0, 5.0, 30);
   }

   public CombatStance(double engageRange, double tooCloseRange, int strafeFlipTicks) {
      this.engageRange = engageRange;
      this.tooCloseRange = tooCloseRange;
      this.strafeFlipTicks = Math.max(1, strafeFlipTicks);
   }

   public CombatStance.Mode modeFor(double distance) {
      if (distance > this.engageRange) {
         return CombatStance.Mode.ADVANCE;
      } else {
         return distance < this.tooCloseRange ? CombatStance.Mode.RETREAT : CombatStance.Mode.HOLD;
      }
   }

   public void tick(boolean blocked) {
      this.ticksSinceFlip++;
      if (blocked || this.ticksSinceFlip >= this.strafeFlipTicks) {
         this.flip();
      }
   }

   public int strafeSign() {
      return this.strafeSign;
   }

   public void flip() {
      this.strafeSign = -this.strafeSign;
      this.ticksSinceFlip = 0;
   }

   public int ticksSinceFlip() {
      return this.ticksSinceFlip;
   }

   public enum Mode {
      ADVANCE,
      HOLD,
      RETREAT;
   }
}

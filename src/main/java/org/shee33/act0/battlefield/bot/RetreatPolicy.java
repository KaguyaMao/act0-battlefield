package org.shee33.act0.battlefield.bot;

public final class RetreatPolicy {
   public static final float DEFAULT_BREAK_OFF_HEALTH = 0.3F;
   public static final float DEFAULT_REENGAGE_HEALTH = 0.7F;
   public static final int DEFAULT_MIN_BREAK_OFF_TICKS = 60;
   private final float breakOffHealth;
   private final float reengageHealth;
   private final int minBreakOffTicks;
   private RetreatPolicy.State state = RetreatPolicy.State.FIGHT;
   private int ticksInState;

   public RetreatPolicy() {
      this(0.3F, 0.7F, 60);
   }

   public RetreatPolicy(float breakOffHealth, float reengageHealth, int minBreakOffTicks) {
      if (reengageHealth <= breakOffHealth) {
         throw new IllegalArgumentException("再交火血线必须高于脱离血线，否则没有迟滞：breakOff=" + breakOffHealth + " reengage=" + reengageHealth);
      }

      this.breakOffHealth = clamp01(breakOffHealth);
      this.reengageHealth = clamp01(reengageHealth);
      this.minBreakOffTicks = Math.max(0, minBreakOffTicks);
   }

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   public RetreatPolicy.State tick(float healthFraction) {
      this.ticksInState++;

      RetreatPolicy.State next = switch (this.state) {
         case FIGHT -> healthFraction <= this.breakOffHealth ? RetreatPolicy.State.BREAK_OFF : RetreatPolicy.State.FIGHT;
         case BREAK_OFF -> this.ticksInState >= this.minBreakOffTicks && healthFraction >= this.reengageHealth
            ? RetreatPolicy.State.FIGHT
            : RetreatPolicy.State.BREAK_OFF;
      };
      if (next != this.state) {
         this.state = next;
         this.ticksInState = 0;
      }

      return this.state;
   }

   public RetreatPolicy.State state() {
      return this.state;
   }

   public boolean shouldBreakOff() {
      return this.state == RetreatPolicy.State.BREAK_OFF;
   }

   public int ticksInState() {
      return this.ticksInState;
   }

   public void reset() {
      this.state = RetreatPolicy.State.FIGHT;
      this.ticksInState = 0;
   }

   public float breakOffHealth() {
      return this.breakOffHealth;
   }

   public float reengageHealth() {
      return this.reengageHealth;
   }

   public enum State {
      FIGHT,
      BREAK_OFF;
   }
}

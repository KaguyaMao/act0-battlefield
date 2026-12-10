package org.shee33.act0.battlefield.core;

public final class SupplyRules {
   public static final double RADIUS = 3.0;
   public static final int LIFETIME_TICKS = 600;
   public static final int AMMO_GRANT = 60;
   public static final int MEDIC_DELAY_TICKS = 30;
   public static final int MEDIC_HEAL_TICKS = 60;
   public static final int MEDIC_RETRIGGER_TICKS = 200;
   public static final int SYRINGE_SPEED_MULTIPLIER = 3;
   public static final int SYRINGE_COOLDOWN_TICKS = 40;

   private SupplyRules() {
   }

   public static boolean inRange(double dx, double dy, double dz, double radius) {
      return dx * dx + dz * dz <= radius * radius && Math.abs(dy) <= radius;
   }

   public static boolean expired(long now, long deployTick, int lifetimeTicks) {
      return now - deployTick >= lifetimeTicks;
   }

   public static int remainingTicks(long now, long deployTick, int lifetimeTicks) {
      long left = deployTick + lifetimeTicks - now;
      if (left < 0L) {
         return 0;
      } else {
         return left > 2147483647L ? Integer.MAX_VALUE : (int)left;
      }
   }

   public static int refilledAmmo(int current, int cap, int grant) {
      int base = Math.max(0, current);
      int granted = base + Math.max(0, grant);
      return cap > 0 ? Math.min(granted, Math.max(cap, base)) : granted;
   }

   public static SupplyRules.HealPhase healPhase(long elapsedTicks, int delayTicks, int healTicks) {
      if (elapsedTicks < delayTicks) {
         return SupplyRules.HealPhase.DELAY;
      } else {
         return elapsedTicks < (long)delayTicks + healTicks ? SupplyRules.HealPhase.HEALING : SupplyRules.HealPhase.DONE;
      }
   }

   public static double healProgress(long elapsedTicks, int delayTicks, int healTicks) {
      if (elapsedTicks < delayTicks) {
         return 0.0;
      }

      if (healTicks <= 0) {
         return 1.0;
      }

      double p = (double)(elapsedTicks - delayTicks) / healTicks;
      return p < 0.0 ? 0.0 : Math.min(1.0, p);
   }

   public static float healthAt(float healFrom, float maxHealth, double progress) {
      if (progress <= 0.0) {
         return healFrom;
      } else {
         return progress >= 1.0 ? maxHealth : (float)(healFrom + (maxHealth - healFrom) * progress);
      }
   }

   public static boolean damagedDuringHeal(float actualHealth, float expectedHealth, float epsilon) {
      return actualHealth < expectedHealth - epsilon;
   }

   public static boolean onRetriggerCooldown(long now, long lastTriggerTick, int retriggerTicks) {
      return now - lastTriggerTick < retriggerTicks;
   }

   public static int reviveDuration(int baseDurationTicks, boolean withSyringe) {
      return !withSyringe ? Math.max(1, baseDurationTicks) : Math.max(1, baseDurationTicks / 3);
   }

   public enum HealPhase {
      DELAY,
      HEALING,
      DONE;
   }
}

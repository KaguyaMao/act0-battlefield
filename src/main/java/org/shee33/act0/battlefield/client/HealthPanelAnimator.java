package org.shee33.act0.battlefield.client;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

final class HealthPanelAnimator {
   private static final long FILL_MS = 150L;
   private static final long GHOST_HOLD_MS = 280L;
   private static final long GHOST_SHRINK_MS = 240L;
   private static final long ROW_FLASH_MS = 380L;
   private static final long REVIVE_FLASH_MS = 500L;
   private static final long THRESHOLD_PULSE_MS = 300L;
   private static final long HEAL_MS = 350L;
   private static final long ROW_INTRO_MS = 280L;
   private static final long ROW_INTRO_STAGGER_MS = 90L;
   private static final long DOWN_ICON_MS = 340L;
   private static final Map<String, HealthPanelAnimator.MemberState> STATES = new LinkedHashMap<>();
   private static long introStartMs;

   private HealthPanelAnimator() {
   }

   static void playIntro(long now) {
      introStartMs = now;
   }

   static void clear() {
      STATES.clear();
      introStartMs = 0L;
   }

   static float rowIntroProgress(int rowIndex, long now) {
      if (introStartMs <= 0L) {
         return 1.0F;
      }

      long delay = 150L + rowIndex * 90L;
      return Tween.Ease.OUT_CUBIC.apply(clamp01((float)(now - introStartMs - delay) / 280.0F));
   }

   static HealthPanelAnimator.MemberState feed(String name, int hpPct, boolean downed, long now) {
      HealthPanelAnimator.MemberState s = STATES.computeIfAbsent(name, k -> {
         HealthPanelAnimator.MemberState fresh = new HealthPanelAnimator.MemberState();
         fresh.shownPct = hpPct;
         fresh.fromPct = hpPct;
         return fresh;
      });
      if (downed && s.downedStartMs < 0L) {
         s.downedStartMs = now;
      } else if (!downed && s.downedStartMs >= 0L) {
         s.downedStartMs = -1L;
         s.reviveFlashStartMs = now;
         s.shownPct = hpPct;
         s.fromPct = hpPct;
         s.lossPct = 0;
      }

      if (hpPct != s.shownPct && !downed) {
         boolean isDamage = hpPct < s.shownPct;
         s.fromPct = s.shownPct;
         s.lossPct = isDamage ? s.shownPct - hpPct : 0;
         s.healing = !isDamage;
         s.changeStartMs = now;
         if (isDamage) {
            s.hurtFlashStartMs = now;
         }

         if (CombatHudMath.crossedThreshold(s.shownPct, hpPct)) {
            s.thresholdStartMs = now;
         }

         s.shownPct = hpPct;
      }

      return s;
   }

   static void retainOnly(Set<String> presentNames) {
      STATES.keySet().removeIf(k -> !presentNames.contains(k));
   }

   static float fillPct(HealthPanelAnimator.MemberState s, long now) {
      long dur = s.healing ? 350L : 150L;
      float t = Tween.Ease.OUT_CUBIC.apply(clamp01((float)(now - s.changeStartMs) / (float)dur));
      return s.fromPct + (s.shownPct - s.fromPct) * t;
   }

   static float ghostPct(HealthPanelAnimator.MemberState s, long now) {
      if (!s.healing && s.lossPct > 0) {
         long age = now - s.changeStartMs;
         if (age < 280L) {
            return s.lossPct;
         }

         float t = clamp01((float)(age - 280L) / 240.0F);
         return s.lossPct * (1.0F - Tween.Ease.IN_CUBIC.apply(t));
      } else {
         return 0.0F;
      }
   }

   static float hurtFlashAlpha(HealthPanelAnimator.MemberState s, long now) {
      if (s.hurtFlashStartMs < 0L) {
         return 0.0F;
      }

      float t = clamp01((float)(now - s.hurtFlashStartMs) / 380.0F);
      return 0.16F * (1.0F - Tween.Ease.OUT_CUBIC.apply(t));
   }

   static float reviveFlashAlpha(HealthPanelAnimator.MemberState s, long now) {
      if (s.reviveFlashStartMs < 0L) {
         return 0.0F;
      }

      float t = clamp01((float)(now - s.reviveFlashStartMs) / 500.0F);
      return 0.14F * (1.0F - Tween.Ease.OUT_CUBIC.apply(t));
   }

   static float thresholdPulse(HealthPanelAnimator.MemberState s, long now) {
      if (s.thresholdStartMs < 0L) {
         return 1.0F;
      } else {
         float raw = clamp01((float)(now - s.thresholdStartMs) / 300.0F);
         if (raw >= 1.0F) {
            s.thresholdStartMs = -1L;
            return 1.0F;
         } else {
            return CombatHudMath.thresholdPulseScale(Tween.Ease.OUT_BACK.apply(raw));
         }
      }
   }

   static float downedIconProgress(HealthPanelAnimator.MemberState s, long now) {
      return s.downedStartMs < 0L ? 0.0F : Tween.Ease.OUT_BACK.apply(clamp01((float)(now - s.downedStartMs) / 340.0F));
   }

   static float bleedRemaining(HealthPanelAnimator.MemberState s, long now) {
      return s.downedStartMs < 0L ? 0.0F : clamp01(1.0F - (float)(now - s.downedStartMs) / 15000.0F);
   }

   private static float clamp01(float v) {
      return v < 0.0F ? 0.0F : Math.min(v, 1.0F);
   }

   static final class MemberState {
      int shownPct = 100;
      int fromPct = 100;
      int lossPct;
      long changeStartMs;
      long thresholdStartMs = -1L;
      long hurtFlashStartMs = -1L;
      long reviveFlashStartMs = -1L;
      long downedStartMs = -1L;
      boolean healing;
   }
}

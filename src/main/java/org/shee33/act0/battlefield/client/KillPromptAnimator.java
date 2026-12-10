package org.shee33.act0.battlefield.client;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

final class KillPromptAnimator {
   private static final long POP_MS = 170L;
   private static final long REFRESH_MS = 120L;
   private static final long EXIT_MS = 280L;
   private static final long SCRAMBLE_MS = 220L;
   private static final long SCORE_MS = 360L;
   private static final long STREAK_TAG_MS = 300L;
   private static int streak;
   private static int total;
   private static int shownScoreFrom;
   private static int shownScore;
   private static long lastKillMs;
   private static long popStartMs;
   private static long scoreStartMs;
   private static long streakTagStartMs;
   private static long exitStartMs = -1L;
   private static boolean firstPop;
   private static String victim = "";
   private static long lastConsumedKillMs;

   private KillPromptAnimator() {
   }

   static void clear() {
      streak = 0;
      total = 0;
      shownScore = 0;
      shownScoreFrom = 0;
      lastKillMs = 0L;
      popStartMs = 0L;
      exitStartMs = -1L;
      victim = "";
   }

   static void poll(@Nullable String localName, long now) {
      if (localName != null && !localName.isBlank()) {
         List<ClientKillFeed.Entry> fresh = new ArrayList<>();

         for (ClientKillFeed.Entry e : ClientKillFeed.entries()) {
            if (localName.equals(e.killer()) && e.expiresAt() > lastConsumedKillMs) {
               fresh.add(e);
            }
         }

         for (int i = fresh.size() - 1; i >= 0; i--) {
            ClientKillFeed.Entry e = fresh.get(i);
            lastConsumedKillMs = Math.max(lastConsumedKillMs, e.expiresAt());
            onKill(e.victim(), now);
         }

         if (exitStartMs < 0L && lastKillMs > 0L && now - lastKillMs >= 2000L) {
            exitStartMs = now;
         }

         if (exitStartMs >= 0L && now - exitStartMs >= 280L) {
            streak = 0;
            total = 0;
            shownScore = 0;
            shownScoreFrom = 0;
            lastKillMs = 0L;
            exitStartMs = -1L;
         }
      }
   }

   private static void onKill(String victimName, long now) {
      boolean withinWindow = lastKillMs > 0L && now - lastKillMs < 4000L;
      if (withinWindow) {
         streak++;
      } else {
         streak = 1;
         total = 0;
         shownScore = 0;
      }

      firstPop = exitStartMs >= 0L || lastKillMs == 0L;
      lastKillMs = now;
      exitStartMs = -1L;
      total = total + CombatHudMath.killScore(streak);
      victim = victimName == null ? "" : victimName;
      popStartMs = now;
      shownScoreFrom = shownScore;
      scoreStartMs = now;
      if (streak >= 2) {
         streakTagStartMs = now;
      }
   }

   static boolean visible() {
      return lastKillMs > 0L || exitStartMs >= 0L;
   }

   static int streak() {
      return streak;
   }

   static int tier() {
      return CombatHudMath.streakTier(streak);
   }

   static String victim() {
      return victim;
   }

   static float alpha(long now) {
      if (exitStartMs >= 0L) {
         float t = clamp01((float)(now - exitStartMs) / 280.0F);
         return 0.88F * (1.0F - Tween.Ease.IN_CUBIC.apply(t));
      } else {
         float t = clamp01((float)(now - popStartMs) / (float)(firstPop ? 170L : 120L));
         float eased = Tween.Ease.OUT_CUBIC.apply(t);
         return firstPop ? 0.88F * eased : 0.7F + 0.18F * eased;
      }
   }

   static float scale(long now) {
      if (firstPop && exitStartMs < 0L) {
         float t = clamp01((float)(now - popStartMs) / 170.0F);
         return 1.25F - 0.25F * Tween.Ease.OUT_CUBIC.apply(t);
      } else {
         return 1.0F;
      }
   }

   static float exitLiftPx(long now) {
      return exitStartMs < 0L ? 0.0F : 8.0F * Tween.Ease.IN_CUBIC.apply(clamp01((float)(now - exitStartMs) / 280.0F));
   }

   static boolean glitchActive(long now) {
      return now - popStartMs < CombatHudMath.glitchDurationMs(tier());
   }

   static String displayName(long now, long frameSeed) {
      float t = clamp01((float)(now - popStartMs) / 220.0F);
      return CombatHudMath.scramble(victim, t, frameSeed);
   }

   static int displayScore(long now) {
      float t = Tween.Ease.OUT_CUBIC.apply(clamp01((float)(now - scoreStartMs) / 360.0F));
      shownScore = Math.round(shownScoreFrom + (total - shownScoreFrom) * t);
      return shownScore;
   }

   static float streakTagScale(long now) {
      if (streak < 2) {
         return 0.0F;
      }

      float t = clamp01((float)(now - streakTagStartMs) / 300.0F);
      return 0.5F + 0.5F * Tween.Ease.OUT_BACK.apply(t);
   }

   private static float clamp01(float v) {
      return v < 0.0F ? 0.0F : Math.min(v, 1.0F);
   }
}

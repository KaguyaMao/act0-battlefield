package org.shee33.act0.battlefield.client;

final class CombatHudMath {
   static final int GREEN = -9510274;
   static final int GOLD = -10390;
   static final int RED = -38306;
   static final int TEAM_BLUE = -11556609;
   static final int TEXT = -1511950;
   static final int PANEL_BG = -2146429671;
   static final int BAR_TRACK = 654311423;
   static final int GHOST = -637534209;
   static final float KILL_PROMPT_MAX_ALPHA = 0.88F;
   static final long STREAK_WINDOW_MS = 4000L;
   static final long KILL_PROMPT_HOLD_MS = 2000L;
   static final long BLEED_MS = 15000L;
   private static final String GLYPHS = "ABCDEFGHJKLMNPQRSTUVWXYZ0123456789#$%";
   static final int SLOT_H = 17;
   static final int SLOT_H_ACTIVE = 25;
   static final float SLOT_ACTIVE_W_MUL = 1.12F;
   static final float SKEW_DEG = -8.0F;
   static final int SLOT_GAP = 4;
   static final int SLOT_COUNT = 6;
   static final int INFO_GAP = 10;
   static final int INFO_W = 68;
   static final int COLLISION_PAD = 6;
   static final int SQUAD_BAR_MIN_W = 24;

   private CombatHudMath() {
   }

   static int healthColor(int hpPct) {
      if (hpPct > 60) {
         return -9510274;
      } else {
         return hpPct > 25 ? -10390 : -38306;
      }
   }

   static boolean crossedThreshold(int oldPct, int newPct) {
      return healthColor(oldPct) != healthColor(newPct);
   }

   static boolean isCritical(int hpPct) {
      return hpPct <= 25;
   }

   static int streakTier(int streak) {
      if (streak >= 4) {
         return 2;
      } else {
         return streak >= 2 ? 1 : 0;
      }
   }

   static int tierColor(int tier) {
      return switch (tier) {
         case 1 -> -10390;
         case 2 -> -38306;
         default -> -1;
      };
   }

   static long glitchDurationMs(int tier) {
      return 220L + tier * 120L;
   }

   static float glitchAmplitude(int tier) {
      return 2.0F + tier * 1.5F;
   }

   static int killScore(int streak) {
      return 100 + Math.max(0, streak - 1) * 25;
   }

   static float criticalPulseAlpha(long nowMs) {
      return 0.65F + 0.35F * (float)Math.sin(nowMs / 180.0);
   }

   static float downedIconPulse(long nowMs) {
      return 0.6F + 0.4F * (float)Math.sin(nowMs / 250.0);
   }

   static float downedTagPulse(long nowMs) {
      return 0.55F + 0.45F * (float)Math.sin(nowMs / 300.0);
   }

   static float vignetteBase(int selfHpPct, boolean downed) {
      return !downed && isCritical(selfHpPct) ? 0.12F + 0.06F * (float)Math.sin(System.currentTimeMillis() / 300.0) : 0.0F;
   }

   static float thresholdPulseScale(float easedV) {
      return 1.0F + 0.9F * (float)Math.sin(Math.min(1.0F, Math.max(0.0F, easedV)) * Math.PI);
   }

   static String scramble(String finalText, float progress, long seed) {
      if (finalText != null && !finalText.isEmpty()) {
         int locked = (int)Math.floor(Math.min(1.0F, Math.max(0.0F, progress)) * finalText.length());
         if (locked >= finalText.length()) {
            return finalText;
         }

         StringBuilder sb = new StringBuilder(finalText.length());

         for (int i = 0; i < finalText.length(); i++) {
            if (i < locked) {
               sb.append(finalText.charAt(i));
            } else {
               sb.append("ABCDEFGHJKLMNPQRSTUVWXYZ0123456789#$%".charAt(Math.floorMod(seed * 31L + i * 17L, "ABCDEFGHJKLMNPQRSTUVWXYZ0123456789#$%".length())));
            }
         }

         return sb.toString();
      } else {
         return "";
      }
   }

   static int slotWidth(int hotbarIndex) {
      return switch (hotbarIndex) {
         case 0 -> 40;
         case 1 -> 32;
         default -> 24;
      };
   }

   static int slotRowWidth() {
      int total = 0;

      for (int i = 0; i < 6; i++) {
         total += slotWidth(i);
      }

      return total + 20;
   }

   static int weaponBarLeft(int guiWidth, int margin) {
      return guiWidth - margin - (slotRowWidth() + 10 + 68);
   }

   static int squadPanelMaxRight(int guiWidth, int margin, int panelLeft) {
      return Math.max(panelLeft + 24, weaponBarLeft(guiWidth, margin) - 6);
   }

   static int squadBarWidth(int panelLeft, int panelMaxRight, int barIndent, int preferredW) {
      int room = panelMaxRight - panelLeft - barIndent;
      return Math.max(24, Math.min(preferredW, room));
   }

   static int maxMateRows(int availableHeight, int mateRowH, int selfRowH) {
      return Math.max(1, (availableHeight - selfRowH) / Math.max(1, mateRowH));
   }
}

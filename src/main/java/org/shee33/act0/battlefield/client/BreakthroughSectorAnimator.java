package org.shee33.act0.battlefield.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import org.shee33.act0.battlefield.network.BreakthroughHudDto;
import org.shee33.act0.battlefield.network.BreakthroughPointDto;

final class BreakthroughSectorAnimator {
   private static final float ENTRANCE_OFFSET_PX = 34.0F;
   private static final long ENTRANCE_DUR_MS = 420L;
   private static final long ENTRANCE_STAGGER_MS = 120L;
   private static final long BAR_START = 350L;
   private static final long BAR_GROW_DUR = 400L;
   private static final long TITLE_START = 500L;
   private static final long TITLE_DUR = 500L;
   private static final long SUBTITLE_START = 650L;
   private static final long SUBTITLE_DUR = 500L;
   private static final long SWEEP_START = 700L;
   private static final long SWEEP_DUR = 900L;
   private static final long SWEEP_FADE_START = 1600L;
   private static final long SWEEP_FADE_DUR = 600L;
   private static final long PIP_START = 700L;
   private static final long PIP_DUR = 300L;
   private static final long OLD_EXIT_START = 700L;
   private static final long OLD_EXIT_DUR = 300L;
   private static final long OLD_EXIT_STAGGER = 80L;
   private static final long BANNER_TEXT_EXIT_START = 2000L;
   private static final long BANNER_TEXT_EXIT_DUR = 300L;
   private static final long BANNER_BAR_RETREAT_START = 2100L;
   private static final long BANNER_BAR_RETREAT_DUR = 300L;
   private static final long BANNER_DONE = 2400L;
   private static final long LABEL_OUT_START = 2400L;
   private static final long LABEL_OUT_DUR = 250L;
   private static final long LABEL_IN_START = 2650L;
   private static final long LABEL_IN_DUR = 300L;
   private static final long LABEL_DONE = 2950L;
   private static final long FINAL_BANNER_DUR = 500L;
   private static final long SHARD_DUR = 600L;
   private static final int SHARD_COUNT = 12;
   private static final float SHARD_DISTANCE_PX = 100.0F;
   private static final String[] CN_NUM = new String[]{"一", "二", "三", "四", "五", "六", "七", "八", "九", "十"};
   private static BreakthroughSectorAnimator.Phase phase = BreakthroughSectorAnimator.Phase.IDLE;
   private static long triggerMs;
   private static int brokenSectorIndex;
   private static boolean finalBreak;
   private static List<BreakthroughPointDto> breakingOldPoints = List.of();
   private static long finalStartMs = -1L;
   private static int lastSectorId = Integer.MIN_VALUE;
   private static int lastTotalSectors;
   private static List<BreakthroughPointDto> lastRowSnapshot = List.of();
   private static long entranceStartMs = -1L;
   private static List<Integer> entranceOrder = List.of();
   private static BreakthroughHudDto lastNonNullHud;

   private BreakthroughSectorAnimator() {
   }

   static BreakthroughHudDto effectiveHud(BreakthroughHudDto live) {
      long now = Tween.now();
      if (live != null) {
         if (phase == BreakthroughSectorAnimator.Phase.FINAL) {
            reset();
         }

         lastNonNullHud = live;
         detectSectorChange(live, now);
      }

      BreakthroughHudDto activeHud = live != null ? live : lastNonNullHud;
      if (activeHud != null) {
         tickPhase(now, activeHud);
      }

      if (live != null) {
         return live;
      } else {
         return phase == BreakthroughSectorAnimator.Phase.IDLE ? null : lastNonNullHud;
      }
   }

   static void reset() {
      phase = BreakthroughSectorAnimator.Phase.IDLE;
      lastSectorId = Integer.MIN_VALUE;
      lastRowSnapshot = List.of();
      entranceStartMs = -1L;
      entranceOrder = List.of();
      finalStartMs = -1L;
   }

   private static void detectSectorChange(BreakthroughHudDto hud, long now) {
      if (lastSectorId == Integer.MIN_VALUE) {
         lastSectorId = hud.currentSectorId();
         lastTotalSectors = hud.totalSectors();
         lastRowSnapshot = pointsOfSector(hud, lastSectorId);
         beginEntrance(lastRowSnapshot, now);
      } else {
         if (phase == BreakthroughSectorAnimator.Phase.IDLE && hud.currentSectorId() != lastSectorId) {
            boolean isFinal = hud.currentSectorId() >= lastTotalSectors;
            beginBreakSequence(lastSectorId, lastRowSnapshot, isFinal, now);
            lastSectorId = hud.currentSectorId();
            lastTotalSectors = hud.totalSectors();
         } else if (phase == BreakthroughSectorAnimator.Phase.IDLE) {
            lastRowSnapshot = pointsOfSector(hud, hud.currentSectorId());
         }
      }
   }

   private static void tickPhase(long now, BreakthroughHudDto hudForEntrance) {
      if (phase == BreakthroughSectorAnimator.Phase.BREAK) {
         long t = now - triggerMs;
         long breakEnd = finalBreak ? 2400L : 2950L;
         if (t >= breakEnd) {
            if (finalBreak) {
               phase = BreakthroughSectorAnimator.Phase.FINAL;
               finalStartMs = now;
            } else {
               phase = BreakthroughSectorAnimator.Phase.IDLE;
               List<BreakthroughPointDto> pts = pointsOfSector(hudForEntrance, hudForEntrance.currentSectorId());
               lastRowSnapshot = pts;
               beginEntrance(pts, now);
            }
         }
      }
   }

   private static void beginBreakSequence(int brokenIdx, List<BreakthroughPointDto> oldPts, boolean isFinal, long now) {
      brokenSectorIndex = brokenIdx;
      breakingOldPoints = oldPts;
      finalBreak = isFinal;
      triggerMs = now;
      phase = BreakthroughSectorAnimator.Phase.BREAK;
   }

   private static void beginEntrance(List<BreakthroughPointDto> pts, long now) {
      entranceStartMs = now;
      List<Integer> order = new ArrayList<>(pts.size());

      for (BreakthroughPointDto p : pts) {
         order.add(p.pointId());
      }

      entranceOrder = order;
   }

   private static List<BreakthroughPointDto> pointsOfSector(BreakthroughHudDto hud, int sectorIndex) {
      List<BreakthroughPointDto> list = new ArrayList<>();

      for (BreakthroughPointDto p : hud.points()) {
         if (p.sectorIndex() == sectorIndex) {
            list.add(p);
         }
      }

      return list;
   }

   static boolean isBreakSequenceActive() {
      return phase == BreakthroughSectorAnimator.Phase.BREAK;
   }

   static boolean isFinalActive() {
      return phase == BreakthroughSectorAnimator.Phase.FINAL;
   }

   static List<BreakthroughSectorAnimator.RowIcon> currentRowIcons(BreakthroughHudDto hud, long now) {
      if (phase != BreakthroughSectorAnimator.Phase.IDLE) {
         return List.of();
      }

      List<BreakthroughPointDto> pts = pointsOfSector(hud, hud.currentSectorId());
      List<BreakthroughSectorAnimator.RowIcon> result = new ArrayList<>(pts.size());

      for (BreakthroughPointDto p : pts) {
         result.add(
            new BreakthroughSectorAnimator.RowIcon(
               p.pointId(), p.name(), p.owner(), p.progress(), p.x(), p.y(), p.z(), entranceOffsetY(p.pointId(), now), entranceAlpha(p.pointId(), now)
            )
         );
      }

      return result;
   }

   private static float entranceOffsetY(int pointId, long now) {
      int idx = entranceOrder.indexOf(pointId);
      if (idx >= 0 && entranceStartMs >= 0L) {
         long age = now - entranceStartMs - idx * 120L;
         if (age <= 0L) {
            return -34.0F;
         }

         if (age >= 420L) {
            return 0.0F;
         }

         float t = Tween.Ease.OUT_BACK.apply((float)age / 420.0F);
         return -34.0F * (1.0F - t);
      } else {
         return 0.0F;
      }
   }

   private static float entranceAlpha(int pointId, long now) {
      int idx = entranceOrder.indexOf(pointId);
      if (idx >= 0 && entranceStartMs >= 0L) {
         long age = now - entranceStartMs - idx * 120L;
         if (age <= 0L) {
            return 0.0F;
         }

         if (age >= 420L) {
            return 1.0F;
         }

         float t = Tween.Ease.OUT_BACK.apply((float)age / 420.0F);
         return Mth.m_14036_(t, 0.0F, 1.0F);
      } else {
         return 1.0F;
      }
   }

   static List<BreakthroughSectorAnimator.RowIcon> exitIcons(long now) {
      if (phase != BreakthroughSectorAnimator.Phase.BREAK) {
         return List.of();
      }

      long t = now - triggerMs;
      List<BreakthroughSectorAnimator.RowIcon> result = new ArrayList<>(breakingOldPoints.size());

      for (int i = 0; i < breakingOldPoints.size(); i++) {
         BreakthroughPointDto p = breakingOldPoints.get(i);
         long localStart = 700L + i * 80L;
         long age = t - localStart;
         float offsetY;
         float alpha;
         if (age < 0L) {
            offsetY = 0.0F;
            alpha = 1.0F;
         } else {
            if (age >= 300L) {
               continue;
            }

            float et = Tween.Ease.IN_CUBIC.apply((float)age / 300.0F);
            offsetY = -40.0F * et;
            alpha = 1.0F - et;
         }

         result.add(new BreakthroughSectorAnimator.RowIcon(p.pointId(), p.name(), p.owner(), p.progress(), p.x(), p.y(), p.z(), offsetY, alpha));
      }

      return result;
   }

   static String labelText(BreakthroughHudDto hud, long now) {
      if (phase == BreakthroughSectorAnimator.Phase.BREAK) {
         long t = now - triggerMs;
         if (t >= 2400L && t < 2650L) {
            return "第 " + (brokenSectorIndex + 1) + " 区域";
         }
      }

      return "第 " + (hud.currentSectorId() + 1) + " 区域";
   }

   static float labelOffsetFrac(long now) {
      if (phase != BreakthroughSectorAnimator.Phase.BREAK) {
         return 0.0F;
      } else {
         long t = now - triggerMs;
         if (t < 2400L) {
            return 0.0F;
         } else if (t < 2650L) {
            float p = Tween.Ease.IN_CUBIC.apply((float)(t - 2400L) / 250.0F);
            return -1.1F * p;
         } else if (t < 2950L) {
            float p = Tween.Ease.OUT_EXPO.apply((float)(t - 2650L) / 300.0F);
            return 1.1F - 1.1F * p;
         } else {
            return 0.0F;
         }
      }
   }

   static boolean bannerVisible(long now) {
      return phase == BreakthroughSectorAnimator.Phase.BREAK && now - triggerMs < 2400L;
   }

   static String bannerTitle() {
      String cn = brokenSectorIndex < CN_NUM.length ? CN_NUM[brokenSectorIndex] : String.valueOf(brokenSectorIndex + 1);
      return "第 " + cn + " 区域 — 已突破";
   }

   static String bannerSubtitle() {
      return "战线正在推进";
   }

   static float bannerBarScaleX(long now) {
      long t = now - triggerMs;
      if (t < 350L) {
         return 0.0F;
      } else if (t < 2100L) {
         return Tween.Ease.OUT_EXPO.apply(Mth.m_14036_((float)(t - 350L) / 400.0F, 0.0F, 1.0F));
      } else if (t < 2400L) {
         float p = Tween.Ease.IN_CUBIC.apply((float)(t - 2100L) / 300.0F);
         return 1.0F - p;
      } else {
         return 0.0F;
      }
   }

   static float bannerTitleOffsetFrac(long now) {
      return bannerTextOffsetFrac(now, 500L, 500L);
   }

   static float bannerSubtitleOffsetFrac(long now) {
      return bannerTextOffsetFrac(now, 650L, 500L);
   }

   private static float bannerTextOffsetFrac(long now, long enterStart, long enterDur) {
      long t = now - triggerMs;
      if (t < enterStart) {
         return 1.1F;
      } else if (t < enterStart + enterDur) {
         float p = Tween.Ease.OUT_EXPO.apply((float)(t - enterStart) / (float)enterDur);
         return 1.1F - 1.1F * p;
      } else if (t < 2000L) {
         return 0.0F;
      } else if (t < 2300L) {
         float p = Tween.Ease.IN_CUBIC.apply((float)(t - 2000L) / 300.0F);
         return -1.15F * p;
      } else {
         return -1.15F;
      }
   }

   static float sweepXFrac(long now) {
      if (phase != BreakthroughSectorAnimator.Phase.BREAK) {
         return 0.0F;
      } else {
         long t = now - triggerMs;
         if (t < 700L) {
            return 0.0F;
         } else {
            return t < 1600L ? Tween.Ease.OUT_CUBIC.apply((float)(t - 700L) / 900.0F) : 1.0F;
         }
      }
   }

   static float sweepAlpha(long now) {
      if (phase != BreakthroughSectorAnimator.Phase.BREAK) {
         return 0.0F;
      } else {
         long t = now - triggerMs;
         if (t < 700L) {
            return 0.0F;
         } else if (t < 1600L) {
            return 1.0F;
         } else {
            return t < 2200L ? 1.0F - Tween.Ease.OUT_CUBIC.apply((float)(t - 1600L) / 600.0F) : 0.0F;
         }
      }
   }

   static int breakingPipIndex() {
      return phase == BreakthroughSectorAnimator.Phase.BREAK ? brokenSectorIndex : -1;
   }

   static float pipBounceScaleY(long now) {
      long t = now - triggerMs;
      if (t >= 700L && t < 1000L) {
         float raw = (float)(t - 700L) / 300.0F;
         float eased = Tween.Ease.OUT_BACK.apply(raw);
         return 1.0F + 1.5F * (float)Math.sin(eased * Math.PI);
      } else {
         return 1.0F;
      }
   }

   static float finalBannerAlpha(long now) {
      if (phase != BreakthroughSectorAnimator.Phase.FINAL) {
         return 0.0F;
      }

      float x = finalRawX(now);
      return Mth.m_14036_(x, 0.0F, 1.0F);
   }

   static float finalBannerScale(long now) {
      return phase != BreakthroughSectorAnimator.Phase.FINAL ? 0.9F : 0.9F + 0.1F * finalRawX(now);
   }

   private static float finalRawX(long now) {
      float t = Mth.m_14036_((float)(now - finalStartMs) / 500.0F, 0.0F, 1.0F);
      return Tween.Ease.OUT_BACK.apply(t);
   }

   static List<float[]> shardOffsets(long now) {
      if (phase != BreakthroughSectorAnimator.Phase.FINAL) {
         return List.of();
      }

      long age = now - finalStartMs;
      if (age >= 0L && age < 600L) {
         float x = Tween.Ease.OUT_CUBIC.apply((float)age / 600.0F);
         List<float[]> result = new ArrayList<>(12);

         for (int i = 0; i < 12; i++) {
            double angle = Math.toRadians(i * 30.0);
            float dx = (float)Math.cos(angle) * 100.0F * x;
            float dy = (float)Math.sin(angle) * 100.0F * x;
            result.add(new float[]{dx, dy, 1.0F - x});
         }

         return result;
      } else {
         return List.of();
      }
   }

   private enum Phase {
      IDLE,
      BREAK,
      FINAL;
   }

   record RowIcon(int pointId, String name, int owner, int progress, double x, double y, double z, float offsetY, float alpha) {
   }
}

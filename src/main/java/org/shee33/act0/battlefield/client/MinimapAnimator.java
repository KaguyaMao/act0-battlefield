package org.shee33.act0.battlefield.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class MinimapAnimator {
   private static final double MATE_CHASE = 0.1;
   private static final float ROT_CHASE = 0.06F;
   private static final double PROGRESS_CHASE = 0.12;
   private static final long SWEEP_FADE_IN_MS = 300L;
   private static final long SWEEP_SPIN_MS = 800L;
   private static final long SWEEP_DELAY_MS = 150L;
   private static final long DAMAGE_MS = 900L;
   private static final long PING_POP_MS = 320L;
   private static final long PING_RING_MS = 700L;
   private static final long PING_LIFE_MS = 4000L;
   private static final long PING_FADE_MS = 400L;
   private static final Map<String, double[]> MATE_RENDER = new LinkedHashMap<>();
   private static final Map<Integer, Double> POINT_PROGRESS = new LinkedHashMap<>();
   private static final List<MinimapAnimator.DamageArc> DAMAGE = new ArrayList<>();
   private static final List<MinimapAnimator.Ping> PINGS = new ArrayList<>();
   private static float smoothedYaw;
   private static boolean yawInitialised;
   private static long sweepStartMs = -1L;

   private MinimapAnimator() {
   }

   static void clear() {
      MATE_RENDER.clear();
      POINT_PROGRESS.clear();
      DAMAGE.clear();
      PINGS.clear();
      yawInitialised = false;
      sweepStartMs = -1L;
   }

   static void playIntro(long now) {
      sweepStartMs = now;
   }

   static float smoothYaw(float rawYaw, long now) {
      if (!yawInitialised) {
         smoothedYaw = rawYaw;
         yawInitialised = true;
         return smoothedYaw;
      } else {
         smoothedYaw = smoothedYaw + MinimapMath.shortestArcStep(smoothedYaw, rawYaw, 0.06F);
         return smoothedYaw;
      }
   }

   static double[] mateRenderPos(String name, double syncX, double syncZ) {
      double[] cur = MATE_RENDER.get(name);
      if (cur == null) {
         cur = new double[]{syncX, syncZ};
         MATE_RENDER.put(name, cur);
         return cur;
      } else {
         cur[0] = MinimapMath.chase(cur[0], syncX, 0.1);
         cur[1] = MinimapMath.chase(cur[1], syncZ, 0.1);
         return cur;
      }
   }

   static void retainMates(Set<String> present) {
      MATE_RENDER.keySet().removeIf(k -> !present.contains(k));
   }

   static double pointProgress(int pointId, double syncProgress) {
      double cur = POINT_PROGRESS.getOrDefault(pointId, syncProgress);
      double next = MinimapMath.chase(cur, syncProgress, 0.12);
      POINT_PROGRESS.put(pointId, next);
      return next;
   }

   static void onDamageFrom(float worldBearingRad, long now) {
      DAMAGE.removeIf(d -> now - d.startMs() >= 900L);
      DAMAGE.add(new MinimapAnimator.DamageArc(worldBearingRad, now));
   }

   static List<float[]> activeDamageArcs(long now) {
      List<float[]> out = new ArrayList<>();
      Iterator<MinimapAnimator.DamageArc> it = DAMAGE.iterator();

      while (it.hasNext()) {
         MinimapAnimator.DamageArc d = it.next();
         float t = (float)(now - d.startMs()) / 900.0F;
         if (t >= 1.0F) {
            it.remove();
         } else {
            out.add(new float[]{d.bearingRad(), 1.0F - Tween.Ease.OUT_CUBIC.apply(t)});
         }
      }

      return out;
   }

   static void addPing(double x, double z, long now) {
      PINGS.removeIf(p -> now - p.startMs() >= 4400L);
      PINGS.add(new MinimapAnimator.Ping(x, z, now));
   }

   static List<MinimapAnimator.Ping> pings(long now) {
      PINGS.removeIf(p -> now - p.startMs() >= 4400L);
      return PINGS;
   }

   static float pingAlpha(MinimapAnimator.Ping ping, long now) {
      long age = now - ping.startMs();
      if (age < 320L) {
         return Math.min(1.0F, Tween.Ease.OUT_BACK.apply((float)age / 320.0F));
      } else {
         return age < 4000L ? 1.0F : 1.0F - Tween.Ease.IN_CUBIC.apply(Math.min(1.0F, (float)(age - 4000L) / 400.0F));
      }
   }

   static float pingRingProgress(MinimapAnimator.Ping ping, long now) {
      return Math.min(1.0F, (float)(now - ping.startMs()) / 700.0F);
   }

   static float introPanel(long now) {
      return sweepStartMs < 0L ? 1.0F : Tween.Ease.OUT_CUBIC.apply(Math.min(1.0F, (float)(now - sweepStartMs) / 300.0F));
   }

   static float introSweep(long now) {
      if (sweepStartMs < 0L) {
         return -1.0F;
      } else {
         long age = now - sweepStartMs - 150L;
         if (age < 0L) {
            return 0.0F;
         } else {
            return age >= 800L ? -1.0F : Tween.Ease.OUT_CUBIC.apply((float)age / 800.0F);
         }
      }
   }

   private record DamageArc(float bearingRad, long startMs) {
   }

   record Ping(double x, double z, long startMs) {
   }
}

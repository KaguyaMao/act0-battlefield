package org.shee33.act0.battlefield.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Mth;
import org.shee33.act0.battlefield.network.BreakthroughHudDto;
import org.shee33.act0.battlefield.network.BreakthroughPointDto;
import org.shee33.act0.battlefield.network.CapturePointEventPacket;

final class BreakthroughFocusAnimator {
   private static final long DROP_IN_MS = 500L;
   static final long SUB_FADE_IN_MS = 250L;
   static final long SUB_FADE_IN_DELAY_MS = 300L;
   private static final long COMPLETE_HOLD_MS = 900L;
   private static final long RETREAT_MS = 450L;
   private static final long RETREAT_DELAY_MS = 120L;
   static final long SUB_FADE_OUT_MS = 200L;
   private static final long ACCOUNT_BOUNCE_MS = 380L;
   private static final float CHASE_FACTOR = 0.15F;
   private static final float CONTEST_PULSE_AMPLITUDE = 0.03F;
   private static final float CONTEST_PULSE_PERIOD_MS = 90.0F;
   private static BreakthroughFocusAnimator.Phase phase = BreakthroughFocusAnimator.Phase.IDLE;
   private static long phaseStartMs;
   private static int pointId = -1;
   private static boolean completedFriendly;
   private static float shownProgress;
   private static long lastEventSeenMs = -1L;
   private static long contestStartMs = -1L;
   private static int lastRingColor = -10390;
   private static int lastTextColor = -10390;
   private static int lastLetterColor = -38306;
   private static String lastStatusText = "";
   private static int frozenRingColor;
   private static int frozenTextColor;
   private static int frozenLetterColor;
   private static String frozenStatusText = "";
   private static int frozenPercent;
   private static float retreatFromX;
   private static float retreatFromY;
   private static float retreatFromScale;
   private static long accountBounceStartMs = -1L;
   private static int accountBouncePointId = -1;
   private static final Map<Integer, float[]> slots = new HashMap<>();
   private static float targetX;
   private static float targetY;
   private static float smallDiameter = 18.0F;
   private static float focusDiameter = 50.0F;
   private static int lastKnownState = 0;

   private BreakthroughFocusAnimator() {
   }

   static void reportSlot(int id, float cx, float cy, float diameter) {
      slots.put(id, new float[]{cx, cy, diameter});
   }

   static void reset() {
      phase = BreakthroughFocusAnimator.Phase.IDLE;
      pointId = -1;
      completedFriendly = false;
      shownProgress = 0.0F;
      lastEventSeenMs = -1L;
      contestStartMs = -1L;
      accountBounceStartMs = -1L;
      accountBouncePointId = -1;
      slots.clear();
   }

   static void configureGeometry(float targetXpx, float targetYpx, float smallD, float focusD) {
      targetX = targetXpx;
      targetY = targetYpx;
      smallDiameter = smallD;
      focusDiameter = focusD;
   }

   static int ghostPointId() {
      return phase == BreakthroughFocusAnimator.Phase.IDLE ? -1 : pointId;
   }

   static float accountBounceScale(int id, long now) {
      if (id == accountBouncePointId && accountBounceStartMs >= 0L) {
         long age = now - accountBounceStartMs;
         if (age >= 380L) {
            accountBouncePointId = -1;
            return 1.0F;
         } else {
            float t = Mth.m_14036_((float)age / 380.0F, 0.0F, 1.0F);
            return 0.7F + 0.3F * Tween.Ease.OUT_BACK.apply(t);
         }
      } else {
         return 1.0F;
      }
   }

   static BreakthroughFocusAnimator.Snapshot update(BreakthroughHudDto hud) {
      long now = Tween.now();
      boolean liveActive = hud.focusState() != 0 && !hud.focusName().isBlank();
      BreakthroughPointDto live = liveActive ? findByName(hud.points(), hud.focusName()) : null;
      int liveId = live != null ? live.pointId() : -1;
      if (phase == BreakthroughFocusAnimator.Phase.IDLE) {
         if (live == null) {
            return null;
         }

         beginSession(live, now);
      }

      boolean stillFocused = liveActive && liveId == pointId;
      boolean interruptible = phase == BreakthroughFocusAnimator.Phase.DROP_IN || phase == BreakthroughFocusAnimator.Phase.ACTIVE;
      if (!stillFocused && interruptible) {
         beginRetreat(now);
      }

      BreakthroughPointDto current = live != null ? live : findById(hud.points(), pointId);
      int state = stillFocused ? hud.focusState() : lastKnownState;
      float realProgress = stillFocused ? hud.focusProgress() : shownProgress;
      lastKnownState = state;
      advance(now, state, realProgress);
      return phase == BreakthroughFocusAnimator.Phase.IDLE ? null : buildSnapshot(now, current, state);
   }

   private static void beginSession(BreakthroughPointDto point, long now) {
      pointId = point.pointId();
      completedFriendly = false;
      shownProgress = 0.0F;
      ClientCapturePointEvent.Snapshot ev = ClientCapturePointEvent.latestEvent(pointId);
      lastEventSeenMs = ev != null ? ev.atMs() : -1L;
      contestStartMs = -1L;
      phase = BreakthroughFocusAnimator.Phase.DROP_IN;
      phaseStartMs = now;
   }

   private static void advance(long now, int state, float realProgress) {
      switch (phase) {
         case DROP_IN:
            updateChase(state, realProgress, now);
            if (now - phaseStartMs >= 500L) {
               phase = BreakthroughFocusAnimator.Phase.ACTIVE;
               phaseStartMs = now;
            }
            break;
         case ACTIVE:
            updateChase(state, realProgress, now);
            checkEdgeEvents(now);
            break;
         case COMPLETE_HOLD:
            if (now - phaseStartMs >= 900L) {
               beginRetreat(now);
            }
            break;
         case RETREAT:
            if (now - phaseStartMs >= 570L) {
               finishSession(now);
            }
      }
   }

   private static void updateChase(int state, float realProgress, long now) {
      if (state == 3) {
         if (contestStartMs < 0L) {
            contestStartMs = now;
         }
      } else {
         contestStartMs = -1L;
         shownProgress = Tween.chase(shownProgress, realProgress, 0.15F);
      }
   }

   private static void checkEdgeEvents(long now) {
      ClientCapturePointEvent.Snapshot ev = ClientCapturePointEvent.latestEvent(pointId);
      if (ev != null && ev.atMs() > lastEventSeenMs) {
         lastEventSeenMs = ev.atMs();
         if (ev.kind() == CapturePointEventPacket.Kind.CAPTURED_NEW || ev.kind() == CapturePointEventPacket.Kind.CAPTURED_RECOVERED) {
            shownProgress = 100.0F;
            completedFriendly = ev.factionCode() == 1;
            phase = BreakthroughFocusAnimator.Phase.COMPLETE_HOLD;
            phaseStartMs = now;
         }
      }
   }

   private static void beginRetreat(long now) {
      float[] pos = liveXYScale(now);
      retreatFromX = pos[0];
      retreatFromY = pos[1];
      retreatFromScale = pos[2];
      frozenRingColor = lastRingColor;
      frozenTextColor = lastTextColor;
      frozenLetterColor = lastLetterColor;
      frozenStatusText = lastStatusText;
      frozenPercent = Math.round(shownProgress);
      phase = BreakthroughFocusAnimator.Phase.RETREAT;
      phaseStartMs = now;
   }

   private static void finishSession(long now) {
      if (completedFriendly) {
         accountBouncePointId = pointId;
         accountBounceStartMs = now;
      }

      phase = BreakthroughFocusAnimator.Phase.IDLE;
      pointId = -1;
   }

   private static float[] liveXYScale(long now) {
      float[] slot = slots.getOrDefault(pointId, new float[]{targetX, targetY, smallDiameter});
      float x0 = slot[0];
      float y0 = slot[1];
      float s0 = smallDiameter / focusDiameter;

      return switch (phase) {
         case DROP_IN -> {
            float t = Tween.Ease.OUT_EXPO.apply(Mth.m_14036_((float)(now - phaseStartMs) / 500.0F, 0.0F, 1.0F));
            yield new float[]{Mth.m_14179_(t, x0, targetX), Mth.m_14179_(t, y0, targetY), Mth.m_14179_(t, s0, 1.0F)};
         }
         case RETREAT -> {
            float t = Tween.Ease.IN_OUT_CUBIC.apply(Mth.m_14036_((float)(now - phaseStartMs - 120L) / 450.0F, 0.0F, 1.0F));
            yield new float[]{Mth.m_14179_(t, retreatFromX, x0), Mth.m_14179_(t, retreatFromY, y0), Mth.m_14179_(t, retreatFromScale, s0)};
         }
         default -> new float[]{targetX, targetY, 1.0F};
      };
   }

   private static BreakthroughPointDto findByName(List<BreakthroughPointDto> points, String name) {
      for (BreakthroughPointDto p : points) {
         if (p.name().equals(name)) {
            return p;
         }
      }

      return null;
   }

   private static BreakthroughPointDto findById(List<BreakthroughPointDto> points, int id) {
      for (BreakthroughPointDto p : points) {
         if (p.pointId() == id) {
            return p;
         }
      }

      return null;
   }

   private static float contestPulseScale(long now) {
      if (contestStartMs < 0L) {
         return 1.0F;
      }

      long elapsed = now - contestStartMs;
      return 1.0F + 0.03F * (float)Math.sin((float)elapsed / 90.0F);
   }

   private static BreakthroughFocusAnimator.Snapshot buildSnapshot(long now, BreakthroughPointDto current, int state) {
      float[] xyScale = liveXYScale(now);
      float pulseScale = 1.0F;
      int ringColor;
      int textColor;
      int letterColor;
      String statusText;
      int percent;
      float subordinateAlpha;
      switch (phase) {
         case DROP_IN:
         case ACTIVE:
            boolean contested = state == 3;
            if (contested) {
               ringColor = -38306;
               textColor = -38306;
               statusText = "遭到反击";
            } else {
               ringColor = -10390;
               textColor = -10390;
               statusText = "正在占领";
            }

            letterColor = -38306;
            percent = Math.round(shownProgress);
            lastRingColor = ringColor;
            lastTextColor = textColor;
            lastLetterColor = letterColor;
            lastStatusText = statusText;
            if (phase == BreakthroughFocusAnimator.Phase.DROP_IN) {
               long agex = now - phaseStartMs;
               subordinateAlpha = Tween.Ease.OUT_CUBIC.apply(Mth.m_14036_((float)(agex - 300L) / 250.0F, 0.0F, 1.0F));
            } else {
               subordinateAlpha = 1.0F;
               if (contested) {
                  pulseScale = contestPulseScale(now);
               }
            }
            break;
         case COMPLETE_HOLD:
            boolean friendly = completedFriendly;
            ringColor = friendly ? -11556609 : -38306;
            textColor = ringColor;
            letterColor = ringColor;
            statusText = friendly ? "已占领" : "已失守";
            percent = 100;
            subordinateAlpha = 1.0F;
            lastRingColor = ringColor;
            lastTextColor = textColor;
            lastLetterColor = letterColor;
            lastStatusText = statusText;
            break;
         case RETREAT:
            ringColor = frozenRingColor;
            textColor = frozenTextColor;
            letterColor = frozenLetterColor;
            statusText = frozenStatusText;
            percent = frozenPercent;
            long age = now - phaseStartMs;
            subordinateAlpha = 1.0F - Tween.Ease.IN_CUBIC.apply(Mth.m_14036_((float)age / 200.0F, 0.0F, 1.0F));
            break;
         default:
            ringColor = -10390;
            textColor = -10390;
            letterColor = -38306;
            statusText = "";
            percent = 0;
            subordinateAlpha = 0.0F;
      }

      String letter = current != null && !current.name().isBlank() ? current.name().substring(0, 1) : "";
      return new BreakthroughFocusAnimator.Snapshot(
         pointId,
         letter,
         xyScale[0],
         xyScale[1],
         xyScale[2] * pulseScale,
         ringColor,
         textColor,
         letterColor,
         statusText,
         percent,
         Mth.m_14036_(subordinateAlpha, 0.0F, 1.0F)
      );
   }

   private enum Phase {
      IDLE,
      DROP_IN,
      ACTIVE,
      COMPLETE_HOLD,
      RETREAT;
   }

   record Snapshot(
      int pointId,
      String letter,
      float x,
      float y,
      float scale,
      int ringColor,
      int textColor,
      int letterColor,
      String statusText,
      int percent,
      float subordinateAlpha
   ) {
   }
}

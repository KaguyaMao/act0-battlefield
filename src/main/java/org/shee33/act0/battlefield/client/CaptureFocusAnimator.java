package org.shee33.act0.battlefield.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Mth;
import org.shee33.act0.battlefield.network.BattleHudDto;
import org.shee33.act0.battlefield.network.CapturePointEventPacket;
import org.shee33.act0.battlefield.network.ControlPointHudDto;

final class CaptureFocusAnimator {
   private static final long DROP_IN_MS = 500L;
   static final long SUB_FADE_IN_MS = 250L;
   static final long SUB_FADE_IN_DELAY_MS = 300L;
   private static final long NEUTRAL_HOLD_MS = 600L;
   private static final long RING_REWIND_MS = 400L;
   private static final long ROUND_PULSE_MS = 180L;
   private static final long COMPLETE_HOLD_MS = 900L;
   private static final long RETREAT_MS = 450L;
   private static final long RETREAT_DELAY_MS = 120L;
   static final long SUB_FADE_OUT_MS = 200L;
   private static final long ACCOUNT_BOUNCE_MS = 380L;
   private static final float CHASE_FACTOR = 0.15F;
   private static final float CONTEST_PULSE_AMPLITUDE = 0.03F;
   private static final float CONTEST_PULSE_PERIOD_MS = 90.0F;
   private static CaptureFocusAnimator.Phase phase = CaptureFocusAnimator.Phase.IDLE;
   private static long phaseStartMs;
   private static int pointId = -1;
   private static boolean twoRoundMode;
   private static boolean secondRound;
   private static boolean completedFriendly;
   private static float shownProgress;
   private static long lastEventSeenMs = -1L;
   private static long contestStartMs = -1L;
   private static int lastRingColor = -10390;
   private static int lastTextColor = -10390;
   private static int lastLetterColor = -1511950;
   private static String lastStatusText = "";
   private static String lastRoundText = "";
   private static int frozenRingColor;
   private static int frozenTextColor;
   private static int frozenLetterColor;
   private static String frozenStatusText = "";
   private static String frozenRoundText = "";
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

   private CaptureFocusAnimator() {
   }

   static void reportSlot(int id, float cx, float cy, float diameter) {
      slots.put(id, new float[]{cx, cy, diameter});
   }

   static void reset() {
      phase = CaptureFocusAnimator.Phase.IDLE;
      pointId = -1;
      twoRoundMode = false;
      secondRound = false;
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
      return phase == CaptureFocusAnimator.Phase.IDLE ? -1 : pointId;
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

   static CaptureFocusAnimator.Snapshot update(BattleHudDto hud) {
      long now = Tween.now();
      int myFaction = hud.myFaction();
      boolean liveActive = hud.focusState() != 0 && !hud.focusName().isBlank();
      ControlPointHudDto live = liveActive ? findByName(hud.points(), hud.focusName()) : null;
      int liveId = live != null ? live.pointId() : -1;
      if (phase == CaptureFocusAnimator.Phase.IDLE) {
         if (live == null) {
            return null;
         }

         beginSession(live, myFaction, now);
      }

      boolean stillFocused = liveActive && liveId == pointId;
      boolean interruptible = phase == CaptureFocusAnimator.Phase.DROP_IN || phase == CaptureFocusAnimator.Phase.ACTIVE;
      if (!stillFocused && interruptible) {
         beginRetreat(now);
      }

      ControlPointHudDto current = live != null ? live : findById(hud.points(), pointId);
      advance(now, current, myFaction, hud.focusState());
      return phase == CaptureFocusAnimator.Phase.IDLE ? null : buildSnapshot(now, current, myFaction, hud.focusState());
   }

   private static void beginSession(ControlPointHudDto point, int myFaction, long now) {
      pointId = point.pointId();
      twoRoundMode = point.owner() != 0 && point.owner() != myFaction;
      secondRound = false;
      completedFriendly = false;
      shownProgress = computeRoundProgress(point, myFaction);
      ClientCapturePointEvent.Snapshot ev = ClientCapturePointEvent.latestEvent(pointId);
      lastEventSeenMs = ev != null ? ev.atMs() : -1L;
      contestStartMs = -1L;
      phase = CaptureFocusAnimator.Phase.DROP_IN;
      phaseStartMs = now;
   }

   private static void advance(long now, ControlPointHudDto current, int myFaction, int state) {
      switch (phase) {
         case DROP_IN:
            updateChase(current, myFaction, state, now);
            if (now - phaseStartMs >= 500L) {
               phase = CaptureFocusAnimator.Phase.ACTIVE;
               phaseStartMs = now;
            }
            break;
         case ACTIVE:
            updateChase(current, myFaction, state, now);
            checkEdgeEvents(now, myFaction);
            break;
         case ROUND_HOLD:
            if (now - phaseStartMs >= 600L) {
               phase = CaptureFocusAnimator.Phase.ROUND_REWIND;
               phaseStartMs = now;
            }
            break;
         case ROUND_REWIND:
            float t = Mth.m_14036_((float)(now - phaseStartMs) / 400.0F, 0.0F, 1.0F);
            shownProgress = 100.0F * (1.0F - Tween.Ease.OUT_CUBIC.apply(t));
            if (t >= 1.0F) {
               secondRound = true;
               shownProgress = 0.0F;
               phase = CaptureFocusAnimator.Phase.ROUND_PULSE;
               phaseStartMs = now;
            }
            break;
         case ROUND_PULSE:
            if (now - phaseStartMs >= 180L) {
               phase = CaptureFocusAnimator.Phase.ACTIVE;
               phaseStartMs = now;
            }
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

   private static void updateChase(ControlPointHudDto current, int myFaction, int state, long now) {
      if (current != null) {
         if (state == 3) {
            if (contestStartMs < 0L) {
               contestStartMs = now;
            }
         } else {
            contestStartMs = -1L;
            float real = computeRoundProgress(current, myFaction);
            shownProgress = Tween.chase(shownProgress, real, 0.15F);
         }
      }
   }

   private static void checkEdgeEvents(long now, int myFaction) {
      ClientCapturePointEvent.Snapshot ev = ClientCapturePointEvent.latestEvent(pointId);
      if (ev != null && ev.atMs() > lastEventSeenMs) {
         lastEventSeenMs = ev.atMs();
         if (ev.kind() == CapturePointEventPacket.Kind.LOST && twoRoundMode && !secondRound) {
            shownProgress = 100.0F;
            phase = CaptureFocusAnimator.Phase.ROUND_HOLD;
            phaseStartMs = now;
         } else if (ev.kind() == CapturePointEventPacket.Kind.CAPTURED_NEW || ev.kind() == CapturePointEventPacket.Kind.CAPTURED_RECOVERED) {
            shownProgress = 100.0F;
            completedFriendly = true;
            phase = CaptureFocusAnimator.Phase.COMPLETE_HOLD;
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
      frozenRoundText = lastRoundText;
      frozenPercent = Math.round(shownProgress);
      phase = CaptureFocusAnimator.Phase.RETREAT;
      phaseStartMs = now;
   }

   private static void finishSession(long now) {
      if (completedFriendly) {
         accountBouncePointId = pointId;
         accountBounceStartMs = now;
      }

      phase = CaptureFocusAnimator.Phase.IDLE;
      pointId = -1;
   }

   private static float computeRoundProgress(ControlPointHudDto p, int myFaction) {
      return p.owner() != 0 && p.owner() != myFaction ? 100.0F - p.progress() : p.progress();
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

   private static ControlPointHudDto findByName(List<ControlPointHudDto> points, String name) {
      for (ControlPointHudDto p : points) {
         if (p.name().equals(name)) {
            return p;
         }
      }

      return null;
   }

   private static ControlPointHudDto findById(List<ControlPointHudDto> points, int id) {
      for (ControlPointHudDto p : points) {
         if (p.pointId() == id) {
            return p;
         }
      }

      return null;
   }

   private static void buildLiveColorsAndText(int myFaction, int state) {
      boolean contested = state == 3;
      boolean round1 = twoRoundMode && !secondRound;
      if (contested) {
         lastRingColor = -38306;
         lastTextColor = -38306;
         lastLetterColor = round1 ? -38306 : -1511950;
         lastStatusText = "争夺中";
      } else {
         lastRingColor = -10390;
         lastTextColor = -10390;
         lastLetterColor = round1 ? -38306 : -1511950;
         lastStatusText = round1 ? "正在中立化" : (state == 2 ? "正在防守" : "正在占领");
      }

      lastRoundText = twoRoundMode ? (secondRound ? "第 2 / 2 轮" : "第 1 / 2 轮") : "";
   }

   private static float contestPulseScale(long now) {
      if (contestStartMs < 0L) {
         return 1.0F;
      }

      long elapsed = now - contestStartMs;
      return 1.0F + 0.03F * (float)Math.sin((float)elapsed / 90.0F);
   }

   private static float roundPulseScale(long now) {
      float t = Mth.m_14036_((float)(now - phaseStartMs) / 180.0F, 0.0F, 1.0F);
      return 1.0F + 0.25F * (float)Math.sin(t * Math.PI);
   }

   private static CaptureFocusAnimator.Snapshot buildSnapshot(long now, ControlPointHudDto current, int myFaction, int state) {
      float[] xyScale = liveXYScale(now);
      float pulseScale = 1.0F;
      int ringColor;
      int textColor;
      int letterColor;
      String statusText;
      String roundText;
      int percent;
      float subordinateAlpha;
      switch (phase) {
         case DROP_IN: {
            buildLiveColorsAndText(myFaction, state);
            ringColor = lastRingColor;
            textColor = lastTextColor;
            letterColor = lastLetterColor;
            statusText = lastStatusText;
            roundText = lastRoundText;
            percent = Math.round(shownProgress);
            long age = now - phaseStartMs;
            subordinateAlpha = Tween.Ease.OUT_CUBIC.apply(Mth.m_14036_((float)(age - 300L) / 250.0F, 0.0F, 1.0F));
            break;
         }
         case ACTIVE:
            buildLiveColorsAndText(myFaction, state);
            ringColor = lastRingColor;
            textColor = lastTextColor;
            letterColor = lastLetterColor;
            statusText = lastStatusText;
            roundText = lastRoundText;
            percent = Math.round(shownProgress);
            subordinateAlpha = 1.0F;
            if (state == 3) {
               pulseScale = contestPulseScale(now);
            }
            break;
         case ROUND_HOLD:
         case ROUND_REWIND:
            ringColor = -3551532;
            textColor = -3551532;
            letterColor = -1511950;
            statusText = "已中立化";
            roundText = lastRoundText.isEmpty() ? "第 1 / 2 轮" : lastRoundText;
            percent = Math.round(shownProgress);
            subordinateAlpha = 1.0F;
            lastRingColor = ringColor;
            lastTextColor = textColor;
            lastLetterColor = letterColor;
            lastStatusText = statusText;
            lastRoundText = roundText;
            break;
         case ROUND_PULSE:
            ringColor = -10390;
            textColor = -10390;
            letterColor = -1511950;
            statusText = "正在占领";
            roundText = "第 2 / 2 轮";
            percent = Math.round(shownProgress);
            subordinateAlpha = 1.0F;
            pulseScale = 1.0F;
            lastRingColor = ringColor;
            lastTextColor = textColor;
            lastLetterColor = letterColor;
            lastStatusText = statusText;
            lastRoundText = roundText;
            break;
         case COMPLETE_HOLD:
            ringColor = -11556609;
            textColor = -11556609;
            letterColor = -11556609;
            statusText = "已占领";
            roundText = "";
            percent = 100;
            subordinateAlpha = 1.0F;
            lastRingColor = ringColor;
            lastTextColor = textColor;
            lastLetterColor = letterColor;
            lastStatusText = statusText;
            lastRoundText = roundText;
            break;
         case RETREAT: {
            ringColor = frozenRingColor;
            textColor = frozenTextColor;
            letterColor = frozenLetterColor;
            statusText = frozenStatusText;
            roundText = frozenRoundText;
            percent = frozenPercent;
            long age = now - phaseStartMs;
            subordinateAlpha = 1.0F - Tween.Ease.IN_CUBIC.apply(Mth.m_14036_((float)age / 200.0F, 0.0F, 1.0F));
            break;
         }
         default:
            ringColor = -10390;
            textColor = -10390;
            letterColor = -1511950;
            statusText = "";
            roundText = "";
            percent = 0;
            subordinateAlpha = 0.0F;
      }

      float roundPulse = phase == CaptureFocusAnimator.Phase.ROUND_PULSE ? roundPulseScale(now) : 1.0F;
      String letter = current != null && !current.name().isBlank() ? current.name().substring(0, 1) : "";
      return new CaptureFocusAnimator.Snapshot(
         pointId,
         letter,
         xyScale[0],
         xyScale[1],
         xyScale[2] * pulseScale,
         ringColor,
         textColor,
         letterColor,
         statusText,
         roundText,
         percent,
         Mth.m_14036_(subordinateAlpha, 0.0F, 1.0F),
         roundPulse
      );
   }

   private enum Phase {
      IDLE,
      DROP_IN,
      ACTIVE,
      ROUND_HOLD,
      ROUND_REWIND,
      ROUND_PULSE,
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
      String roundText,
      int percent,
      float subordinateAlpha,
      float roundPulseScale
   ) {
   }
}

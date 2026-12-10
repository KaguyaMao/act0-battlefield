package org.shee33.act0.battlefield.client;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import org.shee33.act0.battlefield.network.CapturePointEventPacket;

public final class ClientCapturePointEvent {
   public static final long BANNER_IN_MS = 220L;
   public static final long BANNER_OUT_MS = 280L;
   private static final long MINIMAP_PULSE_MS = 600L;
   private static final int MAX_QUEUE = 4;
   private static final Deque<ClientCapturePointEvent.Entry> QUEUE = new ArrayDeque<>();
   private static final Map<Integer, Long> pointPulseAt = new LinkedHashMap<>();
   private static final Map<Integer, ClientCapturePointEvent.Snapshot> lastEventByPoint = new LinkedHashMap<>();
   @Nullable
   private static ClientCapturePointEvent.Entry active;
   private static long activeStartedMs;

   private ClientCapturePointEvent() {
   }

   static void reset() {
      QUEUE.clear();
      pointPulseAt.clear();
      lastEventByPoint.clear();
      active = null;
      activeStartedMs = 0L;
   }

   public static void trigger(int pointId, CapturePointEventPacket.Kind kind, int factionCode) {
      long now = System.currentTimeMillis();
      pointPulseAt.put(pointId, now);
      lastEventByPoint.put(pointId, new ClientCapturePointEvent.Snapshot(kind, factionCode, now));
      QUEUE.addLast(new ClientCapturePointEvent.Entry(pointId, kind, factionCode));

      while (QUEUE.size() > 4) {
         QUEUE.removeFirst();
      }
   }

   @Nullable
   public static ClientCapturePointEvent.Snapshot latestEvent(int pointId) {
      return lastEventByPoint.get(pointId);
   }

   @Nullable
   public static ClientCapturePointEvent.Active poll() {
      long now = System.currentTimeMillis();
      if (active == null) {
         active = QUEUE.pollFirst();
         if (active == null) {
            return null;
         }

         activeStartedMs = now;
      }

      long age = now - activeStartedMs;
      long holdMs = holdMsFor(active.kind());
      if (age >= 220L + holdMs + 280L) {
         active = null;
         return null;
      } else {
         return new ClientCapturePointEvent.Active(active.pointId(), active.kind(), active.factionCode(), age, holdMs);
      }
   }

   public static long minimapEventAgeMs(int pointId) {
      Long at = pointPulseAt.get(pointId);
      return at == null ? -1L : System.currentTimeMillis() - at;
   }

   public static float minimapPulse(int pointId) {
      Long at = pointPulseAt.get(pointId);
      if (at == null) {
         return 0.0F;
      }

      long age = System.currentTimeMillis() - at;
      return age >= 600L ? 0.0F : 1.0F - (float)age / 600.0F;
   }

   private static long holdMsFor(CapturePointEventPacket.Kind kind) {
      return switch (kind) {
         case STARTED -> 900L;
         case CAPTURED_NEW -> 1400L;
         case CAPTURED_RECOVERED -> 1800L;
         case LOST -> 1500L;
      };
   }

   public record Active(int pointId, CapturePointEventPacket.Kind kind, int factionCode, long age, long holdMs) {
   }

   private record Entry(int pointId, CapturePointEventPacket.Kind kind, int factionCode) {
   }

   public record Snapshot(CapturePointEventPacket.Kind kind, int factionCode, long atMs) {
   }
}

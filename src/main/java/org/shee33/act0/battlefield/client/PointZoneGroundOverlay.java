package org.shee33.act0.battlefield.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.shee33.act0.battlefield.core.Polygon2D;
import org.shee33.act0.battlefield.network.BattleHudDto;
import org.shee33.act0.battlefield.network.ControlPointHudDto;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class PointZoneGroundOverlay {
   private static final int BLUE = 5752831;
   private static final int RED = 15164750;
   private static final int GREY = 10397610;
   private static final int CONTEST = 16766826;
   private static final int FILL_ALPHA = 46;
   private static final int RIM_ALPHA = 210;
   private static final int TICK_ALPHA = 110;
   private static final double FOCUS_RANGE = 40.0;
   private static final float GROUND_LIFT = 0.05F;
   private static final float TICK_HEIGHT = 0.8F;
   private static final float FADE_IN_MS = 220.0F;
   private static final float FADE_OUT_MS = 300.0F;
   private static final long CONTEST_PERIOD_MS = 1200L;
   private static int focusId = -1;
   private static float alpha;
   private static long transitionStartMs;
   private static float transitionFrom;
   private static final Map<Integer, PointZoneGroundOverlay.Cached> CACHE = new HashMap<>();

   private PointZoneGroundOverlay() {
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_PARTICLES) {
         Minecraft mc = Minecraft.m_91087_();
         if (mc.f_91074_ != null && !mc.f_91066_.f_92062_) {
            long now = System.currentTimeMillis();
            BattleHudDto hud = ClientBattleHud.hud();
            if (ClientPointZoneHud.isEnabled() && ClientBattleHud.isShown() && hud != null && !hud.points().isEmpty()) {
               double px = mc.f_91074_.m_20185_();
               double pz = mc.f_91074_.m_20189_();
               ControlPointHudDto focused = null;
               double best = Double.MAX_VALUE;

               for (ControlPointHudDto point : hud.points()) {
                  double gap = gapToZone(point, px, pz);
                  if (gap <= 40.0 && gap < best) {
                     best = gap;
                     focused = point;
                  }
               }

               focusId = focused != null ? focused.pointId() : -1;
               float shown = updateAlpha(now);
               if (focused != null && !(shown <= 0.01F)) {
                  PointZoneGroundOverlay.Cached cached = cached(focused);
                  if (cached != null) {
                     int rgb = zoneColor(focused, hud.myFaction());
                     PoseStack pose = event.getPoseStack();
                     BufferSource buffer = mc.m_91269_().m_110104_();
                     draw(pose, buffer, event.getCamera(), focused, cached, rgb, shown, now);
                     buffer.m_109911_();
                  }
               }
            } else {
               focusId = -1;
               updateAlpha(now);
            }
         }
      }
   }

   private static double gapToZone(ControlPointHudDto point, double px, double pz) {
      List<double[]> boundary = point.boundary();
      if (boundary.size() < 3) {
         return Double.MAX_VALUE;
      }

      double minX = Double.MAX_VALUE;
      double maxX = -Double.MAX_VALUE;
      double minZ = Double.MAX_VALUE;
      double maxZ = -Double.MAX_VALUE;

      for (double[] vertex : boundary) {
         minX = Math.min(minX, vertex[0]);
         maxX = Math.max(maxX, vertex[0]);
         minZ = Math.min(minZ, vertex[2]);
         maxZ = Math.max(maxZ, vertex[2]);
      }

      double dx = Math.max(0.0, Math.max(minX - px, px - maxX));
      double dz = Math.max(0.0, Math.max(minZ - pz, pz - maxZ));
      return Math.sqrt(dx * dx + dz * dz);
   }

   private static float updateAlpha(long now) {
      float target = focusId >= 0 ? 1.0F : 0.0F;
      float current = alpha;
      if (Math.abs(target - current) > 1.0E-4F && transitionStartMs == 0L) {
         transitionFrom = current;
         transitionStartMs = now;
      }

      if (transitionStartMs == 0L) {
         alpha = target;
         return alpha;
      }

      boolean fadingIn = target > transitionFrom;
      float duration = fadingIn ? 220.0F : 300.0F;
      float t = Math.min(1.0F, (float)(now - transitionStartMs) / duration);
      float eased = 1.0F - (float)Math.pow(1.0F - t, 3.0);
      alpha = transitionFrom + (target - transitionFrom) * eased;
      if (t >= 1.0F) {
         alpha = target;
         transitionStartMs = 0L;
         transitionFrom = target;
      }

      return alpha;
   }

   private static PointZoneGroundOverlay.Cached cached(ControlPointHudDto point) {
      PointZoneGroundOverlay.Cached existing = CACHE.get(point.pointId());
      if (existing != null && existing.source() == point) {
         return existing;
      }

      List<double[]> xz = new ArrayList<>(point.boundary().size());

      for (double[] vertex : point.boundary()) {
         xz.add(new double[]{vertex[0], vertex[2]});
      }

      Polygon2D polygon = Polygon2D.of(xz);
      if (polygon == null) {
         return null;
      }

      PointZoneGroundOverlay.Cached fresh = new PointZoneGroundOverlay.Cached(point, polygon.triangulate());
      CACHE.put(point.pointId(), fresh);
      return fresh;
   }

   private static int zoneColor(ControlPointHudDto point, int myFaction) {
      return point.pressure() != 0 ? 16766826 : factionColor(point.owner(), myFaction);
   }

   private static int factionColor(int faction, int mine) {
      if (faction == 0) {
         return 10397610;
      } else if (mine != 0) {
         return faction == mine ? 5752831 : 15164750;
      } else {
         return faction == 1 ? 5752831 : 15164750;
      }
   }

   private static void draw(
      PoseStack pose, BufferSource buffer, Camera camera, ControlPointHudDto point, PointZoneGroundOverlay.Cached cached, int rgb, float visibility, long now
   ) {
      Vec3 cam = camera.m_90583_();
      pose.m_85836_();
      pose.m_85837_(-cam.f_82479_, -cam.f_82480_, -cam.f_82481_);
      Matrix4f matrix = pose.m_85850_().m_252922_();
      pose.m_85849_();
      int cr = rgb >> 16 & 0xFF;
      int cg = rgb >> 8 & 0xFF;
      int cb = rgb & 0xFF;
      int fillAlpha = Math.round(46.0F * visibility);
      int rimAlpha = Math.round(rimAlpha(point, now) * visibility);
      int tickAlpha = Math.round(110.0F * visibility);
      List<double[]> boundary = point.boundary();
      VertexConsumer fill = buffer.m_6299_(BattlefieldDeployWorldOverlay.PointZoneFill.TYPE);

      for (int index : cached.triangles()) {
         double[] vertex = boundary.get(index);
         fill.m_252986_(matrix, (float)vertex[0], (float)vertex[1] + 0.05F, (float)vertex[2]).m_6122_(cr, cg, cb, fillAlpha).m_5752_();
      }

      VertexConsumer line = buffer.m_6299_(RenderType.f_110371_);
      int n = boundary.size();

      for (int i = 0; i < n; i++) {
         double[] a = boundary.get(i);
         double[] b = boundary.get((i + 1) % n);
         drawLine(line, matrix, a[0], a[1] + 0.05F, a[2], b[0], b[1] + 0.05F, b[2], cr, cg, cb, rimAlpha);
         drawLine(line, matrix, a[0], a[1] + 0.05F, a[2], a[0], a[1] + 0.05F + 0.8F, a[2], cr, cg, cb, tickAlpha);
      }
   }

   private static float rimAlpha(ControlPointHudDto point, long now) {
      if (point.pressure() == 0) {
         return 210.0F;
      }

      float phase = (float)(now % 1200L) / 1200.0F;
      return 210.0F * (0.7F + 0.3F * (float)Math.sin(phase * Math.PI * 2.0));
   }

   private static void drawLine(
      VertexConsumer consumer, Matrix4f matrix, double x1, double y1, double z1, double x2, double y2, double z2, int r, int g, int b, int a
   ) {
      consumer.m_252986_(matrix, (float)x1, (float)y1, (float)z1).m_6122_(r, g, b, a).m_5601_(0.0F, 1.0F, 0.0F).m_5752_();
      consumer.m_252986_(matrix, (float)x2, (float)y2, (float)z2).m_6122_(r, g, b, a).m_5601_(0.0F, 1.0F, 0.0F).m_5752_();
   }

   static void reset() {
      focusId = -1;
      alpha = 0.0F;
      transitionFrom = 0.0F;
      transitionStartMs = 0L;
      CACHE.clear();
   }

   private record Cached(ControlPointHudDto source, int[] triangles) {
   }
}

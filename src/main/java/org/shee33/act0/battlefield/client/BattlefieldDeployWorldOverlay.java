package org.shee33.act0.battlefield.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.shee33.act0.battlefield.core.Polygon2D;
import org.shee33.act0.battlefield.network.DeployActionPacket;
import org.shee33.act0.battlefield.network.DeployPointDto;
import org.shee33.act0.battlefield.network.DeploySquadMateDto;
import org.shee33.act0.battlefield.network.DeployStatusDto;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class BattlefieldDeployWorldOverlay {
   private static final int BLUE = -11024385;
   private static final int RED = -1612466;
   private static final int GREY = -6379606;
   private static final int GREEN = -6422627;
   private static final int WHITE = -1510152;
   private static final int LIGHT = 15728880;
   private static final int AREA_FLOOR_RGB = -1522838;
   private static final int AREA_WALL_RGB = -860429313;
   private static final int ZONE_FILL_ALPHA = 46;
   private static final int ZONE_RIM_ALPHA = 210;
   private static final double ZONE_GROUND_LIFT = 0.03;
   private static final ResourceLocation POINT_FRIENDLY = texture("capturepoint/allies.png");
   private static final ResourceLocation POINT_ENEMY = texture("capturepoint/axis.png");
   private static final ResourceLocation POINT_NEUTRAL = texture("misc/capturepoint.png");
   private static final double MARKER_CULL_DISTANCE = 600.0;
   private static final float MARKER_ICON_LOCAL_Y = -24.0F;
   private static final float MARKER_LABEL_LOCAL_Y = -12.0F;
   private static final List<BattlefieldDeployWorldOverlay.DeployClickTarget> TARGETS = new ArrayList<>();
   private static Matrix4f projectionMatrix;
   private static Vec3 cameraPos = Vec3.ZERO;
   private static Vec3 cameraLook = new Vec3(0.0, 0.0, 1.0);
   private static Vec3 cameraRight = new Vec3(1.0, 0.0, 0.0);
   private static Vec3 cameraUp = new Vec3(0.0, 1.0, 0.0);
   private static BattlefieldDeployWorldOverlay.DeployClickTarget hoveredTarget;

   private BattlefieldDeployWorldOverlay() {
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_PARTICLES) {
         DeployStatusDto status = ClientDeployStatus.status();
         if (status != null && status.active()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && !mc.options.hideGui) {
               captureProjection(event);
               TARGETS.clear();
               PoseStack pose = event.getPoseStack();
               Camera camera = event.getCamera();
               Font font = mc.font;
               BufferSource buffer = mc.renderBuffers().bufferSource();
               if (status.canBase()) {
                  addAndRender(
                     pose,
                     buffer,
                     font,
                     camera,
                     status,
                     status.baseX(),
                     status.baseY(),
                     status.baseZ(),
                     "H",
                     "基地",
                     true,
                     -11024385,
                     DeployActionPacket.DeployKind.BASE,
                     "",
                     null
                  );
               }

               if (status.canSquad() && status.squadMates().isEmpty()) {
                  addAndRender(
                     pose,
                     buffer,
                     font,
                     camera,
                     status,
                     status.squadX(),
                     status.squadY(),
                     status.squadZ(),
                     "S",
                     "小队",
                     true,
                     -11024385,
                     DeployActionPacket.DeployKind.SQUAD,
                     "",
                     null
                  );
               }

               for (DeploySquadMateDto mate : status.squadMates()) {
                  addAndRender(
                     pose,
                     buffer,
                     font,
                     camera,
                     status,
                     mate.x(),
                     mate.y(),
                     mate.z(),
                     "◆",
                     mate.name(),
                     mate.deployable(),
                     mate.deployable() ? -11024385 : -1612466,
                     DeployActionPacket.DeployKind.SQUAD,
                     mate.id(),
                     null
                  );
               }

               drawPointZones(pose, buffer, camera, status);

               for (DeployPointDto point : status.points()) {
                  String label = point.name() != null && !point.name().isBlank() ? point.name().substring(0, 1) : "?";
                  int color = point.owner() == 0 ? -6379606 : (point.deployable() ? -11024385 : -1612466);
                  addAndRender(
                     pose,
                     buffer,
                     font,
                     camera,
                     status,
                     point.x(),
                     point.y(),
                     point.z(),
                     label,
                     point.name(),
                     point.deployable(),
                     color,
                     DeployActionPacket.DeployKind.POINT,
                     point.id(),
                     pointTexture(point)
                  );
               }

               if (status.hasArea()) {
                  if (status.areaBoundary().size() >= 3) {
                     drawAreaPolygon(pose, buffer, camera, status.areaBoundary(), status.areaMinY());
                  } else {
                     drawAreaBox(
                        pose,
                        buffer,
                        camera,
                        status.areaMinX(),
                        status.areaMinY(),
                        status.areaMinZ(),
                        status.areaMaxX(),
                        status.areaMaxY(),
                        status.areaMaxZ(),
                        -1522838,
                        -860429313
                     );
                  }

                  renderAreaLabel(pose, font, buffer, camera, status.areaMinX(), status.areaMaxY(), status.areaMinZ(), status.areaExplicit());
               }

               buffer.endBatch();
            } else {
               TARGETS.clear();
            }
         } else {
            TARGETS.clear();
         }
      }
   }

   public static List<BattlefieldDeployWorldOverlay.DeployClickTarget> targets() {
      return List.copyOf(TARGETS);
   }

   public static BattlefieldDeployWorldOverlay.DeployClickTarget hoveredTarget() {
      return hoveredTarget;
   }

   public static void updateHover(double mouseX, double mouseY) {
      hoveredTarget = null;
      double best = Double.MAX_VALUE;

      for (BattlefieldDeployWorldOverlay.DeployClickTarget target : TARGETS) {
         double dx = mouseX - target.x();
         double dy = mouseY - target.y();
         double dist = dx * dx + dy * dy;
         if (dist <= target.radius() * target.radius() && dist < best) {
            best = dist;
            hoveredTarget = target;
         }
      }
   }

   private static void addAndRender(
      PoseStack pose,
      BufferSource buffer,
      Font font,
      Camera camera,
      DeployStatusDto status,
      double x,
      double y,
      double z,
      String icon,
      String name,
      boolean deployable,
      int color,
      DeployActionPacket.DeployKind kind,
      String targetId,
      ResourceLocation iconTexture
   ) {
      Vec3 pos = new Vec3(x, y, z);
      double dist = pos.distanceTo(camera.getPosition());
      if (!(dist > 600.0)) {
         float localY = iconTexture != null ? -24.0F : -12.0F;
         Vec3 hotspot = pos.add(cameraUp.scale(-localY * markerScale(dist)));
         BattlefieldDeployWorldOverlay.ScreenProjection projected = projectToScreen(Minecraft.getInstance(), hotspot);
         boolean selected = status.selectedKind().equals(kind.id()) && (targetId == null || targetId.isBlank() || targetId.equals(status.selectedTarget()));
         boolean hovered = hoveredTarget != null && hoveredTarget.kind() == kind && safeId(hoveredTarget.targetId()).equals(safeId(targetId));
         if (projected != null && deployable) {
            TARGETS.add(
               new BattlefieldDeployWorldOverlay.DeployClickTarget(
                  projected.x(), projected.y(), !selected && !hovered ? 18.0 : 24.0, kind, targetId, safe(name), deployable
               )
            );
         }

         renderMarker(pose, buffer, font, camera, pos, icon, name, deployable, selected, hovered, color, iconTexture);
      }
   }

   private static float markerScale(double dist) {
      return (float)Mth.clamp(dist * 0.0018, 0.035, 0.115);
   }

   private static void renderMarker(
      PoseStack pose,
      MultiBufferSource buffer,
      Font font,
      Camera camera,
      Vec3 pos,
      String icon,
      String name,
      boolean deployable,
      boolean selected,
      boolean hovered,
      int color,
      ResourceLocation iconTexture
   ) {
      Vec3 cam = camera.getPosition();
      double dx = pos.x - cam.x;
      double dy = pos.y - cam.y;
      double dz = pos.z - cam.z;
      double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
      float scale = markerScale(dist);
      int main = selected ? -6422627 : (hovered && deployable ? -1510152 : color);
      String line1 = !selected && !hovered ? safe(icon) : "◆ " + safe(name);
      String line2 = deployable ? (selected ? "已选择" : (hovered ? "点击确认" : Math.round(dist) + "m")) : "不可部署";
      pose.pushPose();
      pose.translate(dx, dy, dz);
      pose.mulPose(camera.rotation());
      pose.scale(-scale, -scale, scale);
      Matrix4f mat = pose.last().pose();
      if (iconTexture != null) {
         drawIcon(mat, buffer, iconTexture, -8.0F, -32.0F, 16.0F, 16.0F, 220);
      }

      drawCentered(font, line1, 0, -16, main, mat, buffer, 1996488704);
      drawCentered(font, line2, 0, -4, deployable ? -1510152 : -6379606, mat, buffer, 1711276032);
      if (selected || hovered) {
         drawCentered(font, "▔▔▔", 0, 8, -6422627, mat, buffer, 0);
      }

      pose.popPose();
   }

   private static void drawCentered(Font font, String text, int x, int y, int color, Matrix4f matrix, MultiBufferSource buffer, int bg) {
      float px = x - font.width(text) / 2.0F;
      font.drawInBatch(text, px, y, color, false, matrix, buffer, DisplayMode.SEE_THROUGH, bg, 15728880);
   }

   private static void drawIcon(Matrix4f matrix, MultiBufferSource buffer, ResourceLocation iconTexture, float x, float y, float w, float h, int alpha) {
      VertexConsumer vc = buffer.getBuffer(RenderType.text(iconTexture));
      int a = Math.max(0, Math.min(255, alpha));
      vc.vertex(matrix, x, y + h, 0.0F).color(255, 255, 255, a).uv(0.0F, 1.0F).uv2(15728880).endVertex();
      vc.vertex(matrix, x + w, y + h, 0.0F).color(255, 255, 255, a).uv(1.0F, 1.0F).uv2(15728880).endVertex();
      vc.vertex(matrix, x + w, y, 0.0F).color(255, 255, 255, a).uv(1.0F, 0.0F).uv2(15728880).endVertex();
      vc.vertex(matrix, x, y, 0.0F).color(255, 255, 255, a).uv(0.0F, 0.0F).uv2(15728880).endVertex();
   }

   private static ResourceLocation pointTexture(DeployPointDto point) {
      if (point.owner() == 0) {
         return POINT_NEUTRAL;
      } else {
         return point.deployable() ? POINT_FRIENDLY : POINT_ENEMY;
      }
   }

   private static ResourceLocation texture(String path) {
      return new ResourceLocation("act0_battlefield", "textures/gui/hud/" + path);
   }

   private static String safe(String text) {
      return text != null && !text.isBlank() ? text : "?";
   }

   private static String safeId(String text) {
      return text == null ? "" : text;
   }

   private static void captureProjection(RenderLevelStageEvent event) {
      Camera camera = event.getCamera();
      projectionMatrix = new Matrix4f(event.getProjectionMatrix());
      cameraPos = camera.getPosition();
      cameraLook = toVec3(camera.getLookVector()).normalize();
      cameraRight = toVec3(camera.getLeftVector()).scale(-1.0).normalize();
      cameraUp = toVec3(camera.getUpVector()).normalize();
   }

   private static Vec3 toVec3(Vector3f value) {
      return new Vec3(value.x(), value.y(), value.z());
   }

   private static BattlefieldDeployWorldOverlay.ScreenProjection projectToScreen(Minecraft mc, Vec3 pos) {
      if (mc.player != null && projectionMatrix != null) {
         Vec3 to = pos.subtract(cameraPos);
         double forward = to.dot(cameraLook);
         if (forward <= 0.01) {
            return null;
         }

         float cameraX = (float)to.dot(cameraRight);
         float cameraY = (float)to.dot(cameraUp);
         float cameraZ = (float)(-forward);
         Vector4f clip = new Vector4f(cameraX, cameraY, cameraZ, 1.0F).mul(projectionMatrix);
         if (Math.abs(clip.w()) <= 1.0E-6F) {
            return null;
         }

         double ndcX = clip.x() / clip.w();
         double ndcY = clip.y() / clip.w();
         double screenX = mc.getWindow().getGuiScaledWidth() * 0.5 * (1.0 + ndcX);
         double screenY = mc.getWindow().getGuiScaledHeight() * 0.5 * (1.0 - ndcY);
         return !(screenX < -80.0) && !(screenY < -80.0) && !(screenX > mc.getWindow().getGuiScaledWidth() + 80) && !(screenY > mc.getWindow().getGuiScaledHeight() + 80)
            ? new BattlefieldDeployWorldOverlay.ScreenProjection(screenX, screenY)
            : null;
      } else {
         return null;
      }
   }

   private static void drawAreaBox(
      PoseStack pose,
      BufferSource buffer,
      Camera camera,
      double minX,
      double minY,
      double minZ,
      double maxX,
      double maxY,
      double maxZ,
      int floorColor,
      int wallColor
   ) {
      Vec3 cam = camera.getPosition();
      pose.pushPose();
      pose.translate(-cam.x, -cam.y, -cam.z);
      Matrix4f matrix = pose.last().pose();
      pose.popPose();
      VertexConsumer consumer = buffer.getBuffer(RenderType.LINES);
      drawLine(consumer, matrix, minX, minY, minZ, maxX, minY, minZ, floorColor);
      drawLine(consumer, matrix, maxX, minY, minZ, maxX, minY, maxZ, floorColor);
      drawLine(consumer, matrix, maxX, minY, maxZ, minX, minY, maxZ, floorColor);
      drawLine(consumer, matrix, minX, minY, maxZ, minX, minY, minZ, floorColor);
      drawLine(consumer, matrix, minX, maxY, minZ, maxX, maxY, minZ, wallColor);
      drawLine(consumer, matrix, maxX, maxY, minZ, maxX, maxY, maxZ, wallColor);
      drawLine(consumer, matrix, maxX, maxY, maxZ, minX, maxY, maxZ, wallColor);
      drawLine(consumer, matrix, minX, maxY, maxZ, minX, maxY, minZ, wallColor);
      drawLine(consumer, matrix, minX, minY, minZ, minX, maxY, minZ, wallColor);
      drawLine(consumer, matrix, maxX, minY, minZ, maxX, maxY, minZ, wallColor);
      drawLine(consumer, matrix, maxX, minY, maxZ, maxX, maxY, maxZ, wallColor);
      drawLine(consumer, matrix, minX, minY, maxZ, minX, maxY, maxZ, wallColor);
   }

   private static void drawAreaPolygon(PoseStack pose, BufferSource buffer, Camera camera, List<double[]> boundary, double groundY) {
      Polygon2D poly = Polygon2D.of(boundary);
      if (poly != null) {
         Vec3 cam = camera.getPosition();
         pose.pushPose();
         pose.translate(-cam.x, -cam.y, -cam.z);
         Matrix4f matrix = pose.last().pose();
         pose.popPose();
         int rgb = 15254378;
         int cr = rgb >> 16 & 0xFF;
         int cg = rgb >> 8 & 0xFF;
         int cb = rgb & 0xFF;
         VertexConsumer fill = buffer.getBuffer(BattlefieldDeployWorldOverlay.PointZoneFill.TYPE);
         int[] tris = poly.triangulate();

         for (int idx : tris) {
            fill.vertex(matrix, (float)poly.x(idx), (float)groundY, (float)poly.z(idx)).color(cr, cg, cb, 46).endVertex();
         }

         VertexConsumer line = buffer.getBuffer(RenderType.LINES);
         int rimArgb = -759766017;
         int n = poly.size();

         for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            drawLine(line, matrix, poly.x(i), groundY, poly.z(i), poly.x(j), groundY, poly.z(j), rimArgb);
         }
      }
   }

   private static void drawLine(VertexConsumer consumer, Matrix4f matrix, double x1, double y1, double z1, double x2, double y2, double z2, int argb) {
      float a = (argb >>> 24 & 0xFF) / 255.0F;
      float r = (argb >>> 16 & 0xFF) / 255.0F;
      float g = (argb >>> 8 & 0xFF) / 255.0F;
      float b = (argb & 0xFF) / 255.0F;
      consumer.vertex(matrix, (float)x1, (float)y1, (float)z1).color(r, g, b, a).normal(0.0F, 1.0F, 0.0F).endVertex();
      consumer.vertex(matrix, (float)x2, (float)y2, (float)z2).color(r, g, b, a).normal(0.0F, 1.0F, 0.0F).endVertex();
   }

   private static void renderAreaLabel(PoseStack pose, Font font, BufferSource buffer, Camera camera, double x, double y, double z, boolean explicit) {
      Vec3 cam = camera.getPosition();
      double dx = x - cam.x;
      double dy = y - cam.y;
      double dz = z - cam.z;
      double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (!(dist > 800.0)) {
         float scale = (float)Mth.clamp(dist * 0.002, 0.05, 0.15);
         String label = explicit ? "战斗区域" : "战斗区域 (推导)";
         int color = explicit ? -6422627 : -11398;
         pose.pushPose();
         pose.translate(dx, dy, dz);
         pose.mulPose(camera.rotation());
         pose.scale(-scale, -scale, scale);
         Matrix4f matrix = pose.last().pose();
         font.drawInBatch(label, -font.width(label) / 2.0F, 0.0F, color, false, matrix, buffer, DisplayMode.SEE_THROUGH, -2013265920, 15728880);
         pose.popPose();
      }
   }

   private static void drawPointZones(PoseStack pose, BufferSource buffer, Camera camera, DeployStatusDto status) {
      Vec3 cam = camera.getPosition();
      VertexConsumer fill = buffer.getBuffer(BattlefieldDeployWorldOverlay.PointZoneFill.TYPE);
      VertexConsumer line = buffer.getBuffer(RenderType.LINES);

      for (DeployPointDto point : status.points()) {
         List<double[]> boundary = point.boundary();
         if (boundary.size() >= 3) {
            Polygon2D poly = Polygon2D.of(boundary);
            if (poly != null) {
               int rgb = point.owner() == 0 ? 10397610 : (point.deployable() ? 5752831 : 15164750);
               int cr = rgb >> 16 & 0xFF;
               int cg = rgb >> 8 & 0xFF;
               int cb = rgb & 0xFF;
               pose.pushPose();
               pose.translate(point.x() - cam.x, point.y() + 0.03 - cam.y, point.z() - cam.z);
               Matrix4f matrix = pose.last().pose();
               int[] tris = poly.triangulate();

               for (int i = 0; i < tris.length; i++) {
                  double[] v = boundary.get(tris[i]);
                  fill.vertex(matrix, (float)(v[0] - point.x()), 0.0F, (float)(v[1] - point.z())).color(cr, cg, cb, 46).endVertex();
               }

               int n = boundary.size();

               for (int i = 0; i < n; i++) {
                  double[] a = boundary.get(i);
                  double[] b = boundary.get((i + 1) % n);
                  line.vertex(matrix, (float)(a[0] - point.x()), 0.0F, (float)(a[1] - point.z()))
                     .color(cr, cg, cb, 210)
                     .normal(0.0F, 1.0F, 0.0F)
                     .endVertex();
                  line.vertex(matrix, (float)(b[0] - point.x()), 0.0F, (float)(b[1] - point.z()))
                     .color(cr, cg, cb, 210)
                     .normal(0.0F, 1.0F, 0.0F)
                     .endVertex();
               }

               pose.popPose();
            }
         }
      }
   }

   public record DeployClickTarget(double x, double y, double radius, DeployActionPacket.DeployKind kind, String targetId, String label, boolean deployable) {
   }

   static final class PointZoneFill extends RenderType {
      static final RenderType TYPE = RenderType.create(
         "act0_battlefield:point_zone_fill",
         DefaultVertexFormat.POSITION_COLOR,
         Mode.TRIANGLES,
         1536,
         false,
         false,
         CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).createCompositeState(false)
      );

      private PointZoneFill() {
         super("", DefaultVertexFormat.POSITION_COLOR, Mode.TRIANGLES, 0, false, false, () -> {}, () -> {});
         throw new AssertionError();
      }
   }

   private record ScreenProjection(double x, double y) {
   }
}

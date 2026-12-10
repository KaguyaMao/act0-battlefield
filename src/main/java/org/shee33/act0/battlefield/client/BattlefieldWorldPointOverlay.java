package org.shee33.act0.battlefield.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.shee33.act0.battlefield.network.BattleHudDto;
import org.shee33.act0.battlefield.network.ControlPointHudDto;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class BattlefieldWorldPointOverlay {
   private static final int BLUE = -11024385;
   private static final int RED = -1612466;
   private static final int GREY = -6379606;
   private static final int WHITE = -1510152;
   private static final int TEXT_DIM = -5194043;
   private static final int LIGHT = 15728880;
   private static final ResourceLocation POINT_FRIENDLY = texture("capturepoint/allies.png");
   private static final ResourceLocation POINT_ENEMY = texture("capturepoint/axis.png");
   private static final ResourceLocation POINT_NEUTRAL = texture("misc/capturepoint.png");
   private static final ResourceLocation POINT_OVERRUN = texture("misc/capturepoint_overrun.png");

   private BattlefieldWorldPointOverlay() {
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_PARTICLES) {
         BattleHudDto hud = ClientBattleHud.hud();
         if (ClientBattleHud.isShown() && hud != null && !hud.points().isEmpty()) {
            Minecraft mc = Minecraft.m_91087_();
            if (mc.f_91074_ != null && !mc.f_91066_.f_92062_) {
               PoseStack pose = event.getPoseStack();
               Camera camera = event.getCamera();
               Vec3 cam = camera.m_90583_();
               Font font = mc.f_91062_;
               BufferSource buffer = mc.m_91269_().m_110104_();

               for (ControlPointHudDto point : hud.points()) {
                  double dx = point.x() - cam.f_82479_;
                  double dy = point.y() - cam.f_82480_;
                  double dz = point.z() - cam.f_82481_;
                  double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                  if (!(dist > point.markerDistance())) {
                     renderPoint(pose, buffer, font, camera, point, hud.myFaction(), dx, dy, dz, dist);
                  }
               }

               buffer.m_109911_();
            }
         }
      }
   }

   private static void renderPoint(
      PoseStack pose,
      MultiBufferSource buffer,
      Font font,
      Camera camera,
      ControlPointHudDto point,
      int myFaction,
      double dx,
      double dy,
      double dz,
      double distance
   ) {
      int ownerColor = factionColor(point.owner(), myFaction);
      int pressureColor = factionColor(point.pressure(), myFaction);
      int mainColor = point.pressure() != 0 ? pressureColor : ownerColor;
      String name = point.name();
      if (name.length() > 1) {
         name = name.substring(0, 1);
      }

      String line2 = (int)Math.round(distance) + "m";
      String line3 = progressText(point.progress(), point.pressure() != 0);
      float scale = (float)(Math.max(0.03, Math.min(0.095, distance * 0.00165)) * point.markerScale());
      pose.m_85836_();
      pose.m_85837_(dx, dy, dz);
      pose.m_252781_(camera.m_253121_());
      pose.m_85841_(-scale, -scale, scale);
      Matrix4f mat = pose.m_85850_().m_252922_();
      drawIcon(mat, buffer, pointTexture(point, myFaction), -8.0F, -24.0F, 16.0F, 16.0F, 220);
      drawCentered(font, name, 0, -19, -1510152, mat, buffer, 1711276032);
      drawCentered(font, line2, 0, -6, -5194043, mat, buffer, 1140850688);
      if (point.progress() > 0 && point.pressure() != 0) {
         drawCentered(font, line3, 0, 5, mainColor, mat, buffer, 1140850688);
      }

      pose.m_85849_();
   }

   private static void drawCentered(Font font, String text, int x, int y, int color, Matrix4f matrix, MultiBufferSource buffer, int bg) {
      float px = x - font.m_92895_(text) / 2.0F;
      font.m_271703_(text, px, y, color, false, matrix, buffer, DisplayMode.SEE_THROUGH, bg, 15728880);
   }

   private static void drawIcon(Matrix4f matrix, MultiBufferSource buffer, ResourceLocation texture, float x, float y, float w, float h, int alpha) {
      VertexConsumer vc = buffer.m_6299_(RenderType.m_110497_(texture));
      int a = Math.max(0, Math.min(255, alpha));
      vc.m_252986_(matrix, x, y + h, 0.0F).m_6122_(255, 255, 255, a).m_7421_(0.0F, 1.0F).m_85969_(15728880).m_5752_();
      vc.m_252986_(matrix, x + w, y + h, 0.0F).m_6122_(255, 255, 255, a).m_7421_(1.0F, 1.0F).m_85969_(15728880).m_5752_();
      vc.m_252986_(matrix, x + w, y, 0.0F).m_6122_(255, 255, 255, a).m_7421_(1.0F, 0.0F).m_85969_(15728880).m_5752_();
      vc.m_252986_(matrix, x, y, 0.0F).m_6122_(255, 255, 255, a).m_7421_(0.0F, 0.0F).m_85969_(15728880).m_5752_();
   }

   private static String progressText(int progress, boolean active) {
      int bars = Math.max(0, Math.min(8, Math.round(progress / 12.5F)));
      StringBuilder sb = new StringBuilder(active ? "占领 " : "");

      for (int i = 0; i < 8; i++) {
         sb.append((char)(i < bars ? '▰' : '▱'));
      }

      return sb.toString();
   }

   private static int factionColor(int faction, int mine) {
      if (faction == 0) {
         return -6379606;
      } else if (mine != 0) {
         return faction == mine ? -11024385 : -1612466;
      } else {
         return faction == 1 ? -11024385 : -1612466;
      }
   }

   private static ResourceLocation pointTexture(ControlPointHudDto point, int mine) {
      if (point.owner() == 0) {
         return point.pressure() == 0 ? POINT_NEUTRAL : POINT_OVERRUN;
      } else {
         return factionColor(point.owner(), mine) == -11024385 ? POINT_FRIENDLY : POINT_ENEMY;
      }
   }

   private static ResourceLocation texture(String path) {
      return new ResourceLocation("act0_battlefield", "textures/gui/hud/" + path);
   }
}

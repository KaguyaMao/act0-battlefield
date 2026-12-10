package org.shee33.act0.battlefield.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.shee33.act0.battlefield.deployable.DeployableKind;
import org.shee33.act0.battlefield.network.DeployableDto;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class DeployableGroundOverlay {
   private static final int SEGMENTS = 64;
   private static final double RIM_WIDTH = 0.12;
   private static final double GROUND_LIFT = 0.02;
   private static final int FADE_TICKS = 40;
   private static final int FILL_ALPHA = 54;
   private static final int RIM_ALPHA = 132;
   private static final int AMMO_RGB = 15254378;
   private static final int MEDIC_RGB = 9427360;
   private static final double MAX_RENDER_DISTANCE = 96.0;
   private static final double MILLIS_PER_TICK = 50.0;
   private static List<DeployableDto> lastSnapshot;
   private static long lastSnapshotMillis;

   private DeployableGroundOverlay() {
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_PARTICLES) {
         List<DeployableDto> deployables = ClientDeployables.get();
         if (!deployables.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && !mc.options.hideGui) {
               double sinceSnapshot = trackSnapshot(deployables);
               Vec3 cam = event.getCamera().getPosition();
               PoseStack pose = event.getPoseStack();
               BufferSource buffer = mc.renderBuffers().bufferSource();
               VertexConsumer consumer = buffer.getBuffer(DeployableGroundOverlay.GroundDisc.TYPE);

               for (DeployableDto deployable : deployables) {
                  double dx = deployable.x() - cam.x;
                  double dy = deployable.y() - cam.y;
                  double dz = deployable.z() - cam.z;
                  if (!(dx * dx + dy * dy + dz * dz > 9216.0)) {
                     float fade = fadeFactor(deployable.remainingTicks(), sinceSnapshot);
                     if (!(fade <= 0.0F)) {
                        int rgb = DeployableKind.byId(deployable.kind()) == DeployableKind.MEDIC ? 9427360 : 15254378;
                        pose.pushPose();
                        pose.translate(dx, dy + 0.02, dz);
                        drawDisc(consumer, pose.last().pose(), rgb, fade);
                        pose.popPose();
                     }
                  }
               }

               buffer.endBatch(DeployableGroundOverlay.GroundDisc.TYPE);
            }
         }
      }
   }

   private static void drawDisc(VertexConsumer consumer, Matrix4f matrix, int rgb, float fade) {
      double outer = 3.0;
      double inner = Math.max(0.0, outer - 0.12);
      int fillAlpha = scaledAlpha(54, fade);
      int rimAlpha = scaledAlpha(132, fade);
      double step = 0.09817477042468103;

      for (int i = 0; i < 64; i++) {
         double a0 = i * step;
         double a1 = (i + 1) * step;
         double c0 = Math.cos(a0);
         double s0 = Math.sin(a0);
         double c1 = Math.cos(a1);
         double s1 = Math.sin(a1);
         if (inner > 0.0) {
            vertex(consumer, matrix, 0.0, 0.0, rgb, fillAlpha);
            vertex(consumer, matrix, c0 * inner, s0 * inner, rgb, fillAlpha);
            vertex(consumer, matrix, c1 * inner, s1 * inner, rgb, fillAlpha);
         }

         vertex(consumer, matrix, c0 * inner, s0 * inner, rgb, rimAlpha);
         vertex(consumer, matrix, c0 * outer, s0 * outer, rgb, rimAlpha);
         vertex(consumer, matrix, c1 * outer, s1 * outer, rgb, rimAlpha);
         vertex(consumer, matrix, c0 * inner, s0 * inner, rgb, rimAlpha);
         vertex(consumer, matrix, c1 * outer, s1 * outer, rgb, rimAlpha);
         vertex(consumer, matrix, c1 * inner, s1 * inner, rgb, rimAlpha);
      }
   }

   private static void vertex(VertexConsumer consumer, Matrix4f matrix, double x, double z, int rgb, int alpha) {
      consumer.vertex(matrix, (float)x, 0.0F, (float)z).color(rgb >>> 16 & 0xFF, rgb >>> 8 & 0xFF, rgb & 0xFF, alpha).endVertex();
   }

   private static int scaledAlpha(int base, float fade) {
      int alpha = Math.round(base * fade);
      return Math.max(0, Math.min(255, alpha));
   }

   private static float fadeFactor(int remainingTicks, double sinceSnapshotTicks) {
      double left = remainingTicks - sinceSnapshotTicks;
      return left <= 0.0 ? 0.0F : (float)Math.min(1.0, left / 40.0);
   }

   private static double trackSnapshot(List<DeployableDto> snapshot) {
      long now = System.currentTimeMillis();
      if (snapshot != lastSnapshot) {
         lastSnapshot = snapshot;
         lastSnapshotMillis = now;
         return 0.0;
      } else {
         return Math.max(0.0, (now - lastSnapshotMillis) / 50.0);
      }
   }

   private static final class GroundDisc extends RenderType {
      private static final int BUFFER_BYTES = 9216;
      private static final RenderType TYPE = RenderType.create(
         "act0_battlefield:deployable_ground_disc",
         DefaultVertexFormat.POSITION_COLOR,
         Mode.TRIANGLES,
         9216,
         false,
         false,
         CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).createCompositeState(false)
      );

      private GroundDisc() {
         super("", DefaultVertexFormat.POSITION_COLOR, Mode.TRIANGLES, 0, false, false, () -> {}, () -> {});
         throw new AssertionError();
      }
   }
}

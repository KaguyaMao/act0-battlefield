package org.shee33.act0.battlefield.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class DeployPanCameraHandler {
   private DeployPanCameraHandler() {
   }

   @SubscribeEvent
   public static void onComputeCameraAngles(ComputeCameraAngles event) {
      if (ClientDeployPan.isActive()) {
         Player player = Minecraft.getInstance().player;
         if (player != null) {
            ClientDeployPan.Pose pose = ClientDeployPan.currentPose();
            event.getCamera().setPosition(pose.x(), pose.y() + player.getEyeHeight(), pose.z());
            event.setYaw(pose.yaw());
            event.setPitch(pose.pitch());
         }
      }
   }
}

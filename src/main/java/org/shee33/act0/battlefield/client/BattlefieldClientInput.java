package org.shee33.act0.battlefield.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.lwjgl.glfw.GLFW;
import org.shee33.act0.battlefield.network.ActionPacket;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.DownedActionPacket;
import org.shee33.act0.battlefield.network.MarkPingPacket;
import org.shee33.act0.battlefield.network.ReviveHeartbeatPacket;
import org.shee33.act0.battlefield.network.SpotEnemyPacket;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class BattlefieldClientInput {
   private static final int REVIVE_HEARTBEAT_INTERVAL_TICKS = 4;
   private static long spaceHeldMs;
   private static int lastReviveTargetId = -1;
   private static int reviveHeartbeatCooldown;
   private static final double PING_FALLBACK_REACH = 64.0;

   private BattlefieldClientInput() {
   }

   private static void sendPing(Minecraft mc) {
      if (mc.player != null) {
         double x;
         double z;
         if (mc.hitResult != null && mc.hitResult.getType() != Type.MISS) {
            x = mc.hitResult.getLocation().x;
            z = mc.hitResult.getLocation().z;
         } else {
            Vec3 look = mc.player.getLookAngle();
            x = mc.player.getX() + look.x * 64.0;
            z = mc.player.getZ() + look.z * 64.0;
         }

         BattlefieldNetwork.CHANNEL.sendToServer(new MarkPingPacket(x, z));
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.screen == null) {
            while (BattlefieldKeyMappings.OPEN_MENU.consumeClick()) {
               BattlefieldNetwork.CHANNEL.sendToServer(new ActionPacket(ActionPacket.Action.OPEN));
            }

            while (BattlefieldKeyMappings.SPOT_ENEMY.consumeClick()) {
               if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player) {
                  BattlefieldNetwork.CHANNEL.sendToServer(new SpotEnemyPacket(hit.getEntity().getId()));
               }
            }

            while (BattlefieldKeyMappings.MARK_PING.consumeClick()) {
               sendPing(mc);
            }

            if (BattlefieldKeyMappings.REVIVE.isDown()
               && mc.hitResult instanceof EntityHitResult reviveHit
               && reviveHit.getEntity() instanceof Player targetPlayer
               && targetPlayer != mc.player) {
               int targetId = reviveHit.getEntity().getId();
               if (targetId == lastReviveTargetId && reviveHeartbeatCooldown > 0) {
                  reviveHeartbeatCooldown--;
               } else {
                  BattlefieldNetwork.CHANNEL.sendToServer(new ReviveHeartbeatPacket(targetId, true));
                  reviveHeartbeatCooldown = 4;
               }

               lastReviveTargetId = targetId;
            } else {
               if (lastReviveTargetId != -1) {
                  BattlefieldNetwork.CHANNEL.sendToServer(new ReviveHeartbeatPacket(-1, false));
               }

               lastReviveTargetId = -1;
               reviveHeartbeatCooldown = 0;
            }

            long win = mc.getWindow().getWindow();
            boolean spaceDown = GLFW.glfwGetKey(win, 32) == 1;
            if (spaceDown) {
               spaceHeldMs += 50L;
               if (spaceHeldMs == 1000L) {
                  BattlefieldNetwork.CHANNEL.sendToServer(new DownedActionPacket(DownedActionPacket.Action.GIVE_UP));
               }
            } else {
               spaceHeldMs = 0L;
            }

            boolean leftDown = GLFW.glfwGetMouseButton(win, 0) == 1;
            if (leftDown) {
               BattlefieldNetwork.CHANNEL.sendToServer(new DownedActionPacket(DownedActionPacket.Action.CALL_HELP));
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingJump(LivingJumpEvent event) {
      Minecraft mc = Minecraft.getInstance();
      Player self = mc.player;
      if (self != null && event.getEntity() == self && ClientDownedFeedback.isDowned()) {
         Vec3 v = self.getDeltaMovement();
         self.setDeltaMovement(v.x, 0.0, v.z);
      }
   }

   static void reset() {
      spaceHeldMs = 0L;
      lastReviveTargetId = -1;
      reviveHeartbeatCooldown = 0;
   }
}

package org.shee33.act0.battlefield.client;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.lwjgl.glfw.GLFW;
import org.shee33.act0.battlefield.core.SpotRules;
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
   /** Ping ray length in blocks; the server forwards markers up to 256 blocks away. */
   private static final double PING_REACH = 250.0;

   private BattlefieldClientInput() {
   }

   private static void sendPing(Minecraft mc) {
      if (mc.player != null) {
         double x;
         double z;
         // The vanilla crosshair pick reaches only ~5 blocks: cast a long ray for the marker instead.
         HitResult hit = mc.player.pick(PING_REACH, 1.0F, false);
         if (hit.getType() != Type.MISS) {
            x = hit.getLocation().x;
            z = hit.getLocation().z;
         } else {
            Vec3 look = mc.player.getLookAngle();
            x = mc.player.getX() + look.x * PING_FALLBACK_REACH;
            z = mc.player.getZ() + look.z * PING_FALLBACK_REACH;
         }

         BattlefieldNetwork.CHANNEL.sendToServer(new MarkPingPacket(x, z));
      }
   }

   /**
    * BF4-style spot: the non-allied player nearest the crosshair inside a small cone, in range and
    * not behind blocks. Allies are known from the per-viewer teams the server syncs; when that is
    * missing the server still rejects friendly targets.
    */
   @Nullable
   private static Player pickSpotTarget(Minecraft mc) {
      if (mc.player == null || mc.level == null) {
         return null;
      }

      Vec3 eye = mc.player.getEyePosition();
      Vec3 look = mc.player.getViewVector(1.0F);
      Player best = null;
      double bestOffset = SpotRules.CLIENT_CONE_DEGREES;
      for (Player candidate : mc.level.players()) {
         if (candidate == mc.player || !candidate.isAlive() || candidate.isSpectator() || mc.player.isAlliedTo(candidate)) {
            continue;
         }

         Vec3 center = candidate.getBoundingBox().getCenter();
         if (eye.distanceToSqr(center) > SpotRules.MAX_RANGE * SpotRules.MAX_RANGE) {
            continue;
         }

         double offset = SpotRules.offsetDegrees(eye, look, center, candidate.getBbHeight() / 2.0);
         if (offset <= bestOffset && SpotRules.hasLineOfSight(mc.level, mc.player, candidate)) {
            best = candidate;
            bestOffset = offset;
         }
      }

      return best;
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
               Player target = pickSpotTarget(mc);
               if (target != null) {
                  BattlefieldNetwork.CHANNEL.sendToServer(new SpotEnemyPacket(target.getId()));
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

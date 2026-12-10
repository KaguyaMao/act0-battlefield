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
      if (mc.f_91074_ != null) {
         double x;
         double z;
         if (mc.f_91077_ != null && mc.f_91077_.m_6662_() != Type.MISS) {
            x = mc.f_91077_.m_82450_().f_82479_;
            z = mc.f_91077_.m_82450_().f_82481_;
         } else {
            Vec3 look = mc.f_91074_.m_20154_();
            x = mc.f_91074_.m_20185_() + look.f_82479_ * 64.0;
            z = mc.f_91074_.m_20189_() + look.f_82481_ * 64.0;
         }

         BattlefieldNetwork.CHANNEL.sendToServer(new MarkPingPacket(x, z));
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.m_91087_();
         if (mc.f_91074_ != null && mc.f_91080_ == null) {
            while (BattlefieldKeyMappings.OPEN_MENU.m_90859_()) {
               BattlefieldNetwork.CHANNEL.sendToServer(new ActionPacket(ActionPacket.Action.OPEN));
            }

            while (BattlefieldKeyMappings.SPOT_ENEMY.m_90859_()) {
               if (mc.f_91077_ instanceof EntityHitResult hit && hit.m_82443_() instanceof Player) {
                  BattlefieldNetwork.CHANNEL.sendToServer(new SpotEnemyPacket(hit.m_82443_().m_19879_()));
               }
            }

            while (BattlefieldKeyMappings.MARK_PING.m_90859_()) {
               sendPing(mc);
            }

            if (BattlefieldKeyMappings.REVIVE.m_90857_()
               && mc.f_91077_ instanceof EntityHitResult reviveHit
               && reviveHit.m_82443_() instanceof Player targetPlayer
               && targetPlayer != mc.f_91074_) {
               int targetId = reviveHit.m_82443_().m_19879_();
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

            long win = mc.m_91268_().m_85439_();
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
      Minecraft mc = Minecraft.m_91087_();
      Player self = mc.f_91074_;
      if (self != null && event.getEntity() == self && ClientDownedFeedback.isDowned()) {
         Vec3 v = self.m_20184_();
         self.m_20334_(v.f_82479_, 0.0, v.f_82481_);
      }
   }

   static void reset() {
      spaceHeldMs = 0L;
      lastReviveTargetId = -1;
      reviveHeartbeatCooldown = 0;
   }
}

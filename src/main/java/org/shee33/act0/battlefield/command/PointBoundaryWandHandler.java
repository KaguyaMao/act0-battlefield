package org.shee33.act0.battlefield.command;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.data.ControlPointDef;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE)
public final class PointBoundaryWandHandler {
   private static final String WAND_TAG = "Act0PointBoundaryWand";
   private static final String POINT_ID_TAG = "Act0PointId";
   private static final Map<UUID, PointBoundaryWandHandler.Session> SESSIONS = new HashMap<>();

   private PointBoundaryWandHandler() {
   }

   public static ItemStack createWand(int pointId, String pointName) {
      ItemStack stack = new ItemStack(Items.f_42500_);
      CompoundTag tag = stack.m_41784_();
      tag.m_128379_("Act0PointBoundaryWand", true);
      tag.m_128405_("Act0PointId", pointId);
      stack.m_41714_(Component.m_237113_("§6据点多边形圈画工具 §7· " + pointName));
      return stack;
   }

   private static boolean isWand(ItemStack stack) {
      return !stack.m_41619_() && stack.m_41782_() && stack.m_41783_().m_128471_("Act0PointBoundaryWand");
   }

   public static void beginEditing(ServerPlayer player, ControlPointDef def) {
      String dimension = player.m_284548_().m_46472_().m_135782_().toString();
      SESSIONS.put(player.m_20148_(), new PointBoundaryWandHandler.Session(def.pointId(), dimension));
      player.m_150109_().m_36054_(createWand(def.pointId(), def.name()));
      player.m_213846_(Component.m_237113_("§a已开始圈画据点 §e" + def.name() + "§a：§f左键点击方块§a逐个添加顶点，§f右键点击§a完成闭合（至少 3 个顶点）。"));
   }

   @SubscribeEvent
   public static void onLeftClickBlock(LeftClickBlock event) {
      if (event.getAction() == Action.START) {
         handleVertex(event);
      }
   }

   @SubscribeEvent
   public static void onRightClickBlock(RightClickBlock event) {
      handleFinish(event);
   }

   private static void handleVertex(PlayerInteractEvent event) {
      if (!event.getLevel().m_5776_() && event.getEntity() instanceof ServerPlayer player) {
         PointBoundaryWandHandler.Session session = SESSIONS.get(player.m_20148_());
         if (session != null && isWand(player.m_21120_(event.getHand()))) {
            event.setCanceled(true);
            String dimension = event.getLevel().m_46472_().m_135782_().toString();
            if (!dimension.equals(session.dimension)) {
               player.m_213846_(Component.m_237113_("§c请在开始圈画时的同一维度内点击顶点。"));
            } else {
               BlockPos pos = event.getPos();
               if (session.vertices.isEmpty() || !session.vertices.get(session.vertices.size() - 1).equals(pos)) {
                  session.vertices.add(pos.m_7949_());
                  player.m_284548_()
                     .m_8767_(ParticleTypes.f_123810_, pos.m_123341_() + 0.5, pos.m_123342_() + 1.0, pos.m_123343_() + 0.5, 6, 0.25, 0.25, 0.25, 0.0);
                  player.m_213846_(
                     Component.m_237113_(
                        "§a顶点 §f#" + session.vertices.size() + " §a已记录：§f(" + pos.m_123341_() + ", " + pos.m_123342_() + ", " + pos.m_123343_() + ") §7右键点击完成。"
                     )
                  );
               }
            }
         }
      }
   }

   private static void handleFinish(PlayerInteractEvent event) {
      if (!event.getLevel().m_5776_() && event.getEntity() instanceof ServerPlayer player) {
         PointBoundaryWandHandler.Session session = SESSIONS.get(player.m_20148_());
         if (session != null && isWand(player.m_21120_(event.getHand()))) {
            event.setCanceled(true);
            if (session.vertices.size() < 3) {
               player.m_213846_(Component.m_237113_("§c至少需要 3 个顶点才能构成多边形（当前 " + session.vertices.size() + " 个），继续左键添加。"));
            } else {
               BattlefieldData data = BattlefieldData.get(player.m_284548_());
               ControlPointDef def = data.pointById(session.pointId);
               if (def == null) {
                  player.m_213846_(Component.m_237113_("§c据点已不存在，圈画取消。"));
                  SESSIONS.remove(player.m_20148_());
               } else {
                  def.setBoundary(session.vertices);
                  data.m_77762_();
                  SESSIONS.remove(player.m_20148_());
                  player.m_213846_(Component.m_237113_("§a据点 §e" + def.name() + "§a 的多边形边界已设置：" + session.vertices.size() + " 个顶点。"));
               }
            }
         }
      }
   }

   private static final class Session {
      private final int pointId;
      private final String dimension;
      private final List<BlockPos> vertices = new ArrayList<>();

      private Session(int pointId, String dimension) {
         this.pointId = pointId;
         this.dimension = dimension;
      }
   }
}

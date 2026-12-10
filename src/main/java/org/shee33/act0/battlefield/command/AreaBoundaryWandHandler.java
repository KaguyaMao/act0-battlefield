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

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE)
public final class AreaBoundaryWandHandler {
   private static final String WAND_TAG = "Act0AreaBoundaryWand";
   private static final Map<UUID, AreaBoundaryWandHandler.Session> SESSIONS = new HashMap<>();

   private AreaBoundaryWandHandler() {
   }

   public static ItemStack createWand() {
      ItemStack stack = new ItemStack(Items.BONE);
      CompoundTag tag = stack.getOrCreateTag();
      tag.putBoolean("Act0AreaBoundaryWand", true);
      stack.setHoverName(Component.literal("§6战斗区域多边形圈画工具"));
      return stack;
   }

   private static boolean isWand(ItemStack stack) {
      return !stack.isEmpty() && stack.hasTag() && stack.getTag().getBoolean("Act0AreaBoundaryWand");
   }

   public static void beginEditing(ServerPlayer player) {
      String dimension = player.serverLevel().dimension().location().toString();
      SESSIONS.put(player.getUUID(), new AreaBoundaryWandHandler.Session(dimension));
      player.getInventory().add(createWand());
      player.sendSystemMessage(Component.literal("§a已开始圈画战斗区域：§f左键点击方块§a逐个添加顶点，§f右键点击§a完成闭合（至少 3 个顶点）。"));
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
      if (!event.getLevel().isClientSide() && event.getEntity() instanceof ServerPlayer player) {
         AreaBoundaryWandHandler.Session session = SESSIONS.get(player.getUUID());
         if (session != null && isWand(player.getItemInHand(event.getHand()))) {
            event.setCanceled(true);
            String dimension = event.getLevel().dimension().location().toString();
            if (!dimension.equals(session.dimension)) {
               player.sendSystemMessage(Component.literal("§c请在开始圈画时的同一维度内点击顶点。"));
            } else {
               BlockPos pos = event.getPos();
               if (session.vertices.isEmpty() || !session.vertices.get(session.vertices.size() - 1).equals(pos)) {
                  session.vertices.add(pos.immutable());
                  player.serverLevel()
                     .sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0.0);
                  player.sendSystemMessage(
                     Component.literal(
                        "§a顶点 §f#" + session.vertices.size() + " §a已记录：§f(" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ") §7右键点击完成。"
                     )
                  );
               }
            }
         }
      }
   }

   private static void handleFinish(PlayerInteractEvent event) {
      if (!event.getLevel().isClientSide() && event.getEntity() instanceof ServerPlayer player) {
         AreaBoundaryWandHandler.Session session = SESSIONS.get(player.getUUID());
         if (session != null && isWand(player.getItemInHand(event.getHand()))) {
            event.setCanceled(true);
            if (session.vertices.size() < 3) {
               player.sendSystemMessage(Component.literal("§c至少需要 3 个顶点才能构成多边形（当前 " + session.vertices.size() + " 个），继续左键添加。"));
            } else {
               BattlefieldData data = BattlefieldData.get(player.serverLevel());
               data.setAreaBoundary(session.vertices);
               SESSIONS.remove(player.getUUID());
               player.sendSystemMessage(Component.literal("§a战斗区域的不规则多边形边界已设置：" + session.vertices.size() + " 个顶点。"));
            }
         }
      }
   }

   private static final class Session {
      private final String dimension;
      private final List<BlockPos> vertices = new ArrayList<>();

      private Session(String dimension) {
         this.dimension = dimension;
      }
   }
}

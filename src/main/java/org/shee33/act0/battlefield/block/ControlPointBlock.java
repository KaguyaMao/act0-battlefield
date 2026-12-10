package org.shee33.act0.battlefield.block;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.data.ControlPointDef;

public final class ControlPointBlock extends Block {
   public ControlPointBlock(Properties properties) {
      super(properties);
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      if (level instanceof ServerLevel serverLevel) {
         ControlPointDef def = BattlefieldData.get(serverLevel).addPoint(pos);
         if (placer instanceof ServerPlayer player) {
            player.sendSystemMessage(Component.literal("§a已登记据点 §e" + def.name() + " §7(半径 " + def.radius() + " · 高度 " + def.height() + ")，可用指令调整。"));
         }
      }
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
      if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
         BattlefieldData.get(serverLevel).removePoint(pos);
      }

      super.onRemove(state, level, pos, newState, movedByPiston);
   }
}

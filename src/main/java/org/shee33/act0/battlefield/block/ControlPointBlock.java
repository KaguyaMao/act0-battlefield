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

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      super.m_6402_(level, pos, state, placer, stack);
      if (level instanceof ServerLevel serverLevel) {
         ControlPointDef def = BattlefieldData.get(serverLevel).addPoint(pos);
         if (placer instanceof ServerPlayer player) {
            player.m_213846_(Component.m_237113_("§a已登记据点 §e" + def.name() + " §7(半径 " + def.radius() + " · 高度 " + def.height() + ")，可用指令调整。"));
         }
      }
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
      if (!state.m_60713_(newState.m_60734_()) && level instanceof ServerLevel serverLevel) {
         BattlefieldData.get(serverLevel).removePoint(pos);
      }

      super.m_6810_(state, level, pos, newState, movedByPiston);
   }
}

package org.shee33.act0.battlefield.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.shee33.act0.battlefield.deployable.DeployableKind;

public abstract class DeployableBoxItem extends Item {
   private final DeployableKind kind;

   protected DeployableBoxItem(Properties properties, DeployableKind kind) {
      super(properties);
      this.kind = kind;
   }

   protected abstract ItemStack displayStack();

   public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
      ItemStack held = player.m_21120_(hand);
      if (!level.f_46443_ && player instanceof ServerPlayer serverPlayer) {
         boolean deployed = Act0Battlefield.manager().handleDeployGadget(serverPlayer, this.kind, this.displayStack())
            || Act0Battlefield.BREAKTHROUGH_MANAGER.handleDeployGadget(serverPlayer, this.kind, this.displayStack());
         if (!deployed) {
            serverPlayer.m_5661_(Component.m_237113_("§7只能在对局中部署"), true);
            return InteractionResultHolder.m_19100_(held);
         } else {
            player.m_36335_().m_41524_(this, 600);
            return InteractionResultHolder.m_19096_(held);
         }
      } else {
         return InteractionResultHolder.m_19092_(held, level.f_46443_);
      }
   }
}

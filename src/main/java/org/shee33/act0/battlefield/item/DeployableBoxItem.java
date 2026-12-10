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

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
         boolean deployed = Act0Battlefield.manager().handleDeployGadget(serverPlayer, this.kind, this.displayStack())
            || Act0Battlefield.BREAKTHROUGH_MANAGER.handleDeployGadget(serverPlayer, this.kind, this.displayStack());
         if (!deployed) {
            serverPlayer.displayClientMessage(Component.literal("§7只能在对局中部署"), true);
            return InteractionResultHolder.fail(held);
         } else {
            player.getCooldowns().addCooldown(this, 600);
            return InteractionResultHolder.consume(held);
         }
      } else {
         return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
      }
   }
}

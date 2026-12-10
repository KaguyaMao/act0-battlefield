package org.shee33.act0.battlefield.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import org.shee33.act0.battlefield.Act0Battlefield;

public final class MedicSyringeItem extends Item {
   public MedicSyringeItem(Properties properties) {
      super(properties);
   }

   public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
      return tryRevive(player, target) ? InteractionResult.CONSUME : InteractionResult.PASS;
   }

   public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
      return entity instanceof LivingEntity living && tryRevive(player, living);
   }

   private static boolean tryRevive(Player player, LivingEntity target) {
      return !player.level().isClientSide && player instanceof ServerPlayer reviver && target instanceof ServerPlayer downed
         ? Act0Battlefield.manager().handleSyringeRevive(reviver, downed) || Act0Battlefield.BREAKTHROUGH_MANAGER.handleSyringeRevive(reviver, downed)
         : false;
   }
}

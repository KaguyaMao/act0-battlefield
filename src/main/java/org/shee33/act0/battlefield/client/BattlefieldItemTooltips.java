package org.shee33.act0.battlefield.client;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.shee33.act0.battlefield.reg.BattlefieldRegistry;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class BattlefieldItemTooltips {
   private static final String KEY_PREFIX = "tooltip.act0_battlefield.";

   private BattlefieldItemTooltips() {
   }

   @SubscribeEvent
   public static void onItemTooltip(ItemTooltipEvent event) {
      String id = identify(event.getItemStack());
      if (id != null) {
         List<Component> lines = event.getToolTip();
         lines.add(Component.empty());
         lines.add(Component.translatable("tooltip.act0_battlefield." + id + ".desc"));
         lines.add(Component.translatable("tooltip.act0_battlefield." + id + ".use"));
      }
   }

   private static String identify(ItemStack stack) {
      if (stack.isEmpty()) {
         return null;
      } else if (stack.is((Item)BattlefieldRegistry.BATTLEFIELD_TERMINAL.get())) {
         return "battlefield_terminal";
      } else if (stack.is((Item)BattlefieldRegistry.CONTROL_POINT_ITEM.get())) {
         return "control_point";
      } else if (stack.is((Item)BattlefieldRegistry.AMMO_BOX.get())) {
         return "ammo_box";
      } else if (stack.is((Item)BattlefieldRegistry.MEDIC_BOX.get())) {
         return "medic_box";
      } else {
         return stack.is((Item)BattlefieldRegistry.MEDIC_SYRINGE.get()) ? "medic_syringe" : null;
      }
   }
}

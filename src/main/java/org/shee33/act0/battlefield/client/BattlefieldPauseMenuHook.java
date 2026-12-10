package org.shee33.act0.battlefield.client;

import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class BattlefieldPauseMenuHook {
   private BattlefieldPauseMenuHook() {
   }

   @SubscribeEvent
   public static void onScreenOpening(Opening event) {
      if (event.getNewScreen() instanceof PauseScreen && !(event.getCurrentScreen() instanceof BattlefieldPauseScreen)) {
         event.setNewScreen(new BattlefieldPauseScreen());
      }
   }
}

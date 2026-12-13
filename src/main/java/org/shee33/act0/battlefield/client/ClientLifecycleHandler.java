package org.shee33.act0.battlefield.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class ClientLifecycleHandler {
   private ClientLifecycleHandler() {
   }

   @SubscribeEvent
   public static void onLoggingOut(LoggingOut event) {
      ClientDownedFeedback.clear();
      ClientFireLock.setLocked(false);
      ClientMatchStartFx.reset();
      ClientDeployFx.reset();
      DeployConfirmFx.reset();
      ClientCapturePointEvent.reset();
      CaptureFocusAnimator.reset();
      BreakthroughFocusAnimator.reset();
      BreakthroughSectorAnimator.reset();
      ClientBattleHud.clear();
      ClientMinimapEvents.clear();
      ClientBreakthroughHud.clear();
      ClientDeployStatus.clear();
      ClientDeployLoadout.clear();
      ClientFormationFlow.clear();
      ClientFormationLoadout.clear();
      ClientItemIcons.clear();
      ClientFormationEditor.clear();
      ClientScoreTicker.clear();
      ClientDeployables.clear();
      ClientTabFocus.reset();
      ClientSquadRoster.clear();
      ClientSquadSpectate.clear();
      BattlefieldClientInput.reset();
      ClientVanillaHud.setVanillaHud(false);
      ClientPointZoneHud.clear();
      PointZoneGroundOverlay.reset();
      ClientOutOfBounds.clear();
   }
}

package org.shee33.act0.battlefield.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.shee33.act0.battlefield.client.screen.BattlefieldDeployScreen;
import org.shee33.act0.battlefield.client.screen.FormationCustomizeScreen;
import org.shee33.act0.battlefield.client.screen.FormationVoteScreen;
import org.shee33.act0.battlefield.network.DeployStatusDto;

/**
 * Routes formation state changes to screens:
 * <ul>
 *   <li>vote or reveal running → the vote screen owns the display (the deploy screen waits);</li>
 *   <li>selection over → the vote screen hands over to the deploy screen if deploying, else closes;</li>
 *   <li>loadout changed → an open customize screen refreshes.</li>
 * </ul>
 * Other screens the player opened (chat, pause menu) are not replaced except by the vote start.
 */
final class FormationScreens {
   private FormationScreens() {
   }

   static void onFlowChanged() {
      Minecraft mc = Minecraft.getInstance();
      Screen screen = mc.screen;
      if (ClientFormationFlow.isSelecting()) {
         if (screen instanceof FormationVoteScreen vote) {
            vote.onFlowUpdated();
         } else if (screen == null || screen instanceof BattlefieldDeployScreen || screen instanceof FormationCustomizeScreen) {
            mc.setScreen(new FormationVoteScreen());
         }

         return;
      }

      if (screen instanceof FormationVoteScreen) {
         DeployStatusDto deploy = ClientDeployStatus.status();
         mc.setScreen(deploy != null && deploy.active() ? new BattlefieldDeployScreen() : null);
      }
   }

   static void onLoadoutChanged() {
      if (Minecraft.getInstance().screen instanceof FormationCustomizeScreen customize) {
         customize.onLoadoutUpdated();
      }
   }
}

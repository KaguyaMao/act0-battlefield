package org.shee33.act0.battlefield.client;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import org.shee33.act0.battlefield.client.screen.BattlefieldDeployScreen;
import org.shee33.act0.battlefield.client.screen.FormationCustomizeScreen;
import org.shee33.act0.battlefield.network.DeployStatusDto;

public final class ClientDeployStatus {
   @Nullable
   private static volatile DeployStatusDto status;

   private ClientDeployStatus() {
   }

   public static void accept(boolean open, DeployStatusDto dto) {
      status = dto;
      Minecraft mc = Minecraft.getInstance();
      if (!dto.active()) {
         ClientSquadSpectate.clear();
         if (mc.screen instanceof BattlefieldDeployScreen) {
            mc.setScreen(null);
         }
      } else {
         if (mc.screen instanceof BattlefieldDeployScreen screen) {
            screen.onDeployUpdated();
         } else if (open && !ClientFormationFlow.isSelecting() && !(mc.screen instanceof FormationCustomizeScreen)) {
            // While formations are voted on the vote screen owns the display; it opens the deploy
            // screen when the selection ends. An open customize screen returns here on Esc.
            mc.setScreen(new BattlefieldDeployScreen());
         }
      }
   }

   @Nullable
   public static DeployStatusDto status() {
      return status;
   }

   public static void clear() {
      status = null;
   }
}

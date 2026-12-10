package org.shee33.act0.battlefield.client;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import org.shee33.act0.battlefield.client.screen.BattlefieldDeployScreen;
import org.shee33.act0.battlefield.network.DeployStatusDto;

public final class ClientDeployStatus {
   @Nullable
   private static volatile DeployStatusDto status;

   private ClientDeployStatus() {
   }

   public static void accept(boolean open, DeployStatusDto dto) {
      status = dto;
      Minecraft mc = Minecraft.m_91087_();
      if (!dto.active()) {
         ClientSquadSpectate.clear();
         if (mc.f_91080_ instanceof BattlefieldDeployScreen) {
            mc.m_91152_(null);
         }
      } else {
         if (mc.f_91080_ instanceof BattlefieldDeployScreen screen) {
            screen.onDeployUpdated();
         } else if (open) {
            mc.m_91152_(new BattlefieldDeployScreen());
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

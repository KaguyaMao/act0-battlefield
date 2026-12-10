package org.shee33.act0.battlefield.client;

import net.minecraft.client.Minecraft;
import org.shee33.act0.battlefield.client.screen.BattleResultScreen;
import org.shee33.act0.battlefield.network.BattleResultDto;

public final class ClientBattleResult {
   private ClientBattleResult() {
   }

   public static void open(BattleResultDto result) {
      Minecraft.m_91087_().m_91152_(new BattleResultScreen(result));
   }
}

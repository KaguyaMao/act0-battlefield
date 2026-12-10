package org.shee33.act0.battlefield.client;

import javax.annotation.Nullable;
import org.shee33.act0.battlefield.network.BattleHudDto;

public final class ClientBattleHud {
   private static volatile boolean shown = false;
   @Nullable
   private static volatile BattleHudDto hud;

   private ClientBattleHud() {
   }

   public static void accept(boolean show, BattleHudDto dto) {
      shown = show;
      hud = show ? dto : null;
   }

   public static boolean isShown() {
      return shown && hud != null;
   }

   public static void clear() {
      shown = false;
      hud = null;
   }

   @Nullable
   public static BattleHudDto hud() {
      return hud;
   }
}

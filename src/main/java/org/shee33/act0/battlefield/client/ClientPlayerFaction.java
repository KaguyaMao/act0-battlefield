package org.shee33.act0.battlefield.client;

import javax.annotation.Nullable;
import org.shee33.act0.battlefield.network.BattleHudDto;
import org.shee33.act0.battlefield.network.BattleTabDto;

/**
 * The local player's side in the current match, from whatever the server has synced: the Conquest
 * HUD, else the scoreboard (sent in both Conquest and Breakthrough). Breakthrough has no
 * {@link BattleHudDto}, so reading only that (as the preset bar did) left Breakthrough players
 * without presets.
 */
public final class ClientPlayerFaction {
   private ClientPlayerFaction() {
   }

   /** 1 = ALPHA, 2 = BRAVO, 0 = unknown. */
   public static int code() {
      BattleHudDto hud = ClientBattleHud.hud();
      if (hud != null && (hud.myFaction() == 1 || hud.myFaction() == 2)) {
         return hud.myFaction();
      }

      BattleTabDto tab = ClientBattleTab.tab();
      if (tab != null && (tab.myFaction() == 1 || tab.myFaction() == 2)) {
         return tab.myFaction();
      }

      return 0;
   }

   /** "ALPHA" / "BRAVO", or null when unknown. */
   @Nullable
   public static String id() {
      return switch (code()) {
         case 1 -> "ALPHA";
         case 2 -> "BRAVO";
         default -> null;
      };
   }
}

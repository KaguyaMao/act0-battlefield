package org.shee33.act0.battlefield.client;

import javax.annotation.Nullable;
import org.shee33.act0.battlefield.network.BattleTabDto;

public final class ClientBattleTab {
   private static volatile boolean shown = false;
   @Nullable
   private static volatile BattleTabDto tab;

   private ClientBattleTab() {
   }

   public static void accept(boolean show, BattleTabDto dto) {
      shown = show;
      tab = show ? dto : null;
   }

   public static boolean isShown() {
      return shown && tab != null;
   }

   @Nullable
   public static BattleTabDto tab() {
      return tab;
   }
}

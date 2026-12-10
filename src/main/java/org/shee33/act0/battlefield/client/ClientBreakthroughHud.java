package org.shee33.act0.battlefield.client;

import javax.annotation.Nullable;
import org.shee33.act0.battlefield.network.BreakthroughHudDto;

public final class ClientBreakthroughHud {
   @Nullable
   private static volatile BreakthroughHudDto hud;

   private ClientBreakthroughHud() {
   }

   public static void accept(BreakthroughHudDto dto) {
      hud = dto != null && dto.show() ? dto : null;
   }

   public static boolean isShown() {
      return hud != null;
   }

   @Nullable
   public static BreakthroughHudDto hud() {
      return hud;
   }

   public static void clear() {
      hud = null;
   }
}

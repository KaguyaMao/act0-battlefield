package org.shee33.act0.battlefield.client;

import org.shee33.act0.battlefield.core.HoldFade;

public final class ClientTabFocus {
   private static boolean held;
   private static float fromValue;
   private static long changedAtMs;

   private ClientTabFocus() {
   }

   public static void update(boolean nowHeld) {
      if (nowHeld != held) {
         fromValue = dim();
         held = nowHeld;
         changedAtMs = System.currentTimeMillis();
      }
   }

   public static float dim() {
      return changedAtMs == 0L ? 0.0F : HoldFade.eased(fromValue, held ? 1.0F : 0.0F, System.currentTimeMillis() - changedAtMs, 180);
   }

   public static void reset() {
      held = false;
      fromValue = 0.0F;
      changedAtMs = 0L;
   }
}

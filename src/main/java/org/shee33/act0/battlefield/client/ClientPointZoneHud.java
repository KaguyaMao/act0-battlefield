package org.shee33.act0.battlefield.client;

public final class ClientPointZoneHud {
   private static volatile boolean enabled = true;

   private ClientPointZoneHud() {
   }

   public static void setEnabled(boolean value) {
      enabled = value;
   }

   public static boolean isEnabled() {
      return enabled;
   }

   public static void clear() {
      enabled = true;
   }
}

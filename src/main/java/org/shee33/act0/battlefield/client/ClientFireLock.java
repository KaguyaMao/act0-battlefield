package org.shee33.act0.battlefield.client;

public final class ClientFireLock {
   private static volatile boolean locked;

   private ClientFireLock() {
   }

   public static void setLocked(boolean locked) {
      ClientFireLock.locked = locked;
   }

   public static boolean isLocked() {
      return locked;
   }
}

package org.shee33.act0.battlefield.client;

public final class ClientVanillaHud {
   private static volatile boolean vanillaHud;

   private ClientVanillaHud() {
   }

   public static void setVanillaHud(boolean vanillaHud) {
      ClientVanillaHud.vanillaHud = vanillaHud;
   }

   public static boolean isVanillaHud() {
      return vanillaHud;
   }
}

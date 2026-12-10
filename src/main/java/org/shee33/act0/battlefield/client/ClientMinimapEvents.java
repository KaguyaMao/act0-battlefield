package org.shee33.act0.battlefield.client;

public final class ClientMinimapEvents {
   private ClientMinimapEvents() {
   }

   public static void onDamageFrom(float bearingRad) {
      MinimapAnimator.onDamageFrom(bearingRad, Tween.now());
   }

   public static void onPing(double x, double z) {
      MinimapAnimator.addPing(x, z, Tween.now());
   }

   public static void playIntro() {
      MinimapAnimator.playIntro(Tween.now());
   }

   public static void clear() {
      MinimapAnimator.clear();
   }
}

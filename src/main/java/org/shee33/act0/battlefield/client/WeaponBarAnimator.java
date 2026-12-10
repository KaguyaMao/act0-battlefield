package org.shee33.act0.battlefield.client;

final class WeaponBarAnimator {
   private static final long RAISE_MS = 280L;
   private static final long RAISE_DELAY_MS = 50L;
   private static final long LOWER_MS = 180L;
   private static final long UNDERLINE_MS = 280L;
   private static final long NAME_OUT_MS = 130L;
   private static final long NAME_IN_MS = 190L;
   private static final long ROLL_MS = 190L;
   private static final long INTRO_SLOT_MS = 280L;
   private static final long INTRO_STAGGER_MS = 60L;
   private static final long INTRO_UNDERLINE_MS = 300L;
   private static int selected = -1;
   private static int previous = -1;
   private static long switchStartMs;
   private static int switchDir = 1;
   private static float underlineLeft;
   private static float underlineWidth;
   private static float underlineFromLeft;
   private static float underlineFromWidth;
   private static String weaponName = "";
   private static String pendingName = "";
   private static long nameStartMs;
   private static String ammoText = "";
   private static String oldAmmoText = "";
   private static String reserveText = "";
   private static long ammoRollStartMs;
   private static long introStartMs;

   private WeaponBarAnimator() {
   }

   static void playIntro(long now) {
      introStartMs = now;
      underlineWidth = 0.0F;
      underlineFromWidth = 0.0F;
   }

   static void clear() {
      selected = -1;
      previous = -1;
      introStartMs = 0L;
      underlineLeft = 0.0F;
      underlineWidth = 0.0F;
      weaponName = "";
      pendingName = "";
      ammoText = "";
      oldAmmoText = "";
      reserveText = "";
   }

   static boolean introPlayed() {
      return introStartMs > 0L;
   }

   static float introSlotProgress(int index, long now) {
      if (introStartMs <= 0L) {
         return 1.0F;
      }

      long delay = 400L + index * 60L;
      float t = clamp01((float)(now - introStartMs - delay) / 280.0F);
      return Tween.Ease.OUT_CUBIC.apply(t);
   }

   static float introUnderlineFactor(long now) {
      if (introStartMs <= 0L) {
         return 1.0F;
      }

      long delay = 870L;
      return now - introStartMs < delay ? 0.0F : Tween.Ease.OUT_EXPO.apply(clamp01((float)(now - introStartMs - delay) / 300.0F));
   }

   static void select(int slot, String name, String ammo, long now) {
      if (selected == slot) {
         updateAmmo(ammo, now);
         updateName(name, now);
      } else {
         switchDir = selected >= 0 && slot <= selected ? -1 : 1;
         previous = selected;
         selected = slot;
         switchStartMs = now;
         underlineFromLeft = underlineLeft;
         underlineFromWidth = underlineWidth;
         updateName(name, now);
         rollAmmo(ammo, now);
      }
   }

   private static void updateName(String name, long now) {
      String safe = name == null ? "" : name;
      if (!safe.equals(weaponName) && !safe.equals(pendingName)) {
         if (weaponName.isEmpty()) {
            weaponName = safe;
            pendingName = safe;
            nameStartMs = now - 130L - 190L;
         } else {
            pendingName = safe;
            nameStartMs = now;
         }
      }
   }

   static void updateAmmo(String ammo, long now) {
      String safe = ammo == null ? "" : ammo;
      String mag = magazinePart(safe);
      String reserve = reservePart(safe);
      if (!mag.equals(ammoText) || !reserve.equals(reserveText)) {
         if (mag.equals(ammoText)) {
            reserveText = reserve;
         } else {
            switchDir = compareAmmo(safe, ammoText);
            rollAmmo(safe, now);
         }
      }
   }

   private static void rollAmmo(String ammo, long now) {
      String safe = ammo == null ? "" : ammo;
      String mag = magazinePart(safe);
      String reserve = reservePart(safe);
      if (!mag.equals(ammoText)) {
         oldAmmoText = ammoText;
         ammoText = mag;
         reserveText = reserve;
         ammoRollStartMs = now;
      }
   }

   private static String magazinePart(String text) {
      int sep = text.indexOf(" / ");
      return sep < 0 ? text : text.substring(0, sep);
   }

   private static String reservePart(String text) {
      int sep = text.indexOf(" / ");
      return sep < 0 ? "" : text.substring(sep);
   }

   private static int compareAmmo(String next, String prev) {
      Integer a = leadingInt(next);
      Integer b = leadingInt(prev);
      if (a != null && b != null) {
         return a < b ? -1 : 1;
      } else {
         return 1;
      }
   }

   private static Integer leadingInt(String s) {
      if (s == null) {
         return null;
      }

      int i = 0;

      while (i < s.length() && !Character.isDigit(s.charAt(i))) {
         i++;
      }

      int start = i;

      while (i < s.length() && Character.isDigit(s.charAt(i))) {
         i++;
      }

      if (start == i) {
         return null;
      }

      try {
         return Integer.parseInt(s.substring(start, i));
      } catch (NumberFormatException e) {
         return null;
      }
   }

   static int selected() {
      return selected;
   }

   static float raise(int slot, long now) {
      if (slot == selected) {
         float t = clamp01((float)(now - switchStartMs - 50L) / 280.0F);
         return Math.max(0.0F, Tween.Ease.OUT_BACK.apply(t));
      } else if (slot == previous) {
         float t = clamp01((float)(now - switchStartMs) / 180.0F);
         return 1.0F - Tween.Ease.OUT_CUBIC.apply(t);
      } else {
         return 0.0F;
      }
   }

   static float[] underline(float targetLeft, float targetWidth, long now) {
      float t = Tween.Ease.OUT_CUBIC.apply(clamp01((float)(now - switchStartMs) / 280.0F));
      underlineLeft = underlineFromLeft + (targetLeft - underlineFromLeft) * t;
      underlineWidth = underlineFromWidth + (targetWidth - underlineFromWidth) * t;
      return new float[]{underlineLeft, underlineWidth};
   }

   static float nameOffsetRatio(long now) {
      if (pendingName.isEmpty()) {
         return 0.0F;
      } else {
         long age = now - nameStartMs;
         if (age < 130L) {
            return -1.1F * Tween.Ease.IN_CUBIC.apply((float)age / 130.0F);
         } else if (weaponName.equals(pendingName)) {
            float t = clamp01((float)(age - 130L) / 190.0F);
            return 1.1F * (1.0F - Tween.Ease.OUT_CUBIC.apply(t));
         } else {
            weaponName = pendingName;
            return 1.1F;
         }
      }
   }

   static String weaponName() {
      return weaponName.isEmpty() ? pendingName : weaponName;
   }

   static String ammoText() {
      return ammoText;
   }

   static String oldAmmoText() {
      return oldAmmoText;
   }

   static float ammoRoll(long now) {
      return Tween.Ease.OUT_CUBIC.apply(clamp01((float)(now - ammoRollStartMs) / 190.0F));
   }

   static int ammoDir() {
      return switchDir;
   }

   static String reserveText() {
      return reserveText;
   }

   private static float clamp01(float v) {
      return v < 0.0F ? 0.0F : Math.min(v, 1.0F);
   }
}

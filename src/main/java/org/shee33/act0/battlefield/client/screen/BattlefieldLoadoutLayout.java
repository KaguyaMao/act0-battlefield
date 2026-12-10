package org.shee33.act0.battlefield.client.screen;

import java.util.ArrayList;
import java.util.List;

final class BattlefieldLoadoutLayout {
   static final int MIN_LEFT_W = 88;
   static final int MIN_RIGHT_W = 96;

   private BattlefieldLoadoutLayout() {
   }

   static int clampIndex(int desired, int size) {
      return size <= 0 ? -1 : Math.max(0, Math.min(desired, size - 1));
   }

   static int wrapIndex(int desired, int size) {
      return size <= 0 ? -1 : (desired % size + size) % size;
   }

   static int indexOfOrFirst(List<String> items, String value) {
      if (items != null && !items.isEmpty()) {
         for (int i = 0; i < items.size(); i++) {
            if (items.get(i).equals(value)) {
               return i;
            }
         }

         return 0;
      } else {
         return -1;
      }
   }

   static boolean isWeaponSlot(int slotIndex) {
      return slotIndex >= 0 && slotIndex <= 2;
   }

   static List<Integer> groupMembers(List<Integer> slotIndices, boolean weapons) {
      List<Integer> out = new ArrayList<>();
      if (slotIndices == null) {
         return out;
      }

      for (int i = 0; i < slotIndices.size(); i++) {
         if (isWeaponSlot(slotIndices.get(i)) == weapons) {
            out.add(i);
         }
      }

      return out;
   }

   static int positionOfSlot(List<Integer> slotIndices, int hotbarIndex) {
      if (slotIndices == null) {
         return -1;
      }

      for (int i = 0; i < slotIndices.size(); i++) {
         if (slotIndices.get(i) == hotbarIndex) {
            return i;
         }
      }

      return -1;
   }

   static int rowsPerPage(int areaH, int rowH) {
      return rowH <= 0 ? 1 : Math.max(1, areaH / rowH);
   }

   static int pageCount(int total, int perPage) {
      int per = Math.max(1, perPage);
      return total <= 0 ? 1 : (total + per - 1) / per;
   }

   static int clampPage(int page, int total, int perPage) {
      return Math.max(0, Math.min(page, pageCount(total, perPage) - 1));
   }

   static int pageStart(int page, int total, int perPage) {
      int per = Math.max(1, perPage);
      return clampPage(page, total, per) * per;
   }

   static int pageEnd(int page, int total, int perPage) {
      int per = Math.max(1, perPage);
      return Math.min(Math.max(0, total), pageStart(page, total, per) + per);
   }

   static int pageOf(int index, int perPage) {
      return index < 0 ? 0 : index / Math.max(1, perPage);
   }

   static int stepPage(int page, double delta, int total, int perPage) {
      return delta == 0.0 ? clampPage(page, total, perPage) : clampPage(page + (delta > 0.0 ? -1 : 1), total, perPage);
   }

   static int visibleTabCount(int[] widths, int gap, int avail, int first) {
      if (widths != null && widths.length != 0) {
         int f = clampIndex(first, widths.length);
         int used = 0;
         int n = 0;

         for (int i = f; i < widths.length; i++) {
            int need = n == 0 ? widths[i] : used + gap + widths[i];
            if (need > avail && n > 0) {
               break;
            }

            used = need;
            n++;
         }

         return Math.max(1, n);
      } else {
         return 0;
      }
   }

   static int maxTabScroll(int[] widths, int gap, int avail) {
      if (widths != null && widths.length != 0) {
         for (int f = 0; f < widths.length; f++) {
            if (f + visibleTabCount(widths, gap, avail, f) >= widths.length) {
               return f;
            }
         }

         return widths.length - 1;
      } else {
         return 0;
      }
   }

   static int clampTabScroll(int first, int[] widths, int gap, int avail) {
      return Math.max(0, Math.min(first, maxTabScroll(widths, gap, avail)));
   }

   static int ensureTabVisible(int first, int index, int[] widths, int gap, int avail) {
      int f = clampTabScroll(first, widths, gap, avail);
      if (widths == null || widths.length == 0 || index < 0) {
         return f;
      }

      if (index < f) {
         return clampTabScroll(index, widths, gap, avail);
      }

      while (index >= f + visibleTabCount(widths, gap, avail, f) && f < widths.length - 1) {
         f++;
      }

      return clampTabScroll(f, widths, gap, avail);
   }

   static int tabX(int[] widths, int gap, int startX, int first, int i) {
      int x = startX;
      if (widths == null) {
         return x;
      }

      for (int k = Math.max(0, first); k < i && k < widths.length; k++) {
         x += widths[k] + gap;
      }

      return x;
   }

   static int splitLeftWidth(int totalW, int gap) {
      int usable = Math.max(0, totalW - gap);
      if (usable < 184) {
         return usable / 2;
      }

      int left = Math.max(88, usable * 42 / 100);
      return Math.min(left, usable - 96);
   }

   static boolean inRect(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   static float fadeIn(long elapsedMs, long durationMs) {
      if (durationMs <= 0L) {
         return 1.0F;
      }

      float t = Math.max(0.0F, Math.min(1.0F, (float)elapsedMs / (float)durationMs));
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   static int withAlpha(int argb, float alpha) {
      int base = argb >>> 24 & 0xFF;
      int a = Math.round(base * Math.max(0.0F, Math.min(1.0F, alpha)));
      return a << 24 | argb & 16777215;
   }
}

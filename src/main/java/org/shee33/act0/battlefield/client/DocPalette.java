package org.shee33.act0.battlefield.client;

final class DocPalette {
   static final int PROGRESS = -10390;
   static final int FRIEND = -11556609;
   static final int ENEMY = -38306;
   static final int NEUTRAL = -3551532;
   static final int TEXT = -1511950;
   static final int PANEL_BG = -1207300590;
   static final int RING_TRACK = 620756991;

   private DocPalette() {
   }

   static int relative(int code, int myFaction) {
      if (code == 0) {
         return -3551532;
      } else if (myFaction == 0) {
         return code == 1 ? -11556609 : -38306;
      } else {
         return code == myFaction ? -11556609 : -38306;
      }
   }
}

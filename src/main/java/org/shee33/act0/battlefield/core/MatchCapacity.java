package org.shee33.act0.battlefield.core;

public final class MatchCapacity {
   public static final int UNLIMITED = Integer.MAX_VALUE;

   private MatchCapacity() {
   }

   public static int resolve(int perMapValue, int globalDefault) {
      return perMapValue > 0 ? perMapValue : globalDefault;
   }

   public static int perSideCap(int maxPlayers) {
      return maxPlayers <= 0 ? Integer.MAX_VALUE : (maxPlayers + 1) / 2;
   }

   public static boolean hasRoom(int currentCount, int maxPlayers) {
      return maxPlayers <= 0 || currentCount < maxPlayers;
   }

   public static int shortfall(int currentCount, int minPlayersToStart) {
      return Math.max(0, minPlayersToStart - currentCount);
   }

   public static String validate(int minPlayersToStart, int maxPlayers) {
      if (minPlayersToStart <= 0) {
         return "自动开始人数必须大于 0";
      } else {
         return maxPlayers > 0 && minPlayersToStart > maxPlayers ? "自动开始人数(" + minPlayersToStart + ")不能大于人数上限(" + maxPlayers + ")，否则永远无法开局" : null;
      }
   }
}

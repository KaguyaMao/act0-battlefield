package org.shee33.act0.battlefield.core;

public final class SquadJoinRules {
   private SquadJoinRules() {
   }

   public static SquadJoinRules.Result canJoin(int currentSquadId, int targetSquadId, int targetSize, boolean targetLocked, boolean sameFaction) {
      if (targetSquadId <= 0) {
         return SquadJoinRules.Result.NO_SUCH_SQUAD;
      } else if (currentSquadId == targetSquadId) {
         return SquadJoinRules.Result.ALREADY_IN;
      } else if (!sameFaction) {
         return SquadJoinRules.Result.WRONG_FACTION;
      } else if (targetLocked) {
         return SquadJoinRules.Result.LOCKED;
      } else {
         return targetSize >= 4 ? SquadJoinRules.Result.FULL : SquadJoinRules.Result.OK;
      }
   }

   public static boolean canToggleLock(boolean isSquadLeader, int currentSquadId) {
      return isSquadLeader && currentSquadId > 0;
   }

   public static boolean canLeave(int currentSquadId) {
      return currentSquadId > 0;
   }

   public enum Result {
      OK,
      ALREADY_IN,
      FULL,
      LOCKED,
      WRONG_FACTION,
      NO_SUCH_SQUAD;
   }
}

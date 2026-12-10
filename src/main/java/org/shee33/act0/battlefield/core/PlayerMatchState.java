package org.shee33.act0.battlefield.core;

public enum PlayerMatchState {
   ACTIVE,
   DOWNED,
   DEPLOYING,
   OFFLINE,
   LEFT;

   public boolean canCapture() {
      return this == ACTIVE;
   }

   public boolean canBeSpawnTarget() {
      return this == ACTIVE;
   }

   public boolean isCombatReady() {
      return this == ACTIVE;
   }
}

package org.shee33.act0.battlefield.core;

public enum MatchPhase {
   COUNTDOWN,
   LIVE,
   POST_MATCH,
   ENDED;

   public boolean isPreMatch() {
      return this == COUNTDOWN;
   }

   public boolean isLive() {
      return this == LIVE;
   }

   public boolean isFinished() {
      return this == POST_MATCH || this == ENDED;
   }
}

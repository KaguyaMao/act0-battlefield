package org.shee33.act0.battlefield.bot;

import java.util.Set;

public final class ShootOutcome {
   public static final String SUCCESS = "SUCCESS";
   private static final Set<String> TRANSIENT = Set.of("COOL_DOWN", "IS_RELOADING", "IS_DRAWING", "IS_BOLTING", "IS_MELEE", "IS_SPRINTING", "OVERHEATED");

   private ShootOutcome() {
   }

   public static ShootOutcome.Action actionFor(String result) {
      if (result == null) {
         return ShootOutcome.Action.REPORT;
      }

      return switch (result) {
         case "SUCCESS" -> ShootOutcome.Action.NONE;
         case "NO_AMMO" -> ShootOutcome.Action.RELOAD;
         case "NEED_BOLT" -> ShootOutcome.Action.BOLT;
         case "NOT_DRAW" -> ShootOutcome.Action.DRAW;
         default -> TRANSIENT.contains(result) ? ShootOutcome.Action.NONE : ShootOutcome.Action.REPORT;
      };
   }

   public enum Action {
      NONE,
      RELOAD,
      BOLT,
      DRAW,
      REPORT;
   }
}

package org.shee33.act0.battlefield.core;

import java.util.concurrent.ThreadLocalRandom;
import javax.annotation.Nullable;

public final class LatecomerAssignment {
   private LatecomerAssignment() {
   }

   @Nullable
   public static Faction randomFaction(int alphaCount, int alphaCap, int bravoCount, int bravoCap) {
      boolean alphaFull = alphaCount >= alphaCap;
      boolean bravoFull = bravoCount >= bravoCap;
      if (alphaFull && bravoFull) {
         return null;
      } else if (alphaFull) {
         return Faction.BRAVO;
      } else if (bravoFull) {
         return Faction.ALPHA;
      } else if (alphaCount < bravoCount) {
         return Faction.ALPHA;
      } else if (bravoCount < alphaCount) {
         return Faction.BRAVO;
      } else {
         return ThreadLocalRandom.current().nextBoolean() ? Faction.ALPHA : Faction.BRAVO;
      }
   }
}

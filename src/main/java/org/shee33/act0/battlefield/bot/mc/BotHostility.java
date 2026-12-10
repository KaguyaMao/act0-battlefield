package org.shee33.act0.battlefield.bot.mc;

import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.match.ConquestMatch;

public final class BotHostility {
   private BotHostility() {
   }

   public static boolean isEnemy(ServerPlayer asker, ServerPlayer candidate) {
      ConquestMatch match = Act0Battlefield.manager().activeContaining(asker.getUUID());
      return match == null
         ? decide(false, -1, -1)
         : decide(true, sideIndex(match.factionOf(asker.getUUID())), sideIndex(match.factionOf(candidate.getUUID())));
   }

   private static int sideIndex(@Nullable Faction faction) {
      if (faction == null) {
         return -1;
      } else {
         return faction == Faction.ALPHA ? 0 : 1;
      }
   }

   public static boolean decide(boolean askerInMatch, int askerSide, int candidateSide) {
      if (!askerInMatch) {
         return true;
      } else {
         return candidateSide < 0 ? false : askerSide != candidateSide;
      }
   }
}

package org.shee33.act0.battlefield.bot.mc;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.shee33.act0.battlefield.bot.CombatStance;
import org.shee33.act0.battlefield.bot.RetreatPolicy;
import org.shee33.act0.battlefield.bot.SquadTactics;

final class BotTactics {
   private static final float CONQUEST_FLANK_BIAS = 1.0F;
   private final BotPlayer bot;
   private final CombatStance stance = new CombatStance();
   private final RetreatPolicy retreat = new RetreatPolicy();

   BotTactics(BotPlayer bot) {
      this.bot = bot;
   }

   void tick(@Nullable BotMatchContext context) {
      if (context == null) {
         this.retreat.reset();
      } else {
         this.retreat.tick(context.healthFraction());
      }
   }

   CombatStance stance() {
      return this.stance;
   }

   boolean breakingOff() {
      return this.retreat.shouldBreakOff();
   }

   void onRespawn() {
      this.retreat.reset();
   }

   SquadTactics.Role role(@Nullable BotMatchContext context) {
      return context != null && !context.squadMates().isEmpty() ? SquadTactics.roleFor(context.squadRank(), 1.0F) : SquadTactics.Role.SUPPRESS;
   }

   double[] approachDirection(@Nullable BotMatchContext context, double dx, double dz) {
      if (context != null && !context.squadMates().isEmpty()) {
         float offset = SquadTactics.flankOffsetDegrees(context.squadRank(), 1.0F);
         return offset == 0.0F ? new double[]{dx, dz} : SquadTactics.rotateApproach(dx, dz, offset);
      } else {
         return new double[]{dx, dz};
      }
   }

   Vec3 separation(@Nullable BotMatchContext context) {
      if (context == null) {
         return Vec3.ZERO;
      }

      ServerPlayer nearest = null;
      double nearestDist = Double.MAX_VALUE;

      for (UUID mate : context.squadMates()) {
         ServerPlayer other = this.bot.serverLevel().getServer().getPlayerList().getPlayer(mate);
         if (other != null && other.isAlive() && !other.isSpectator() && !context.match().isDowned(mate)) {
            double dx = this.bot.getX() - other.getX();
            double dz = this.bot.getZ() - other.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist < nearestDist) {
               nearestDist = dist;
               nearest = other;
            }
         }
      }

      if (nearest == null) {
         return Vec3.ZERO;
      } else {
         double strength = SquadTactics.separationStrength(nearestDist);
         if (strength <= 0.0) {
            return Vec3.ZERO;
         } else {
            double dx = this.bot.getX() - nearest.getX();
            double dz = this.bot.getZ() - nearest.getZ();
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len < 1.0E-4) {
               double angle = this.bot.getId() % 8 * (Math.PI / 4);
               return new Vec3(Math.cos(angle), 0.0, Math.sin(angle)).scale(4.0 * strength);
            } else {
               return new Vec3(dx / len, 0.0, dz / len).scale(4.0 * strength);
            }
         }
      }
   }
}

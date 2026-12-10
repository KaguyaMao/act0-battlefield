package org.shee33.act0.battlefield.bot.mc;

import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.shee33.act0.battlefield.bot.ConquestTactics;

final class BotSeekPolicy {
   private final BotPlayer bot;

   BotSeekPolicy(BotPlayer bot) {
      this.bot = bot;
   }

   @Nullable
   Vec3 destination(BotMatchContext context, @Nullable UUID reviveTarget, @Nullable Entity nearestEnemy) {
      if (reviveTarget != null) {
         ServerPlayer mate = this.bot.m_284548_().m_7654_().m_6846_().m_11259_(reviveTarget);
         if (mate != null) {
            return mate.m_20182_();
         }
      }

      BotMatchContext.PointState objective = objectiveState(context);
      if (objective == null) {
         return nearestEnemy != null ? nearestEnemy.m_20182_() : null;
      } else {
         Vec3 center = objective.view().center();
         if (!objective.view().contains(this.bot.m_20185_(), this.bot.m_20186_(), this.bot.m_20189_())) {
            return center;
         } else {
            return nearestEnemy != null && ConquestTactics.worthChasingOffPoint(horizontalDistance(center, nearestEnemy.m_20182_()), halfWidthOf(objective))
               ? nearestEnemy.m_20182_()
               : center;
         }
      }
   }

   @Nullable
   private static BotMatchContext.PointState objectiveState(BotMatchContext context) {
      Optional<ConquestTactics.PointAssessment> chosen = context.objective();
      if (chosen.isEmpty()) {
         return null;
      }

      int pointId = chosen.get().pointId();

      for (BotMatchContext.PointState state : context.points()) {
         if (state.view().pointId() == pointId) {
            return state;
         }
      }

      return null;
   }

   private static double halfWidthOf(BotMatchContext.PointState state) {
      AABB zone = state.view().zone();
      return (zone.f_82291_ - zone.f_82288_) / 2.0;
   }

   private static double horizontalDistance(Vec3 a, Vec3 b) {
      double dx = a.f_82479_ - b.f_82479_;
      double dz = a.f_82481_ - b.f_82481_;
      return Math.sqrt(dx * dx + dz * dz);
   }
}

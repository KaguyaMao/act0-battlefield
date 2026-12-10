package org.shee33.act0.battlefield.bot.mc;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.shee33.act0.battlefield.bot.RedeployPolicy;
import org.shee33.act0.battlefield.bot.RevivePolicy;
import org.shee33.act0.battlefield.bot.Steering;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.network.DownedActionPacket;

final class BotLifeDriver {
   private static final double WALK_SPEED_BLOCKS_PER_SECOND = 4.3;
   private final BotPlayer bot;
   @Nullable
   private UUID reviving;

   BotLifeDriver(BotPlayer bot) {
      this.bot = bot;
   }

   boolean downed(BotMatchContext context) {
      return context.match().isDowned(this.bot.m_20148_());
   }

   void tickDowned(BotMatchContext context) {
      int secondsLeft = context.match().downedSeconds(this.bot.m_20148_());
      double rescuerSecondsAway = this.fastestRescuerSeconds(context);
      if (RedeployPolicy.shouldGiveUp(secondsLeft, rescuerSecondsAway)) {
         context.match().handleDownedAction(this.bot, DownedActionPacket.Action.GIVE_UP);
      }
   }

   private double fastestRescuerSeconds(BotMatchContext context) {
      double best = Double.MAX_VALUE;

      for (UUID mate : context.match().membersOf(context.faction())) {
         if (!mate.equals(this.bot.m_20148_()) && !context.match().isDowned(mate)) {
            ServerPlayer p = this.player(mate);
            if (p != null && p.m_6084_() && !p.m_5833_()) {
               double dist = Math.sqrt(p.m_20280_(this.bot));
               double travel = Math.max(0.0, dist - 4.0) / 4.3;
               best = Math.min(best, travel + 3.0);
            }
         }
      }

      return best;
   }

   @Nullable
   UUID pickReviveTarget(BotMatchContext context) {
      List<RevivePolicy.Candidate> candidates = new ArrayList<>();

      for (UUID mate : context.match().membersOf(context.faction())) {
         if (!mate.equals(this.bot.m_20148_()) && context.match().isDowned(mate)) {
            ServerPlayer downedMate = this.player(mate);
            if (downedMate != null) {
               double dist = Math.sqrt(downedMate.m_20280_(this.bot));
               candidates.add(
                  new RevivePolicy.Candidate(
                     mate,
                     dist,
                     context.match().downedSeconds(mate),
                     context.match().canRevive(this.bot, mate),
                     false,
                     this.someoneCloser(context, downedMate, dist)
                  )
               );
            }
         }
      }

      RevivePolicy.Situation situation = new RevivePolicy.Situation(context.healthFraction(), 4.3, false);
      return RevivePolicy.pick(candidates, situation).map(RevivePolicy.Candidate::targetId).orElse(null);
   }

   private boolean someoneCloser(BotMatchContext context, ServerPlayer downedMate, double myDist) {
      for (UUID other : context.match().membersOf(context.faction())) {
         if (!other.equals(this.bot.m_20148_()) && !context.match().isDowned(other)) {
            ServerPlayer p = this.player(other);
            if (p != null && p.m_6084_() && !p.m_5833_() && Math.sqrt(p.m_20280_(downedMate)) < myDist - 1.0) {
               return true;
            }
         }
      }

      return false;
   }

   boolean tickRevive(BotMatchContext context, @Nullable UUID targetId) {
      if (targetId == null) {
         this.releaseRevive(context);
         return false;
      }

      ServerPlayer target = this.player(targetId);
      if (target != null && context.match().isDowned(targetId)) {
         double dist = Math.sqrt(target.m_20280_(this.bot));
         if (!RevivePolicy.inRange(dist)) {
            this.releaseRevive(context);
            return false;
         } else {
            this.faceTowards(target);
            context.match().handleReviveHeartbeat(this.bot, target.m_19879_(), true);
            this.reviving = targetId;
            return true;
         }
      } else {
         this.releaseRevive(context);
         return false;
      }
   }

   private void releaseRevive(BotMatchContext context) {
      if (this.reviving != null) {
         ServerPlayer target = this.player(this.reviving);
         if (target != null) {
            context.match().handleReviveHeartbeat(this.bot, target.m_19879_(), false);
         }

         this.reviving = null;
      }
   }

   private void faceTowards(ServerPlayer target) {
      double dx = target.m_20185_() - this.bot.m_20185_();
      double dy = target.m_20188_() - this.bot.m_20188_();
      double dz = target.m_20189_() - this.bot.m_20189_();
      float yaw = Steering.yawToward(dx, dz);
      this.bot.m_146922_(yaw);
      this.bot.m_5616_(yaw);
      this.bot.m_146926_(Steering.pitchToward(dy, Math.sqrt(dx * dx + dz * dz)));
   }

   void tickRedeploy(BotMatchContext context) {
      RedeployPolicy.best(this.deployOptions(context))
         .ifPresent(option -> context.match().handleDeployAction(this.bot, kindKey(option.kind()), option.targetId()));
   }

   private List<RedeployPolicy.Option> deployOptions(BotMatchContext context) {
      List<RedeployPolicy.Option> options = new ArrayList<>();
      Vec3 goal = this.objectiveCenter(context);

      for (BotMatchContext.PointState state : context.points()) {
         if (state.view().owner() == context.faction()) {
            this.addOption(options, context, RedeployPolicy.Kind.POINT, Integer.toString(state.view().pointId()), distance(goal, state.view().center()));
         }
      }

      for (UUID mate : context.squadMates()) {
         ServerPlayer p = this.player(mate);
         if (p != null && p.m_6084_() && !p.m_5833_() && !context.match().isDowned(mate)) {
            this.addOption(options, context, RedeployPolicy.Kind.SQUADMATE, mate.toString(), distance(goal, p.m_20182_()));
         }
      }

      BattlefieldData.BaseSpawn base = BattlefieldData.get(context.match().level()).base(context.faction());
      if (base != null) {
         this.addOption(options, context, RedeployPolicy.Kind.BASE, "", distance(goal, new Vec3(base.x(), base.y(), base.z())));
      }

      return options;
   }

   private void addOption(List<RedeployPolicy.Option> options, BotMatchContext context, RedeployPolicy.Kind kind, String targetId, double distance) {
      options.add(new RedeployPolicy.Option(kind, targetId, distance, context.match().canDeployTo(this.bot, kindKey(kind), targetId)));
   }

   private static String kindKey(RedeployPolicy.Kind kind) {
      return switch (kind) {
         case SQUADMATE -> "squad";
         case POINT -> "point";
         case BASE -> "base";
      };
   }

   private Vec3 objectiveCenter(BotMatchContext context) {
      return context.objective().map(o -> context.pointCenter(o.pointId())).orElse(this.bot.m_20182_());
   }

   private static double distance(Vec3 a, @Nullable Vec3 b) {
      if (b == null) {
         return Double.MAX_VALUE;
      }

      double dx = a.f_82479_ - b.f_82479_;
      double dz = a.f_82481_ - b.f_82481_;
      return Math.sqrt(dx * dx + dz * dz);
   }

   @Nullable
   private ServerPlayer player(UUID id) {
      return this.bot.m_284548_().m_7654_().m_6846_().m_11259_(id);
   }
}

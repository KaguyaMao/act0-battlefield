package org.shee33.act0.battlefield.bot.mc;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.shee33.act0.battlefield.bot.MarchTactics;

final class BotLocomotion {
   private final BotPlayer bot;
   private final BotSeekPolicy seek;
   private final BotPathFollower path;

   BotLocomotion(BotPlayer bot) {
      this.bot = bot;
      this.seek = new BotSeekPolicy(bot);
      this.path = new BotPathFollower(bot);
   }

   void tick(
      MinecraftServer server,
      boolean reviving,
      @Nullable Entity aimTarget,
      @Nullable Entity seekGoal,
      @Nullable UUID reviveTarget,
      BotMatchContext context,
      BotTactics tactics
   ) {
      if (reviving) {
         BotMovementDriver.halt(this.bot);
      } else {
         Entity engaging = alive(aimTarget);
         if (engaging != null && tactics.breakingOff()) {
            this.disengage(engaging, tactics.separation(context));
         } else if (engaging != null && reviveTarget == null) {
            this.manoeuvre(server, engaging, context, tactics);
         } else {
            this.march(server, reviveTarget, alive(seekGoal), context, tactics);
            this.applyScan(server);
         }
      }
   }

   void release() {
      this.path.release();
   }

   private void march(MinecraftServer server, @Nullable UUID reviveTarget, @Nullable Entity seekGoal, BotMatchContext context, BotTactics tactics) {
      Vec3 destination = this.seek.destination(context, reviveTarget, seekGoal);
      if (destination == null) {
         BotMovementDriver.halt(this.bot);
      } else {
         Vec3 adjusted = destination.m_82549_(tactics.separation(context));
         double dx = adjusted.f_82479_ - this.bot.m_20185_();
         double dz = adjusted.f_82481_ - this.bot.m_20189_();
         boolean sprint = MarchTactics.shouldSprint(false, Math.sqrt(dx * dx + dz * dz));
         if (this.path.follow(server, adjusted, false, sprint) != BotPathFollower.Outcome.MOVING) {
            BotMovementDriver.halt(this.bot);
         }
      }
   }

   private void applyScan(MinecraftServer server) {
      this.bot.setHeadYawOffset(MarchTactics.scanOffsetDegrees(server.m_129921_(), this.bot.m_19879_()));
   }

   private void manoeuvre(MinecraftServer server, Entity target, BotMatchContext context, BotTactics tactics) {
      double dx = target.m_20185_() - this.bot.m_20185_();
      double dz = target.m_20189_() - this.bot.m_20189_();
      switch (tactics.stance().modeFor(Math.sqrt(dx * dx + dz * dz))) {
         case ADVANCE:
            this.advance(server, target, context, tactics, dx, dz);
            break;
         case HOLD:
            this.strafe(dx, dz, tactics);
            break;
         case RETREAT:
            this.retreat(dx, dz, tactics);
      }
   }

   private void advance(MinecraftServer server, Entity target, BotMatchContext context, BotTactics tactics, double dx, double dz) {
      double[] dir = tactics.approachDirection(context, dx, dz);
      Vec3 destination = target.m_20182_();
      if (dir[0] != dx || dir[1] != dz) {
         double len = Math.sqrt(dir[0] * dir[0] + dir[1] * dir[1]);
         if (len > 1.0E-4) {
            double back = Math.min(len, 8.0);
            destination = destination.m_82492_(dir[0] / len * back, 0.0, dir[1] / len * back);
         }
      }

      Vec3 adjusted = destination.m_82549_(tactics.separation(context));
      if (this.path.follow(server, adjusted, true, false) != BotPathFollower.Outcome.MOVING) {
         BotMovementDriver.halt(this.bot);
      }
   }

   private void disengage(Entity target, Vec3 separation) {
      double dx = this.bot.m_20185_() - target.m_20185_() + separation.f_82479_;
      double dz = this.bot.m_20189_() - target.m_20189_() + separation.f_82481_;
      BotMovementDriver.driveRelative(this.bot, dx, dz, false);
   }

   private void retreat(double dx, double dz, BotTactics tactics) {
      if (this.bot.f_19862_) {
         this.strafe(dx, dz, tactics);
      } else {
         BotMovementDriver.driveRelative(this.bot, -dx, -dz, false);
      }
   }

   private void strafe(double dx, double dz, BotTactics tactics) {
      tactics.stance().tick(this.bot.f_19862_);
      int sign = tactics.stance().strafeSign();
      BotMovementDriver.driveRelative(this.bot, -dz * sign, dx * sign, false);
   }

   @Nullable
   private static Entity alive(@Nullable Entity entity) {
      return entity != null && entity.m_6084_() ? entity : null;
   }
}

package org.shee33.act0.battlefield.bot.mc;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;
import org.shee33.act0.battlefield.bot.PathCursor;

final class BotPathFollower {
   private static final float MOVE_TURN_RATE = 12.0F;
   private static final double ARRIVE_RADIUS = 0.6;
   private static final int PATH_REPLAN_INTERVAL_TICKS = 40;
   private static final int STUCK_TICKS = 30;
   private final BotPlayer bot;
   @Nullable
   private BotNavigator navigator;
   @Nullable
   private PathCursor cursor;

   BotPathFollower(BotPlayer bot) {
      this.bot = bot;
   }

   void reset() {
      this.cursor = null;
   }

   BotPathFollower.Outcome follow(MinecraftServer server, Vec3 destination, boolean aimOwnsFacing, boolean sprint) {
      boolean due = this.cursor == null || (server.m_129921_() + this.bot.m_19879_()) % 40 == 0;
      if (due) {
         PathCursor fresh = this.navigator().computePath(BlockPos.m_274446_(destination));
         if (fresh == null) {
            return BotPathFollower.Outcome.BLOCKED;
         }

         this.cursor = fresh;
      }

      if (this.cursor.advance(this.bot.m_20185_(), this.bot.m_20186_(), this.bot.m_20189_())) {
         return BotPathFollower.Outcome.ARRIVED;
      }

      if (this.cursor.ticksWithoutProgress() > 30) {
         this.cursor.stepBack();
         this.cursor = null;
         return BotPathFollower.Outcome.BLOCKED;
      }

      if (aimOwnsFacing) {
         BotMovementDriver.driveRelative(this.bot, this.cursor.targetX() - this.bot.m_20185_(), this.cursor.targetZ() - this.bot.m_20189_(), sprint);
      } else {
         BotMovementDriver.driveTo(this.bot, this.cursor.targetX(), this.cursor.targetY(), this.cursor.targetZ(), 12.0F, 0.6, sprint);
      }

      return BotPathFollower.Outcome.MOVING;
   }

   private BotNavigator navigator() {
      if (this.navigator == null) {
         this.navigator = new BotNavigator(this.bot);
      }

      return this.navigator;
   }

   void release() {
      this.cursor = null;
      if (this.navigator != null) {
         this.navigator.release();
         this.navigator = null;
      }
   }

   enum Outcome {
      MOVING,
      ARRIVED,
      BLOCKED;
   }
}

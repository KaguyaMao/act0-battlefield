package org.shee33.act0.battlefield.bot.mc;

import java.util.Objects;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import org.shee33.act0.battlefield.bot.PathCursor;

public final class BotNavigator {
   public static final double NODE_ARRIVE_RADIUS = 0.8;
   private final BotPlayer bot;
   @Nullable
   private ShadowMob shadow;
   @Nullable
   private GroundPathNavigation navigation;
   @Nullable
   private ServerLevel boundLevel;

   public BotNavigator(BotPlayer bot) {
      this.bot = Objects.requireNonNull(bot, "bot");
   }

   @Nullable
   public PathCursor computePath(BlockPos goal) {
      GroundPathNavigation nav = this.navigation();
      ShadowMob mob = this.shadow;
      if (nav != null && mob != null) {
         mob.moveTo(this.bot.getX(), this.bot.getY(), this.bot.getZ(), this.bot.getYRot(), this.bot.getXRot());
         mob.setOnGround(true);
         Path path = nav.createPath(goal, 1);
         if (path != null && path.getNodeCount() != 0) {
            int count = path.getNodeCount();
            double[] xs = new double[count];
            double[] ys = new double[count];
            double[] zs = new double[count];

            for (int i = 0; i < count; i++) {
               Node node = path.getNode(i);
               xs[i] = node.x + 0.5;
               ys[i] = node.y;
               zs[i] = node.z + 0.5;
            }

            return new PathCursor(xs, ys, zs, 0.8, path.canReach());
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public void release() {
      this.shadow = null;
      this.navigation = null;
      this.boundLevel = null;
   }

   @Nullable
   private GroundPathNavigation navigation() {
      ServerLevel level = this.bot.serverLevel();
      if (this.navigation != null && this.boundLevel == level) {
         return this.navigation;
      }

      this.shadow = new ShadowMob(level);
      this.navigation = new GroundPathNavigation(this.shadow, level);
      this.navigation.setCanOpenDoors(true);
      this.navigation.setCanPassDoors(true);
      this.boundLevel = level;
      return this.navigation;
   }
}

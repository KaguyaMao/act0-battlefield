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
         mob.m_7678_(this.bot.m_20185_(), this.bot.m_20186_(), this.bot.m_20189_(), this.bot.m_146908_(), this.bot.m_146909_());
         mob.m_6853_(true);
         Path path = nav.m_7864_(goal, 1);
         if (path != null && path.m_77398_() != 0) {
            int count = path.m_77398_();
            double[] xs = new double[count];
            double[] ys = new double[count];
            double[] zs = new double[count];

            for (int i = 0; i < count; i++) {
               Node node = path.m_77375_(i);
               xs[i] = node.f_77271_ + 0.5;
               ys[i] = node.f_77272_;
               zs[i] = node.f_77273_ + 0.5;
            }

            return new PathCursor(xs, ys, zs, 0.8, path.m_77403_());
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
      ServerLevel level = this.bot.m_284548_();
      if (this.navigation != null && this.boundLevel == level) {
         return this.navigation;
      }

      this.shadow = new ShadowMob(level);
      this.navigation = new GroundPathNavigation(this.shadow, level);
      this.navigation.m_26477_(true);
      this.navigation.m_148214_(true);
      this.boundLevel = level;
      return this.navigation;
   }
}

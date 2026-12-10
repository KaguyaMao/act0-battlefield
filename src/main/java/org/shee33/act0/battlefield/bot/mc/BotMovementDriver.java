package org.shee33.act0.battlefield.bot.mc;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.shee33.act0.battlefield.bot.Steering;

public final class BotMovementDriver {
   private static final float FORWARD_GATE_DEGREES = 60.0F;
   private static final float FULL_FORWARD = 1.0F;
   private static final double BLOCKED_SPEED = 0.02;

   private BotMovementDriver() {
   }

   public static boolean driveTo(BotPlayer bot, double tx, double ty, double tz, float turnRate, double arriveRadius, boolean sprint) {
      double dx = tx - bot.m_20185_();
      double dz = tz - bot.m_20189_();
      double horizontal = Math.sqrt(dx * dx + dz * dz);
      if (horizontal <= arriveRadius) {
         halt(bot);
         return true;
      } else {
         float desiredYaw = Steering.yawToward(dx, dz);
         float newYaw = Steering.turnToward(bot.m_146908_(), desiredYaw, turnRate);
         applyYaw(bot, newYaw);
         float desiredPitch = Steering.pitchToward(ty - bot.m_20188_(), horizontal);
         bot.m_146926_(Steering.turnToward(bot.m_146909_(), desiredPitch, turnRate));
         applySpeed(bot, sprint);
         boolean facingTarget = Steering.angleBetween(newYaw, desiredYaw) <= 60.0F;
         bot.f_20902_ = facingTarget ? 1.0F : 0.0F;
         bot.f_20900_ = 0.0F;
         bot.m_6862_(shouldJump(bot));
         return false;
      }
   }

   private static boolean shouldJump(BotPlayer bot) {
      if (bot.f_19862_ && bot.m_20096_()) {
         Vec3 velocity = bot.m_20184_();
         return Math.sqrt(velocity.f_82479_ * velocity.f_82479_ + velocity.f_82481_ * velocity.f_82481_) < 0.02;
      } else {
         return false;
      }
   }

   public static void driveRelative(BotPlayer bot, double dirX, double dirZ, boolean sprint) {
      Steering.MoveInput input = Steering.moveInput(dirX, dirZ, bot.m_146908_());
      if (input.equals(Steering.MoveInput.ZERO)) {
         halt(bot);
      } else {
         applySpeed(bot, sprint && input.forward() > 0.8F);
         bot.f_20902_ = input.forward();
         bot.f_20900_ = input.strafe();
         bot.m_6862_(shouldJump(bot));
      }
   }

   private static void applySpeed(BotPlayer bot, boolean sprinting) {
      bot.m_6858_(sprinting);
      bot.m_7910_((float)bot.m_21133_(Attributes.f_22279_));
   }

   public static void halt(BotPlayer bot) {
      bot.f_20902_ = 0.0F;
      bot.f_20900_ = 0.0F;
      bot.m_6862_(false);
      applySpeed(bot, false);
   }

   private static void applyYaw(BotPlayer bot, float yaw) {
      bot.m_146922_(yaw);
      bot.m_5616_(yaw);
      bot.m_5618_(yaw);
   }
}

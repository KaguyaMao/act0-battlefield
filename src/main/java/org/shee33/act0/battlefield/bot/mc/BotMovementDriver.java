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
      double dx = tx - bot.getX();
      double dz = tz - bot.getZ();
      double horizontal = Math.sqrt(dx * dx + dz * dz);
      if (horizontal <= arriveRadius) {
         halt(bot);
         return true;
      } else {
         float desiredYaw = Steering.yawToward(dx, dz);
         float newYaw = Steering.turnToward(bot.getYRot(), desiredYaw, turnRate);
         applyYaw(bot, newYaw);
         float desiredPitch = Steering.pitchToward(ty - bot.getEyeY(), horizontal);
         bot.setXRot(Steering.turnToward(bot.getXRot(), desiredPitch, turnRate));
         applySpeed(bot, sprint);
         boolean facingTarget = Steering.angleBetween(newYaw, desiredYaw) <= 60.0F;
         bot.zza = facingTarget ? 1.0F : 0.0F;
         bot.xxa = 0.0F;
         bot.setJumping(shouldJump(bot));
         return false;
      }
   }

   private static boolean shouldJump(BotPlayer bot) {
      if (bot.horizontalCollision && bot.onGround()) {
         Vec3 velocity = bot.getDeltaMovement();
         return Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z) < 0.02;
      } else {
         return false;
      }
   }

   public static void driveRelative(BotPlayer bot, double dirX, double dirZ, boolean sprint) {
      Steering.MoveInput input = Steering.moveInput(dirX, dirZ, bot.getYRot());
      if (input.equals(Steering.MoveInput.ZERO)) {
         halt(bot);
      } else {
         applySpeed(bot, sprint && input.forward() > 0.8F);
         bot.zza = input.forward();
         bot.xxa = input.strafe();
         bot.setJumping(shouldJump(bot));
      }
   }

   private static void applySpeed(BotPlayer bot, boolean sprinting) {
      bot.setSprinting(sprinting);
      bot.setSpeed((float)bot.getAttributeValue(Attributes.MOVEMENT_SPEED));
   }

   public static void halt(BotPlayer bot) {
      bot.zza = 0.0F;
      bot.xxa = 0.0F;
      bot.setJumping(false);
      applySpeed(bot, false);
   }

   private static void applyYaw(BotPlayer bot, float yaw) {
      bot.setYRot(yaw);
      bot.setYHeadRot(yaw);
      bot.setYBodyRot(yaw);
   }
}

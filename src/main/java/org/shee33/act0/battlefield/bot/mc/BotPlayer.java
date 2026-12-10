package org.shee33.act0.battlefield.bot.mc;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

public final class BotPlayer extends ServerPlayer {
   private static final int CHUNK_FOLLOW_INTERVAL_TICKS = 10;
   private static final int DEATH_RECOVERY_DELAY_TICKS = 2;
   private int ticksAtZeroHealth;
   private float headYawOffset;

   public BotPlayer(MinecraftServer server, ServerLevel level, GameProfile profile) {
      super(server, level, profile);
   }

   private void recoverIfDown() {
      if (this.getHealth() > 0.0F) {
         this.ticksAtZeroHealth = 0;
      } else if (++this.ticksAtZeroHealth > 2) {
         this.ticksAtZeroHealth = 0;
         this.setHealth(this.getMaxHealth());
         this.deathTime = 0;
         this.dead = false;
      }
   }

   public void tick() {
      super.tick();
      if (this.connection != null) {
         this.doTick();
         this.recoverIfDown();
         if (this.tickCount % 10 == 0) {
            this.connection.resetPosition();
            this.serverLevel().getChunkSource().move(this);
         }

         this.applyHeadYawOffset();
      }
   }

   private void applyHeadYawOffset() {
      if (this.headYawOffset != 0.0F) {
         this.setYHeadRot(Mth.wrapDegrees(this.getYRot() + this.headYawOffset));
         this.headYawOffset = 0.0F;
      }
   }

   public void setHeadYawOffset(float degrees) {
      this.headYawOffset = degrees;
   }
}

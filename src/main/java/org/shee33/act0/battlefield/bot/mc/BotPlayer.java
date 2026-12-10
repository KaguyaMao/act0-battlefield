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
      if (this.m_21223_() > 0.0F) {
         this.ticksAtZeroHealth = 0;
      } else if (++this.ticksAtZeroHealth > 2) {
         this.ticksAtZeroHealth = 0;
         this.m_21153_(this.m_21233_());
         this.f_20919_ = 0;
         this.f_20890_ = false;
      }
   }

   public void m_8119_() {
      super.m_8119_();
      if (this.f_8906_ != null) {
         this.m_9240_();
         this.recoverIfDown();
         if (this.f_19797_ % 10 == 0) {
            this.f_8906_.m_9953_();
            this.m_284548_().m_7726_().m_8385_(this);
         }

         this.applyHeadYawOffset();
      }
   }

   private void applyHeadYawOffset() {
      if (this.headYawOffset != 0.0F) {
         this.m_5616_(Mth.m_14177_(this.m_146908_() + this.headYawOffset));
         this.headYawOffset = 0.0F;
      }
   }

   public void setHeadYawOffset(float degrees) {
      this.headYawOffset = degrees;
   }
}

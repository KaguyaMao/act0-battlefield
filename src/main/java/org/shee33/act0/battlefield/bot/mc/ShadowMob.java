package org.shee33.act0.battlefield.bot.mc;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

final class ShadowMob extends PathfinderMob {
   static final double NAV_RANGE = 48.0;

   ShadowMob(ServerLevel level) {
      super(EntityType.f_20501_, level);
      this.m_21557_(true);
      AttributeInstance followRange = this.m_21051_(Attributes.f_22277_);
      if (followRange != null) {
         followRange.m_22100_(48.0);
      }
   }

   protected void m_8099_() {
   }
}

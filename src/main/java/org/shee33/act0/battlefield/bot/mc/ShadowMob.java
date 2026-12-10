package org.shee33.act0.battlefield.bot.mc;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

final class ShadowMob extends PathfinderMob {
   static final double NAV_RANGE = 48.0;

   ShadowMob(ServerLevel level) {
      super(EntityType.ZOMBIE, level);
      this.setNoAi(true);
      AttributeInstance followRange = this.getAttribute(Attributes.FOLLOW_RANGE);
      if (followRange != null) {
         followRange.setBaseValue(48.0);
      }
   }

   protected void registerGoals() {
   }
}

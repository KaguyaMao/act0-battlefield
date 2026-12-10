package org.shee33.act0.battlefield.match;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;

final class EscapeBoundaryPenalty {
   private EscapeBoundaryPenalty() {
   }

   static void killDesertion(ServerPlayer player) {
      player.m_6469_(desertionSource(player), Float.MAX_VALUE);
      if (player.m_6084_()) {
         player.m_6074_();
      }
   }

   private static DamageSource desertionSource(ServerPlayer player) {
      try {
         ResourceKey<DamageType> key = ResourceKey.m_135785_(Registries.f_268580_, new ResourceLocation("act0_battlefield", "desertion"));
         return new DamageSource(player.m_284548_().m_9598_().m_175515_(Registries.f_268580_).m_246971_(key));
      } catch (Throwable t) {
         return player.m_269291_().m_287172_();
      }
   }
}

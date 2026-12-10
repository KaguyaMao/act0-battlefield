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
      player.hurt(desertionSource(player), Float.MAX_VALUE);
      if (player.isAlive()) {
         player.kill();
      }
   }

   private static DamageSource desertionSource(ServerPlayer player) {
      try {
         ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("act0_battlefield", "desertion"));
         return new DamageSource(player.serverLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
      } catch (Throwable t) {
         return player.damageSources().genericKill();
      }
   }
}

package org.shee33.act0.battlefield.match;

import java.util.List;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class GlowSync {
   private static final EntityDataAccessor<Byte> SHARED_FLAGS = new EntityDataAccessor(0, EntityDataSerializers.BYTE);
   private static final int FLAG_ON_FIRE = 0;
   private static final int FLAG_CROUCHING = 1;
   private static final int FLAG_SPRINTING = 3;
   private static final int FLAG_SWIMMING = 4;
   private static final int FLAG_INVISIBLE = 5;
   private static final int FLAG_GLOWING = 6;
   private static final int FLAG_FALL_FLYING = 7;

   private GlowSync() {
   }

   public static void showGlowTo(ServerPlayer viewer, Entity target) {
      sendSharedFlags(viewer, target, true);
   }

   public static void hideGlowFrom(ServerPlayer viewer, Entity target) {
      sendSharedFlags(viewer, target, false);
   }

   private static void sendSharedFlags(ServerPlayer viewer, Entity target, boolean glow) {
      if (viewer != null && target != null) {
         byte flags = baseFlags(target);
         flags = setBit(flags, 6, glow || target.hasGlowingTag());
         DataValue<Byte> value = DataValue.create(SHARED_FLAGS, flags);
         viewer.connection.send(new ClientboundSetEntityDataPacket(target.getId(), List.of(value)));
      }
   }

   private static byte baseFlags(Entity e) {
      byte flags = 0;
      flags = setBit(flags, 0, e.isOnFire());
      flags = setBit(flags, 1, e.isCrouching());
      flags = setBit(flags, 3, e.isSprinting());
      flags = setBit(flags, 4, e.isSwimming());
      flags = setBit(flags, 5, e.isInvisible());
      if (e instanceof LivingEntity living) {
         flags = setBit(flags, 7, living.isFallFlying());
      }

      return flags;
   }

   private static byte setBit(byte base, int bit, boolean on) {
      return on ? (byte)(base | 1 << bit) : (byte)(base & ~(1 << bit));
   }
}

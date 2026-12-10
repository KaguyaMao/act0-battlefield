package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientMinimapEvents;

public final class DamageDirectionPacket {
   private final float bearingRad;

   public DamageDirectionPacket(float bearingRad) {
      this.bearingRad = bearingRad;
   }

   public static void encode(DamageDirectionPacket msg, FriendlyByteBuf buf) {
      buf.writeFloat(msg.bearingRad);
   }

   public static DamageDirectionPacket decode(FriendlyByteBuf buf) {
      return new DamageDirectionPacket(buf.readFloat());
   }

   public static void handle(DamageDirectionPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientMinimapEvents.onDamageFrom(msg.bearingRad)));
      context.setPacketHandled(true);
   }
}

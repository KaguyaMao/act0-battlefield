package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientMinimapEvents;

public final class SyncPingPacket {
   private final double x;
   private final double z;

   public SyncPingPacket(double x, double z) {
      this.x = x;
      this.z = z;
   }

   public static void encode(SyncPingPacket msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.x);
      buf.writeDouble(msg.z);
   }

   public static SyncPingPacket decode(FriendlyByteBuf buf) {
      return new SyncPingPacket(buf.readDouble(), buf.readDouble());
   }

   public static void handle(SyncPingPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientMinimapEvents.onPing(msg.x, msg.z)));
      context.setPacketHandled(true);
   }
}

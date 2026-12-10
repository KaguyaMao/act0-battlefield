package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientMatchStartFx;

public final class SyncMatchStartFxPacket {
   public static void encode(SyncMatchStartFxPacket msg, FriendlyByteBuf buf) {
   }

   public static SyncMatchStartFxPacket decode(FriendlyByteBuf buf) {
      return new SyncMatchStartFxPacket();
   }

   public static void handle(SyncMatchStartFxPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientMatchStartFx.trigger()));
      context.setPacketHandled(true);
   }
}

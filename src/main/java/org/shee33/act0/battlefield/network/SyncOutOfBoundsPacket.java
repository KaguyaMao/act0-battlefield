package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientOutOfBounds;

public final class SyncOutOfBoundsPacket {
   private final boolean active;
   private final int remainingSeconds;
   private final int totalSeconds;

   public SyncOutOfBoundsPacket(boolean active, int remainingSeconds, int totalSeconds) {
      this.active = active;
      this.remainingSeconds = remainingSeconds;
      this.totalSeconds = totalSeconds;
   }

   public static void encode(SyncOutOfBoundsPacket msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.active);
      buf.writeVarInt(msg.remainingSeconds);
      buf.writeVarInt(msg.totalSeconds);
   }

   public static SyncOutOfBoundsPacket decode(FriendlyByteBuf buf) {
      return new SyncOutOfBoundsPacket(buf.readBoolean(), buf.readVarInt(), buf.readVarInt());
   }

   public static void handle(SyncOutOfBoundsPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(
         () -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientOutOfBounds.update(msg.active, msg.remainingSeconds, msg.totalSeconds))
      );
      context.setPacketHandled(true);
   }
}

package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientHitFeedback;

public final class HitFeedbackPacket {
   private final boolean kill;

   public HitFeedbackPacket(boolean kill) {
      this.kill = kill;
   }

   public static void encode(HitFeedbackPacket msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.kill);
   }

   public static HitFeedbackPacket decode(FriendlyByteBuf buf) {
      return new HitFeedbackPacket(buf.readBoolean());
   }

   public static void handle(HitFeedbackPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHitFeedback.trigger(msg.kill)));
      context.setPacketHandled(true);
   }
}

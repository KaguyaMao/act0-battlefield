package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientDownedFeedback;

public final class DownedFeedbackPacket {
   private final byte kind;
   private final String payload;

   public DownedFeedbackPacket(byte kind, String payload) {
      this.kind = kind;
      this.payload = payload != null ? payload : "";
   }

   public static void encode(DownedFeedbackPacket msg, FriendlyByteBuf buf) {
      buf.writeByte(msg.kind);
      buf.m_130070_(msg.payload);
   }

   public static DownedFeedbackPacket decode(FriendlyByteBuf buf) {
      return new DownedFeedbackPacket(buf.readByte(), buf.m_130277_());
   }

   public static void handle(DownedFeedbackPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
         if (msg.kind == 1) {
            ClientDownedFeedback.triggerRevived(msg.payload);
         } else if (msg.kind == 2) {
            ClientDownedFeedback.clear();
         } else {
            ClientDownedFeedback.triggerDowned();
         }
      }));
      context.setPacketHandled(true);
   }
}

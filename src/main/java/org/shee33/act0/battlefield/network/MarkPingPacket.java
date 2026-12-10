package org.shee33.act0.battlefield.network;

import com.mojang.logging.LogUtils;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.slf4j.Logger;

public final class MarkPingPacket {
   private static final Logger LOGGER = LogUtils.getLogger();
   private final double x;
   private final double z;

   public MarkPingPacket(double x, double z) {
      this.x = x;
      this.z = z;
   }

   public static void encode(MarkPingPacket msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.x);
      buf.writeDouble(msg.z);
   }

   public static MarkPingPacket decode(FriendlyByteBuf buf) {
      return new MarkPingPacket(buf.readDouble(), buf.readDouble());
   }

   public static void handle(MarkPingPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            try {
               Act0Battlefield.manager().markPing(player, msg.x, msg.z);
            } catch (Throwable t) {
               LOGGER.warn("MarkPingPacket handler failed for {}", player.getGameProfile().getName(), t);
            }
         }
      });
      context.setPacketHandled(true);
   }
}

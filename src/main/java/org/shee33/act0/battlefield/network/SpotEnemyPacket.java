package org.shee33.act0.battlefield.network;

import com.mojang.logging.LogUtils;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.slf4j.Logger;

public final class SpotEnemyPacket {
   private static final Logger LOGGER = LogUtils.getLogger();
   private final int targetId;

   public SpotEnemyPacket(int targetId) {
      this.targetId = targetId;
   }

   public static void encode(SpotEnemyPacket msg, FriendlyByteBuf buf) {
      buf.writeVarInt(msg.targetId);
   }

   public static SpotEnemyPacket decode(FriendlyByteBuf buf) {
      return new SpotEnemyPacket(buf.readVarInt());
   }

   public static void handle(SpotEnemyPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            try {
               Act0Battlefield.manager().spotEnemy(player, msg.targetId);
            } catch (Throwable t) {
               LOGGER.warn("SpotEnemyPacket handler failed for {}", player.getGameProfile().getName(), t);
            }
         }
      });
      context.setPacketHandled(true);
   }
}

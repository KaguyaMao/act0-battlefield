package org.shee33.act0.battlefield.network;

import com.mojang.logging.LogUtils;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.slf4j.Logger;

public final class ReviveHeartbeatPacket {
   private static final Logger LOGGER = LogUtils.getLogger();
   private final int targetEntityId;
   private final boolean active;

   public ReviveHeartbeatPacket(int targetEntityId, boolean active) {
      this.targetEntityId = targetEntityId;
      this.active = active;
   }

   public static void encode(ReviveHeartbeatPacket msg, FriendlyByteBuf buf) {
      buf.writeVarInt(msg.targetEntityId);
      buf.writeBoolean(msg.active);
   }

   public static ReviveHeartbeatPacket decode(FriendlyByteBuf buf) {
      int targetEntityId = buf.readVarInt();
      boolean active = buf.readBoolean();
      return new ReviveHeartbeatPacket(targetEntityId, active);
   }

   public static void handle(ReviveHeartbeatPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            try {
               Act0Battlefield.manager().handleReviveHeartbeat(player, msg.targetEntityId, msg.active);
               Act0Battlefield.BREAKTHROUGH_MANAGER.handleReviveHeartbeat(player, msg.targetEntityId, msg.active);
            } catch (Throwable t) {
               LOGGER.warn("ReviveHeartbeatPacket handler failed for {}", player.getGameProfile().getName(), t);
            }
         }
      });
      context.setPacketHandled(true);
   }
}

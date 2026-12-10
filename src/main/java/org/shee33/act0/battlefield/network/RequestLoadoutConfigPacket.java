package org.shee33.act0.battlefield.network;

import com.mojang.logging.LogUtils;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.loadout.LoadoutConfigService;
import org.slf4j.Logger;

public final class RequestLoadoutConfigPacket {
   private static final Logger LOGGER = LogUtils.getLogger();
   private final String mapName;

   public RequestLoadoutConfigPacket(String mapName) {
      this.mapName = mapName != null ? mapName : "";
   }

   public static void encode(RequestLoadoutConfigPacket msg, FriendlyByteBuf buf) {
      buf.writeUtf(msg.mapName);
   }

   public static RequestLoadoutConfigPacket decode(FriendlyByteBuf buf) {
      return new RequestLoadoutConfigPacket(buf.readUtf());
   }

   public static void handle(RequestLoadoutConfigPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            try {
               LoadoutConfigService.sendSnapshot(player, msg.mapName);
            } catch (Throwable t) {
               LOGGER.warn("RequestLoadoutConfigPacket handler failed for {}", player.getGameProfile().getName(), t);
            }
         }
      });
      context.setPacketHandled(true);
   }
}

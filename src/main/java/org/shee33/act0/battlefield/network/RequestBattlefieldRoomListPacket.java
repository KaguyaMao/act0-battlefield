package org.shee33.act0.battlefield.network;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.Act0Battlefield;

public final class RequestBattlefieldRoomListPacket {
   public static void encode(RequestBattlefieldRoomListPacket msg, FriendlyByteBuf buf) {
   }

   public static RequestBattlefieldRoomListPacket decode(FriendlyByteBuf buf) {
      return new RequestBattlefieldRoomListPacket();
   }

   public static void handle(RequestBattlefieldRoomListPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            MinecraftServer server = player.m_20194_();
            if (server != null) {
               List<BattlefieldRoomDto> rows = Act0Battlefield.snapshotAllRooms(server, player.m_20148_());
               BattlefieldNetwork.sendRoomList(player, rows);
            }
         }
      });
      context.setPacketHandled(true);
   }
}

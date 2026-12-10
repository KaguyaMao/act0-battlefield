package org.shee33.act0.battlefield.network;

import com.mojang.logging.LogUtils;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.slf4j.Logger;

public final class SquadActionPacket {
   public static final int KIND_TOGGLE_LOCK = 0;
   public static final int KIND_LEAVE = 1;
   public static final int KIND_JOIN = 2;
   private static final Logger LOGGER = LogUtils.getLogger();
   private final int kind;
   private final int targetSquadId;

   public SquadActionPacket(int kind, int targetSquadId) {
      this.kind = kind;
      this.targetSquadId = targetSquadId;
   }

   public static void encode(SquadActionPacket msg, FriendlyByteBuf buf) {
      buf.writeVarInt(msg.kind);
      buf.writeVarInt(msg.targetSquadId);
   }

   public static SquadActionPacket decode(FriendlyByteBuf buf) {
      return new SquadActionPacket(buf.readVarInt(), buf.readVarInt());
   }

   public static void handle(SquadActionPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            try {
               if (!Act0Battlefield.manager().handleSquadAction(player, msg.kind, msg.targetSquadId)) {
                  Act0Battlefield.BREAKTHROUGH_MANAGER.handleSquadAction(player, msg.kind, msg.targetSquadId);
               }
            } catch (Throwable t) {
               LOGGER.warn("{}squad action failed: {}", "[ACT/0/Battlefield] ", t.toString());
            }
         }
      });
      context.setPacketHandled(true);
   }
}

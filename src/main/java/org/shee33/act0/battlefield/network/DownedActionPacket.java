package org.shee33.act0.battlefield.network;

import com.mojang.logging.LogUtils;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.slf4j.Logger;

public final class DownedActionPacket {
   private static final Logger LOGGER = LogUtils.getLogger();
   private final DownedActionPacket.Action action;

   public DownedActionPacket(DownedActionPacket.Action action) {
      this.action = action;
   }

   public static void encode(DownedActionPacket msg, FriendlyByteBuf buf) {
      buf.writeEnum(msg.action);
   }

   public static DownedActionPacket decode(FriendlyByteBuf buf) {
      int ordinal = buf.readVarInt();
      DownedActionPacket.Action[] actions = DownedActionPacket.Action.values();
      DownedActionPacket.Action action = ordinal >= 0 && ordinal < actions.length ? actions[ordinal] : DownedActionPacket.Action.GIVE_UP;
      return new DownedActionPacket(action);
   }

   public static void handle(DownedActionPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            try {
               Act0Battlefield.manager().handleDownedAction(player, msg.action);
               Act0Battlefield.BREAKTHROUGH_MANAGER.handleDownedAction(player, msg.action);
            } catch (Throwable t) {
               LOGGER.warn("DownedActionPacket handler failed for {}", player.getGameProfile().getName(), t);
            }
         }
      });
      context.setPacketHandled(true);
   }

   public enum Action {
      CALL_HELP,
      GIVE_UP;
   }
}

package org.shee33.act0.battlefield.network;

import com.mojang.logging.LogUtils;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.slf4j.Logger;

public final class ActionPacket {
   private static final Logger LOGGER = LogUtils.getLogger();
   private final ActionPacket.Action action;

   public ActionPacket(ActionPacket.Action action) {
      this.action = action;
   }

   public static void encode(ActionPacket msg, FriendlyByteBuf buf) {
      buf.writeEnum(msg.action);
   }

   public static ActionPacket decode(FriendlyByteBuf buf) {
      int ordinal = buf.readVarInt();
      ActionPacket.Action[] actions = ActionPacket.Action.values();
      ActionPacket.Action action = ordinal >= 0 && ordinal < actions.length ? actions[ordinal] : ActionPacket.Action.REFRESH;
      return new ActionPacket(action);
   }

   public static void handle(ActionPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            try {
               Act0Battlefield.manager().handleAction(player, msg.action);
            } catch (Throwable t) {
               LOGGER.warn("ActionPacket handler failed for {}", player.getGameProfile().getName(), t);
            }
         }
      });
      context.setPacketHandled(true);
   }

   public enum Action {
      JOIN,
      LEAVE,
      START,
      STOP,
      OPEN,
      REFRESH;
   }
}

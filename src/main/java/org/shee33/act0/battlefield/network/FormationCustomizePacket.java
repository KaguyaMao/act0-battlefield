package org.shee33.act0.battlefield.network;

import com.mojang.logging.LogUtils;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.match.MatchFormationSession;
import org.slf4j.Logger;

/**
 * Client → server: BF4 customize actions on the viewer's own formation.
 * PICK sets one slot (option id, or {@code "-"} to empty an optional slot); RESET restores a
 * class's defaults. Picking the class to deploy as reuses {@link LoadoutSelectClassPacket}, which
 * the match only honours on the deploy screen.
 */
public final class FormationCustomizePacket {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final int MAX_ID = 64;

   public enum Action {
      PICK,
      RESET
   }

   private final Action action;
   private final String classId;
   private final String slotId;
   private final String optionId;

   public FormationCustomizePacket(Action action, String classId, String slotId, String optionId) {
      this.action = action;
      this.classId = classId == null ? "" : classId;
      this.slotId = slotId == null ? "" : slotId;
      this.optionId = optionId == null ? "" : optionId;
   }

   public static void encode(FormationCustomizePacket msg, FriendlyByteBuf buf) {
      buf.writeEnum(msg.action);
      buf.writeUtf(msg.classId, MAX_ID);
      buf.writeUtf(msg.slotId, MAX_ID);
      buf.writeUtf(msg.optionId, MAX_ID);
   }

   public static FormationCustomizePacket decode(FriendlyByteBuf buf) {
      return new FormationCustomizePacket(buf.readEnum(Action.class), buf.readUtf(MAX_ID), buf.readUtf(MAX_ID), buf.readUtf(MAX_ID));
   }

   public static void handle(FormationCustomizePacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player == null) {
            return;
         }

         try {
            MatchFormationSession session = MatchFormationSession.forPlayer(player.getUUID());
            if (session == null) {
               return;
            }

            switch (msg.action) {
               case PICK -> session.handlePick(player, msg.classId, msg.slotId, msg.optionId);
               case RESET -> session.handleReset(player, msg.classId);
            }
         } catch (Throwable t) {
            LOGGER.warn("FormationCustomizePacket handler failed for {}", player.getGameProfile().getName(), t);
         }
      });
      context.setPacketHandled(true);
   }
}

package org.shee33.act0.battlefield.network;

import com.mojang.logging.LogUtils;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.match.MatchFormationSession;
import org.slf4j.Logger;

/** Client → server: vote for a formation card. The server re-checks side, stage and candidacy. */
public final class FormationVotePacket {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final int MAX_ID = 64;
   private final String formationId;

   public FormationVotePacket(String formationId) {
      this.formationId = formationId == null ? "" : formationId;
   }

   public static void encode(FormationVotePacket msg, FriendlyByteBuf buf) {
      buf.writeUtf(msg.formationId, MAX_ID);
   }

   public static FormationVotePacket decode(FriendlyByteBuf buf) {
      return new FormationVotePacket(buf.readUtf(MAX_ID));
   }

   public static void handle(FormationVotePacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player == null) {
            return;
         }

         try {
            MatchFormationSession session = MatchFormationSession.forPlayer(player.getUUID());
            if (session != null) {
               session.handleVote(player, msg.formationId);
            }
         } catch (Throwable t) {
            LOGGER.warn("FormationVotePacket handler failed for {}", player.getGameProfile().getName(), t);
         }
      });
      context.setPacketHandled(true);
   }
}

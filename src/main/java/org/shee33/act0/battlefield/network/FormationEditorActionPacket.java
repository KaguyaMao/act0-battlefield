package org.shee33.act0.battlefield.network;

import com.mojang.logging.LogUtils;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.editor.FormationEditorService;
import org.slf4j.Logger;

/** Client → server: an editor action. The server checks operator permission on every one. */
public final class FormationEditorActionPacket {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final int MAX_TEXT = 64;

   public enum Action {
      /** Refresh the list (no screen change). */
      LIST,
      /** Send one formation's JSON for editing. */
      LOAD,
      DELETE,
      RELOAD,
      /** Import the current map's presets of side {@code argument} as formation {@code formationId}. */
      IMPORT_LEGACY
   }

   private final Action action;
   private final String formationId;
   private final String argument;

   public FormationEditorActionPacket(Action action, String formationId, String argument) {
      this.action = action;
      this.formationId = formationId == null ? "" : formationId;
      this.argument = argument == null ? "" : argument;
   }

   public static void encode(FormationEditorActionPacket msg, FriendlyByteBuf buf) {
      buf.writeEnum(msg.action);
      buf.writeUtf(msg.formationId, MAX_TEXT);
      buf.writeUtf(msg.argument, MAX_TEXT);
   }

   public static FormationEditorActionPacket decode(FriendlyByteBuf buf) {
      return new FormationEditorActionPacket(buf.readEnum(Action.class), buf.readUtf(MAX_TEXT), buf.readUtf(MAX_TEXT));
   }

   public static void handle(FormationEditorActionPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player == null) {
            return;
         }

         try {
            FormationEditorService.handleAction(player, msg.action, msg.formationId, msg.argument);
         } catch (Throwable t) {
            LOGGER.warn("FormationEditorActionPacket handler failed for {}", player.getGameProfile().getName(), t);
         }
      });
      context.setPacketHandled(true);
   }
}

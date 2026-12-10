package org.shee33.act0.battlefield.network;

import com.mojang.logging.LogUtils;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.editor.FormationEditorService;
import org.slf4j.Logger;

/** Client → server: a chunk of a formation JSON being saved from the editor. */
public final class FormationEditorUploadPacket {
   private static final Logger LOGGER = LogUtils.getLogger();
   private final FormationEditorChunk chunk;

   public FormationEditorUploadPacket(FormationEditorChunk chunk) {
      this.chunk = chunk;
   }

   public static void encode(FormationEditorUploadPacket msg, FriendlyByteBuf buf) {
      msg.chunk.encode(buf);
   }

   public static FormationEditorUploadPacket decode(FriendlyByteBuf buf) {
      return new FormationEditorUploadPacket(FormationEditorChunk.decode(buf));
   }

   public static void handle(FormationEditorUploadPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player == null) {
            return;
         }

         try {
            FormationEditorService.handleUploadChunk(player, msg.chunk);
         } catch (Throwable t) {
            LOGGER.warn("FormationEditorUploadPacket handler failed for {}", player.getGameProfile().getName(), t);
         }
      });
      context.setPacketHandled(true);
   }
}

package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientFormationEditor;

/** Server → client: a chunk of a formation JSON opened in the editor. */
public final class FormationEditorDocPacket {
   private final FormationEditorChunk chunk;

   public FormationEditorDocPacket(FormationEditorChunk chunk) {
      this.chunk = chunk;
   }

   public static void encode(FormationEditorDocPacket msg, FriendlyByteBuf buf) {
      msg.chunk.encode(buf);
   }

   public static FormationEditorDocPacket decode(FriendlyByteBuf buf) {
      return new FormationEditorDocPacket(FormationEditorChunk.decode(buf));
   }

   public static void handle(FormationEditorDocPacket msg, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFormationEditor.acceptDocChunk(msg.chunk)));
      ctx.get().setPacketHandled(true);
   }
}

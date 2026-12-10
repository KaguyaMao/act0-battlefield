package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientFormationEditor;

/** Server → client: editor list and the outcome of the last action. */
public final class FormationEditorStatePacket {
   private final FormationEditorStateDto state;

   public FormationEditorStatePacket(FormationEditorStateDto state) {
      this.state = state;
   }

   public static void encode(FormationEditorStatePacket msg, FriendlyByteBuf buf) {
      msg.state.encode(buf);
   }

   public static FormationEditorStatePacket decode(FriendlyByteBuf buf) {
      return new FormationEditorStatePacket(FormationEditorStateDto.decode(buf));
   }

   public static void handle(FormationEditorStatePacket msg, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFormationEditor.acceptState(msg.state)));
      ctx.get().setPacketHandled(true);
   }
}

package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientFormationFlow;

/** Server → client: formation flow snapshot (vote, reveal, flow line). */
public final class SyncFormationFlowPacket {
   private final FormationFlowDto dto;

   public SyncFormationFlowPacket(FormationFlowDto dto) {
      this.dto = dto;
   }

   public static void encode(SyncFormationFlowPacket msg, FriendlyByteBuf buf) {
      msg.dto.encode(buf);
   }

   public static SyncFormationFlowPacket decode(FriendlyByteBuf buf) {
      return new SyncFormationFlowPacket(FormationFlowDto.decode(buf));
   }

   public static void handle(SyncFormationFlowPacket msg, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFormationFlow.accept(msg.dto)));
      ctx.get().setPacketHandled(true);
   }
}

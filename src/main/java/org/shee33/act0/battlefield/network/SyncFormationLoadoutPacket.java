package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientFormationLoadout;

/** Server → client: the viewer's formation classes, head-counts and per-slot picks. */
public final class SyncFormationLoadoutPacket {
   private final FormationLoadoutDto dto;

   public SyncFormationLoadoutPacket(FormationLoadoutDto dto) {
      this.dto = dto;
   }

   public static void encode(SyncFormationLoadoutPacket msg, FriendlyByteBuf buf) {
      msg.dto.encode(buf);
   }

   public static SyncFormationLoadoutPacket decode(FriendlyByteBuf buf) {
      return new SyncFormationLoadoutPacket(FormationLoadoutDto.decode(buf));
   }

   public static void handle(SyncFormationLoadoutPacket msg, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFormationLoadout.accept(msg.dto)));
      ctx.get().setPacketHandled(true);
   }
}

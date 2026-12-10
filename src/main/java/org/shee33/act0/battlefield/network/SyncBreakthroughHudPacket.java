package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientBreakthroughHud;

public final class SyncBreakthroughHudPacket {
   private final BreakthroughHudDto dto;

   public SyncBreakthroughHudPacket(BreakthroughHudDto dto) {
      this.dto = dto;
   }

   public static void encode(SyncBreakthroughHudPacket msg, FriendlyByteBuf buf) {
      msg.dto.encode(buf);
   }

   public static SyncBreakthroughHudPacket decode(FriendlyByteBuf buf) {
      return new SyncBreakthroughHudPacket(BreakthroughHudDto.decode(buf));
   }

   public static void handle(SyncBreakthroughHudPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientBreakthroughHud.accept(msg.dto)));
      context.setPacketHandled(true);
   }
}

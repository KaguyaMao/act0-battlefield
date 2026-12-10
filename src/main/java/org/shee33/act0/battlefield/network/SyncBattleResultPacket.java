package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientBattleResult;

public final class SyncBattleResultPacket {
   private final BattleResultDto result;

   public SyncBattleResultPacket(BattleResultDto result) {
      this.result = result;
   }

   public static void encode(SyncBattleResultPacket msg, FriendlyByteBuf buf) {
      msg.result.encode(buf);
   }

   public static SyncBattleResultPacket decode(FriendlyByteBuf buf) {
      return new SyncBattleResultPacket(BattleResultDto.decode(buf));
   }

   public static void handle(SyncBattleResultPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientBattleResult.open(msg.result)));
      context.setPacketHandled(true);
   }
}

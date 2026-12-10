package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientBattlefieldRoomList;

public final class OpenBattlefieldBrowserPacket {
   public static void encode(OpenBattlefieldBrowserPacket msg, FriendlyByteBuf buf) {
   }

   public static OpenBattlefieldBrowserPacket decode(FriendlyByteBuf buf) {
      return new OpenBattlefieldBrowserPacket();
   }

   public static void handle(OpenBattlefieldBrowserPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientBattlefieldRoomList::openBrowser));
      context.setPacketHandled(true);
   }
}

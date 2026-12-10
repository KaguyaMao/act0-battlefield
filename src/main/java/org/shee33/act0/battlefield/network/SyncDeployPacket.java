package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientDeployStatus;

public final class SyncDeployPacket {
   private final boolean open;
   private final DeployStatusDto status;

   public SyncDeployPacket(boolean open, DeployStatusDto status) {
      this.open = open;
      this.status = status;
   }

   public static void encode(SyncDeployPacket msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.open);
      msg.status.encode(buf);
   }

   public static SyncDeployPacket decode(FriendlyByteBuf buf) {
      return new SyncDeployPacket(buf.readBoolean(), DeployStatusDto.decode(buf));
   }

   public static void handle(SyncDeployPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientDeployStatus.accept(msg.open, msg.status)));
      context.setPacketHandled(true);
   }
}

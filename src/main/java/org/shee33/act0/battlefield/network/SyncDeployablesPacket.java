package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientDeployables;

public final class SyncDeployablesPacket {
   private final List<DeployableDto> deployables;

   public SyncDeployablesPacket(List<DeployableDto> deployables) {
      this.deployables = deployables;
   }

   public static void encode(SyncDeployablesPacket msg, FriendlyByteBuf buf) {
      buf.writeVarInt(msg.deployables.size());

      for (DeployableDto d : msg.deployables) {
         d.encode(buf);
      }
   }

   public static SyncDeployablesPacket decode(FriendlyByteBuf buf) {
      int n = buf.readVarInt();
      List<DeployableDto> list = new ArrayList<>(n);

      for (int i = 0; i < n; i++) {
         list.add(DeployableDto.decode(buf));
      }

      return new SyncDeployablesPacket(list);
   }

   public static void handle(SyncDeployablesPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientDeployables.accept(msg.deployables)));
      context.setPacketHandled(true);
   }
}

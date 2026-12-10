package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientDeployFx;
import org.shee33.act0.battlefield.client.ClientDownedFeedback;
import org.shee33.act0.battlefield.client.DeployConfirmFx;

public final class DeploySpawnFxPacket {
   private final String pointLabel;

   public DeploySpawnFxPacket(String pointLabel) {
      this.pointLabel = pointLabel;
   }

   public static void encode(DeploySpawnFxPacket msg, FriendlyByteBuf buf) {
      buf.m_130070_(msg.pointLabel);
   }

   public static DeploySpawnFxPacket decode(FriendlyByteBuf buf) {
      return new DeploySpawnFxPacket(buf.m_130277_());
   }

   public static void handle(DeploySpawnFxPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
         ClientDownedFeedback.clear();
         DeployConfirmFx.onLanded();
         ClientDeployFx.trigger(msg.pointLabel);
      }));
      context.setPacketHandled(true);
   }
}

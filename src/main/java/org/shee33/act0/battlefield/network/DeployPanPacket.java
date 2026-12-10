package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientDeployPan;

public final class DeployPanPacket {
   private final double startX;
   private final double startY;
   private final double startZ;
   private final float startYaw;
   private final float startPitch;
   private final double endX;
   private final double endY;
   private final double endZ;
   private final float endYaw;
   private final float endPitch;
   private final int durationTicks;

   public DeployPanPacket(
      double startX,
      double startY,
      double startZ,
      float startYaw,
      float startPitch,
      double endX,
      double endY,
      double endZ,
      float endYaw,
      float endPitch,
      int durationTicks
   ) {
      this.startX = startX;
      this.startY = startY;
      this.startZ = startZ;
      this.startYaw = startYaw;
      this.startPitch = startPitch;
      this.endX = endX;
      this.endY = endY;
      this.endZ = endZ;
      this.endYaw = endYaw;
      this.endPitch = endPitch;
      this.durationTicks = durationTicks;
   }

   public static void encode(DeployPanPacket msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.startX);
      buf.writeDouble(msg.startY);
      buf.writeDouble(msg.startZ);
      buf.writeFloat(msg.startYaw);
      buf.writeFloat(msg.startPitch);
      buf.writeDouble(msg.endX);
      buf.writeDouble(msg.endY);
      buf.writeDouble(msg.endZ);
      buf.writeFloat(msg.endYaw);
      buf.writeFloat(msg.endPitch);
      buf.writeVarInt(msg.durationTicks);
   }

   public static DeployPanPacket decode(FriendlyByteBuf buf) {
      double startX = buf.readDouble();
      double startY = buf.readDouble();
      double startZ = buf.readDouble();
      float startYaw = buf.readFloat();
      float startPitch = buf.readFloat();
      double endX = buf.readDouble();
      double endY = buf.readDouble();
      double endZ = buf.readDouble();
      float endYaw = buf.readFloat();
      float endPitch = buf.readFloat();
      int durationTicks = buf.readVarInt();
      return new DeployPanPacket(startX, startY, startZ, startYaw, startPitch, endX, endY, endZ, endYaw, endPitch, durationTicks);
   }

   public static void handle(DeployPanPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(
         () -> DistExecutor.unsafeRunWhenOn(
            Dist.CLIENT,
            () -> () -> ClientDeployPan.begin(
               msg.startX, msg.startY, msg.startZ, msg.startYaw, msg.startPitch, msg.endX, msg.endY, msg.endZ, msg.endYaw, msg.endPitch, msg.durationTicks
            )
         )
      );
      context.setPacketHandled(true);
   }
}

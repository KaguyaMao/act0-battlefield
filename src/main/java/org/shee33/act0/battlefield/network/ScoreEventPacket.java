package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientScoreTicker;

/** Server → client: the player earned points ("+100 击杀"), shown next to the crosshair. */
public final class ScoreEventPacket {
   private static final int MAX_LABEL = 32;

   private final String label;
   private final int points;
   private final int total;

   public ScoreEventPacket(String label, int points, int total) {
      this.label = label;
      this.points = points;
      this.total = total;
   }

   public static void encode(ScoreEventPacket msg, FriendlyByteBuf buf) {
      buf.writeUtf(msg.label, MAX_LABEL);
      buf.writeVarInt(msg.points);
      buf.writeVarInt(msg.total);
   }

   public static ScoreEventPacket decode(FriendlyByteBuf buf) {
      return new ScoreEventPacket(buf.readUtf(MAX_LABEL), buf.readVarInt(), buf.readVarInt());
   }

   public static void handle(ScoreEventPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientScoreTicker.add(msg.label, msg.points, msg.total)));
      context.setPacketHandled(true);
   }
}

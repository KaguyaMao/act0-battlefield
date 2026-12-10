package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientCapturePointEvent;

public final class CapturePointEventPacket {
   private final int pointId;
   private final CapturePointEventPacket.Kind kind;
   private final int factionCode;

   public CapturePointEventPacket(int pointId, CapturePointEventPacket.Kind kind, int factionCode) {
      this.pointId = pointId;
      this.kind = kind;
      this.factionCode = factionCode;
   }

   public static void encode(CapturePointEventPacket msg, FriendlyByteBuf buf) {
      buf.writeVarInt(msg.pointId);
      buf.writeByte(msg.kind.ordinal());
      buf.writeVarInt(msg.factionCode);
   }

   public static CapturePointEventPacket decode(FriendlyByteBuf buf) {
      int pointId = buf.readVarInt();
      int kindOrdinal = buf.readByte();
      CapturePointEventPacket.Kind[] kinds = CapturePointEventPacket.Kind.values();
      CapturePointEventPacket.Kind kind = kindOrdinal >= 0 && kindOrdinal < kinds.length ? kinds[kindOrdinal] : CapturePointEventPacket.Kind.STARTED;
      int factionCode = buf.readVarInt();
      return new CapturePointEventPacket(pointId, kind, factionCode);
   }

   public static void handle(CapturePointEventPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientCapturePointEvent.trigger(msg.pointId, msg.kind, msg.factionCode)));
      context.setPacketHandled(true);
   }

   public enum Kind {
      STARTED,
      CAPTURED_NEW,
      CAPTURED_RECOVERED,
      LOST;
   }
}

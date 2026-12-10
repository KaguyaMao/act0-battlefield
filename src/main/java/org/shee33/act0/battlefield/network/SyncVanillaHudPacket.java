package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientPointZoneHud;
import org.shee33.act0.battlefield.client.ClientVanillaHud;

public final class SyncVanillaHudPacket {
   private final boolean vanillaHud;
   private final boolean pointZone;

   public SyncVanillaHudPacket(boolean vanillaHud, boolean pointZone) {
      this.vanillaHud = vanillaHud;
      this.pointZone = pointZone;
   }

   public static void encode(SyncVanillaHudPacket msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.vanillaHud);
      buf.writeBoolean(msg.pointZone);
   }

   public static SyncVanillaHudPacket decode(FriendlyByteBuf buf) {
      return new SyncVanillaHudPacket(buf.readBoolean(), buf.readBoolean());
   }

   public static void handle(SyncVanillaHudPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
         ClientVanillaHud.setVanillaHud(msg.vanillaHud);
         ClientPointZoneHud.setEnabled(msg.pointZone);
      }));
      context.setPacketHandled(true);
   }
}

package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientSquadRoster;

public final class SyncSquadRosterPacket {
   private final SquadRosterDto roster;

   public SyncSquadRosterPacket(SquadRosterDto roster) {
      this.roster = roster;
   }

   public static void encode(SyncSquadRosterPacket msg, FriendlyByteBuf buf) {
      msg.roster.encode(buf);
   }

   public static SyncSquadRosterPacket decode(FriendlyByteBuf buf) {
      return new SyncSquadRosterPacket(SquadRosterDto.decode(buf));
   }

   public static void handle(SyncSquadRosterPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSquadRoster.accept(msg.roster)));
      context.setPacketHandled(true);
   }
}

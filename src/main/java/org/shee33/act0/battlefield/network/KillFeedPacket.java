package org.shee33.act0.battlefield.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.client.ClientKillFeed;

public final class KillFeedPacket {
   private final String killer;
   private final String victim;
   private final String weapon;
   private final int killerFaction;
   private final int victimFaction;

   public KillFeedPacket(String killer, String victim, int killerFaction, int victimFaction, String weapon) {
      this.killer = killer != null ? killer : "";
      this.victim = victim != null ? victim : "";
      this.killerFaction = killerFaction;
      this.victimFaction = victimFaction;
      this.weapon = weapon != null ? weapon : "";
   }

   public static void encode(KillFeedPacket msg, FriendlyByteBuf buf) {
      buf.m_130070_(msg.killer);
      buf.m_130070_(msg.victim);
      buf.m_130130_(msg.killerFaction);
      buf.m_130130_(msg.victimFaction);
      buf.m_130070_(msg.weapon);
   }

   public static KillFeedPacket decode(FriendlyByteBuf buf) {
      return new KillFeedPacket(buf.m_130277_(), buf.m_130277_(), buf.m_130242_(), buf.m_130242_(), buf.m_130277_());
   }

   public static void handle(KillFeedPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(
         () -> DistExecutor.unsafeRunWhenOn(
            Dist.CLIENT, () -> () -> ClientKillFeed.add(msg.killer, msg.victim, msg.killerFaction, msg.victimFaction, msg.weapon)
         )
      );
      context.setPacketHandled(true);
   }
}

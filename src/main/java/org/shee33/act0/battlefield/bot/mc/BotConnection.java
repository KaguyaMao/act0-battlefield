package org.shee33.act0.battlefield.bot.mc;

import io.netty.channel.ChannelHandler;
import io.netty.channel.embedded.EmbeddedChannel;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import javax.annotation.Nullable;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;

public final class BotConnection extends Connection {
   private static final SocketAddress FAKE_ADDRESS = InetSocketAddress.createUnresolved("act0.bot", 0);

   private BotConnection() {
      super(PacketFlow.SERVERBOUND);
   }

   public static BotConnection create() {
      BotConnection connection = new BotConnection();
      new EmbeddedChannel(new ChannelHandler[]{connection});
      return connection;
   }

   public void send(Packet<?> packet) {
   }

   public void send(Packet<?> packet, @Nullable PacketSendListener listener) {
   }

   public void tick() {
   }

   public boolean isConnected() {
      return true;
   }

   public boolean isConnecting() {
      return false;
   }

   public SocketAddress getRemoteAddress() {
      return FAKE_ADDRESS;
   }

   public void disconnect(Component reason) {
   }

   public void setReadOnly() {
   }

   public void handleDisconnection() {
   }
}

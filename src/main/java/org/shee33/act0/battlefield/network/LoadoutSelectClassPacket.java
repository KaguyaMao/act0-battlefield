package org.shee33.act0.battlefield.network;

import com.mojang.logging.LogUtils;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.shee33.act0.battlefield.loadout.LoadoutConfigService;
import org.slf4j.Logger;

public final class LoadoutSelectClassPacket {
   private static final Logger LOGGER = LogUtils.getLogger();
   private final String mapName;
   private final String classId;
   private final boolean fromDeployScreen;

   public LoadoutSelectClassPacket(String mapName, String classId, boolean fromDeployScreen) {
      this.mapName = mapName != null ? mapName : "";
      this.classId = classId != null ? classId : "";
      this.fromDeployScreen = fromDeployScreen;
   }

   public static void encode(LoadoutSelectClassPacket msg, FriendlyByteBuf buf) {
      buf.writeUtf(msg.mapName);
      buf.writeUtf(msg.classId);
      buf.writeBoolean(msg.fromDeployScreen);
   }

   public static LoadoutSelectClassPacket decode(FriendlyByteBuf buf) {
      return new LoadoutSelectClassPacket(buf.readUtf(), buf.readUtf(), buf.readBoolean());
   }

   public static void handle(LoadoutSelectClassPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> {
         ServerPlayer player = context.getSender();
         if (player != null) {
            try {
               if (msg.fromDeployScreen) {
                  Act0Battlefield.manager().handleDeployClassChange(player, msg.classId);
                  Act0Battlefield.BREAKTHROUGH_MANAGER.handleDeployClassChange(player, msg.classId);
               } else {
                  LoadoutConfigService.selectClass(player, msg.mapName, msg.classId);
               }
            } catch (Throwable t) {
               LOGGER.warn("LoadoutSelectClassPacket handler failed for {}", player.getGameProfile().getName(), t);
            }
         }
      });
      context.setPacketHandled(true);
   }
}

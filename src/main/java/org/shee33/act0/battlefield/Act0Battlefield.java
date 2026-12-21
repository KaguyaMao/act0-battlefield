package org.shee33.act0.battlefield;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.shee33.act0.battlefield.bot.mc.BotManager;
import org.shee33.act0.battlefield.dimension.BattlefieldWorldManager;
import org.shee33.act0.battlefield.dimension.MapEditManager;
import org.shee33.act0.battlefield.formation.FormationLifecycle;
import org.shee33.act0.battlefield.match.GlowSync;
import org.shee33.act0.battlefield.hologram.BattlefieldEntranceHolograms;
import org.shee33.act0.battlefield.match.BreakthroughManager;
import org.shee33.act0.battlefield.match.ConquestManager;
import org.shee33.act0.battlefield.match.MatchChatHandler;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.BattlefieldRoomDto;
import org.shee33.act0.battlefield.reg.BattlefieldRegistry;
import org.slf4j.Logger;

@Mod("act0_battlefield")
public final class Act0Battlefield {
   public static final String MODID = "act0_battlefield";
   public static final String LOG_PREFIX = "[ACT/0/Battlefield] ";
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final ConquestManager MANAGER = new ConquestManager();
   public static final BreakthroughManager BREAKTHROUGH_MANAGER = new BreakthroughManager();
   @javax.annotation.Nullable
   private static volatile MinecraftServer currentServer;

   public Act0Battlefield() {
      IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
      BattlefieldRegistry.register(modEventBus);
      BattlefieldNetwork.register();
      ModLoadingContext.get().registerConfig(Type.SERVER, BattlefieldConfig.SPEC);
      MinecraftForge.EVENT_BUS.register(this);
      MinecraftForge.EVENT_BUS.register(MANAGER);
      MinecraftForge.EVENT_BUS.register(BREAKTHROUGH_MANAGER);
      MinecraftForge.EVENT_BUS.register(BotManager.INSTANCE);
      MinecraftForge.EVENT_BUS.register(FormationLifecycle.INSTANCE);
      MinecraftForge.EVENT_BUS.register(GlowSync.INSTANCE);
      MinecraftForge.EVENT_BUS.register(BattlefieldEntranceHolograms.INSTANCE);
      MinecraftForge.EVENT_BUS.register(new MatchChatHandler(MANAGER, BREAKTHROUGH_MANAGER));
      LOGGER.info("{}constructed", "[ACT/0/Battlefield] ");
   }

   @javax.annotation.Nullable
   public static MinecraftServer currentServer() {
      return currentServer;
   }

   @SubscribeEvent
   public void onServerAboutToStart(ServerAboutToStartEvent event) {
      currentServer = event.getServer();
      BattlefieldWorldManager.StartupPreparationResult prepared = BattlefieldWorldManager.getInstance().prepareAtStartup(event.getServer());
      LOGGER.info(
         "{}战场地图启动准备: status={} prepared={} warnings={} error={}",
         LOG_PREFIX,
         prepared.status(),
         prepared.preparedCount(),
         prepared.warnings().size(),
         prepared.error()
      );
   }

   @SubscribeEvent
   public void onServerTick(TickEvent.ServerTickEvent event) {
      if (event.phase != TickEvent.Phase.END) {
         return;
      }
      BattlefieldWorldManager.getInstance().onServerTick();
      MapEditManager.getInstance().onServerTick(event.getServer());
   }

   @SubscribeEvent
   public void onServerStopped(ServerStoppedEvent event) {
      currentServer = null;
      BattlefieldWorldManager.getInstance().resetAfterServerStop();
      MapEditManager.getInstance().resetAfterServerStop();
   }

   public static ConquestManager manager() {
      return MANAGER;
   }

   public static List<BattlefieldRoomDto> snapshotAllRooms(MinecraftServer server, UUID viewerId) {
      List<BattlefieldRoomDto> rows = new ArrayList<>(MANAGER.snapshotRooms(server, viewerId));
      rows.addAll(BREAKTHROUGH_MANAGER.snapshotRooms(server, viewerId));
      return rows;
   }

   public static void broadcastRoomList(MinecraftServer server) {
      if (server != null) {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            BattlefieldNetwork.sendRoomList(player, snapshotAllRooms(server, player.getUUID()));
         }
      }
   }
}

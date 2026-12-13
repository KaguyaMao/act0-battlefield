package org.shee33.act0.battlefield;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.shee33.act0.battlefield.bot.mc.BotManager;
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

   public Act0Battlefield() {
      IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
      BattlefieldRegistry.register(modEventBus);
      BattlefieldNetwork.register();
      ModLoadingContext.get().registerConfig(Type.SERVER, BattlefieldConfig.SPEC);
      MinecraftForge.EVENT_BUS.register(MANAGER);
      MinecraftForge.EVENT_BUS.register(BREAKTHROUGH_MANAGER);
      MinecraftForge.EVENT_BUS.register(BotManager.INSTANCE);
      MinecraftForge.EVENT_BUS.register(FormationLifecycle.INSTANCE);
      MinecraftForge.EVENT_BUS.register(GlowSync.INSTANCE);
      MinecraftForge.EVENT_BUS.register(BattlefieldEntranceHolograms.INSTANCE);
      MinecraftForge.EVENT_BUS.register(new MatchChatHandler(MANAGER, BREAKTHROUGH_MANAGER));
      LOGGER.info("{}constructed", "[ACT/0/Battlefield] ");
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

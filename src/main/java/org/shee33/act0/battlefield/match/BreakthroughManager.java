package org.shee33.act0.battlefield.match;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.shee33.act0.battlefield.BattlefieldConfig;
import org.shee33.act0.battlefield.bot.mc.BotManager;
import org.shee33.act0.battlefield.bot.mc.BotPlayer;
import org.shee33.act0.battlefield.core.BreakthroughRules;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.FactionNames;
import org.shee33.act0.battlefield.core.LatecomerAssignment;
import org.shee33.act0.battlefield.core.MatchCapacity;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.data.ControlPointDef;
import org.shee33.act0.battlefield.deployable.DeployableKind;
import org.shee33.act0.battlefield.dimension.BattlefieldWorldManager;
import org.shee33.act0.battlefield.dimension.MapEditManager;
import org.shee33.act0.battlefield.mapconfig.ActiveMapConfig;
import org.shee33.act0.battlefield.mapconfig.ExternalMapBootstrap;
import org.shee33.act0.battlefield.network.BattlefieldRoomDto;
import org.shee33.act0.battlefield.network.DownedActionPacket;
import org.slf4j.Logger;

public final class BreakthroughManager {
   private static final int DEFAULT_TICKETS = 300;
   private final Map<ResourceKey<Level>, Map<UUID, Faction>> lobbies = new LinkedHashMap<>();
   private final Map<ResourceKey<Level>, BreakthroughMatch> activeByWorld = new LinkedHashMap<>();
   private final Map<ResourceKey<Level>, String> battleNames = new LinkedHashMap<>();
   private final Map<ResourceKey<Level>, ServerLevel> lobbyWorlds = new LinkedHashMap<>();
   private final Map<ResourceKey<Level>, Long> matchStartedTick = new LinkedHashMap<>();
   private final Set<ResourceKey<Level>> startingWorlds = new LinkedHashSet<>();
   private static final Logger LOGGER = LogUtils.getLogger();

   @Nullable
   public Faction join(ServerLevel level, ServerPlayer player) {
      if (MapEditManager.isEditDimension(level.dimension())) {
         player.sendSystemMessage(Component.literal("§c编辑维度内不能加入突破对局，请返回主世界或指定外部地图。"));
         return null;
      }

      Optional<ActiveMapConfig> currentExternal = ExternalMapBootstrap.findByDimensionKey(level.dimension());
      if (currentExternal.isPresent()) {
         return this.joinExternal(player, currentExternal.get());
      }

      if (!BattlefieldData.get(level).isBreakthroughReady()) {
         List<ActiveMapConfig> readyExternal = ExternalMapBootstrap.getUsableMaps().stream().filter(ActiveMapConfig::isBreakthroughReady).toList();
         if (readyExternal.size() == 1) {
            return this.joinExternal(player, readyExternal.get(0));
         }
         if (readyExternal.size() > 1) {
            player.sendSystemMessage(Component.literal("§e请指定外部地图：§f/aew1 breakthrough join <地图名>§7（可用 §f/aew1 maps§7 查看全部地图）"));
            return null;
         }
      }

      if (!this.joinLobby(player, level)) {
         return null;
      }

      this.broadcastStatus(player.getServer());
      Act0Battlefield.broadcastRoomList(player.getServer());
      this.tryAutoStart(level);
      return this.lobbyFor(level).get(player.getUUID());
   }

   @Nullable
   public Faction joinExternal(ServerPlayer player, ActiveMapConfig map) {
      if (MapEditManager.getInstance().isBusyOrActive()) {
         player.sendSystemMessage(Component.literal("§c当前服务器正处于地图编辑模式，请先保存或放弃编辑后再加入战场。"));
         return null;
      }

      ResourceKey<Level> key = map.dimensionKey();
      BreakthroughMatch active = this.activeByKey(key);
      if (active != null) {
         if (active.contains(player.getUUID())) {
            return active.factionOf(player.getUUID());
         }
         Faction faction = this.assignFactionForMatch(active.level(), active);
         if (faction == null) {
            return null;
         }
         if (active.addLatecomer(player, faction)) {
            Act0Battlefield.broadcastRoomList(player.getServer());
            return faction;
         }
         return null;
      }

      if (this.startingWorlds.contains(key)) {
         player.sendSystemMessage(Component.literal("§e战场维度 §f" + map.displayName + " §e正在切图加载中，请稍候..."));
         return null;
      }
      if (Act0Battlefield.manager().isStartingOrActive(key)) {
         player.sendSystemMessage(Component.literal("§c该地图维度正在进行征服对局，无法同时加入突破模式。"));
         return null;
      }
      if (!map.isBreakthroughReady()) {
         player.sendSystemMessage(Component.literal("§c地图 " + map.displayName + " 尚未完成突破配置（缺少基地、据点或突破扇区）。"));
         return null;
      }

      if (!this.joinLobbyForKey(player, key, this.maxPlayersFor(map))) {
         return null;
      }

      Faction assigned = this.lobbyForKey(key).get(player.getUUID());
      this.broadcastStatus(player.getServer());
      Act0Battlefield.broadcastRoomList(player.getServer());
      this.tryAutoStartExternal(player.getServer(), map);
      return assigned;
   }

   public int joinAllExternal(ServerPlayer operator, ActiveMapConfig map) {
      if (MapEditManager.getInstance().isBusyOrActive()) {
         operator.sendSystemMessage(Component.literal("§c当前处于地图编辑模式，请先保存或放弃编辑。"));
         return 0;
      }
      ResourceKey<Level> key = map.dimensionKey();
      if (this.isStartingOrActive(key) || Act0Battlefield.manager().isStartingOrActive(key)) {
         operator.sendSystemMessage(Component.literal("§c地图 " + map.displayName + " 已有进行中或正在加载的对局。"));
         return 0;
      }
      if (!map.isBreakthroughReady()) {
         operator.sendSystemMessage(Component.literal("§c地图 " + map.displayName + " 尚未布置完毕（缺少据点/双方基地/突破扇区）。"));
         return 0;
      }

      Map<UUID, Faction> lobby = this.lobbyForKey(key);
      int alpha = 0;
      int bravo = 0;
      for (Faction faction : lobby.values()) {
         if (faction == Faction.ALPHA) {
            alpha++;
         } else if (faction == Faction.BRAVO) {
            bravo++;
         }
      }

      int added = 0;
      int max = this.maxPlayersFor(map);
      FactionNames fn = map.copyData().factionNames();

      for (ServerPlayer player : operator.serverLevel().players()) {
         if (player instanceof BotPlayer) {
            continue;
         }
         if (this.activeContaining(player.getUUID()) != null || Act0Battlefield.manager().activeContaining(player.getUUID()) != null) {
            continue;
         }
         this.leaveAllLobbies(player.getUUID());
         if (!MatchCapacity.hasRoom(lobby.size(), max)) {
            operator.sendSystemMessage(Component.literal("§e已达该地图人数上限 " + max + "，其余玩家未加入。"));
            break;
         }

         Faction target = alpha <= bravo ? Faction.ALPHA : Faction.BRAVO;
         lobby.put(player.getUUID(), target);
         if (target == Faction.ALPHA) {
            alpha++;
         } else {
            bravo++;
         }

         player.sendSystemMessage(Component.literal("§6你已被加入地图 §f" + map.displayName + " §6突破候选：" + fn.colored(target)));
         added++;
      }

      this.broadcastStatus(operator.getServer());
      Act0Battlefield.broadcastRoomList(operator.getServer());
      operator.sendSystemMessage(
         Component.literal(
            "§a已将当前世界 §e" + added + " §a名玩家加入 §f" + map.displayName + " §a突破候选 §7(" + fn.alpha() + " " + alpha + " / " + fn.bravo() + " " + bravo + ")"
         )
      );
      this.tryAutoStartExternal(operator.getServer(), map);
      return added;
   }

   public void leaveLobby(UUID id) {
      for (Map<UUID, Faction> lobby : this.lobbies.values()) {
         lobby.remove(id);
      }
   }

   private void leaveAllLobbies(UUID id) {
      this.leaveLobby(id);
      Act0Battlefield.manager().leaveLobby(id);
   }

   public boolean leave(ServerPlayer player) {
      BreakthroughMatch match = this.activeContaining(player.getUUID());
      if (match == null) {
         return false;
      }

      ResourceKey<Level> matchKey = match.level().dimension();
      boolean ok = match.quitPlayer(player);
      if (match.isEnded()) {
         this.finalizeEndedMatch(player.getServer(), matchKey);
      }

      this.broadcastStatus(player.getServer());
      Act0Battlefield.broadcastRoomList(player.getServer());
      return ok;
   }

   public Map<UUID, Faction> lobby() {
      Map<UUID, Faction> all = new LinkedHashMap<>();

      for (Map<UUID, Faction> lobby : this.lobbies.values()) {
         all.putAll(lobby);
      }

      return all;
   }

   public boolean hasActive() {
      return !this.startingWorlds.isEmpty() || this.activeByWorld.values().stream().anyMatch(m -> !m.isEnded());
   }

   public boolean isStartingOrActive(ResourceKey<Level> key) {
      if (this.startingWorlds.contains(key)) {
         return true;
      }
      BreakthroughMatch match = this.activeByWorld.get(key);
      return match != null && !match.isEnded();
   }

   @Nullable
   public BreakthroughMatch active() {
      return this.activeByWorld.values().stream().filter(m -> !m.isEnded()).findFirst().orElse(null);
   }

   @Nullable
   public BreakthroughMatch activeFor(ServerLevel level) {
      return this.activeByKey(level.dimension());
   }

   @Nullable
   private BreakthroughMatch activeByKey(ResourceKey<Level> key) {
      BreakthroughMatch match = this.activeByWorld.get(key);
      return match != null && !match.isEnded() ? match : null;
   }

   @Nullable
   public BreakthroughMatch activeContaining(UUID playerId) {
      for (BreakthroughMatch match : this.activeByWorld.values()) {
         if (!match.isEnded() && match.contains(playerId)) {
            return match;
         }
      }

      return null;
   }

   public List<BattlefieldRoomDto> snapshotRooms(MinecraftServer server, UUID viewerId) {
      List<BattlefieldRoomDto> rows = new ArrayList<>();
      boolean editing = MapEditManager.getInstance().isBusyOrActive();

      // 1. Espetro 风格外部只读地图库
      for (ActiveMapConfig map : ExternalMapBootstrap.getUsableMaps()) {
         ResourceKey<Level> key = map.dimensionKey();
         BattlefieldData snap = map.copyData();
         int minPlayers = this.minPlayersFor(snap);
         int maxPlayers = this.maxPlayersFor(snap);
         FactionNames fn = snap.factionNames();
         BreakthroughMatch match = this.activeByWorld.get(key);
         if (match != null && !match.isEnded()) {
            FactionNames liveFn = match.data().factionNames();
            rows.add(
               new BattlefieldRoomDto(
                  "bt@" + map.dimensionId,
                  this.battleNames.getOrDefault(key, map.displayName),
                  true,
                  map.arenaKey(),
                  true,
                  match.totalMembers(),
                  maxPlayers,
                  minPlayers,
                  match.contains(viewerId),
                  liveFn.colored(Faction.ALPHA),
                  liveFn.colored(Faction.BRAVO),
                  match.displayTickets(Faction.ALPHA),
                  match.displayTickets(Faction.BRAVO),
                  match.startingTicketsHint(),
                  this.elapsedSecondsFor(key, server)
               )
            );
         } else if (!editing && map.isBreakthroughReady() && !Act0Battlefield.manager().isStartingOrActive(key)) {
            Map<UUID, Faction> lobby = this.lobbies.get(key);
            int cur = lobby != null ? lobby.size() : 0;
            boolean viewerIn = lobby != null && lobby.containsKey(viewerId);
            String title = this.startingWorlds.contains(key) ? map.displayName + " (加载中)" : map.displayName;
            rows.add(
               new BattlefieldRoomDto(
                  "bt@" + map.dimensionId,
                  title,
                  true,
                  map.arenaKey(),
                  false,
                  cur,
                  maxPlayers,
                  minPlayers,
                  viewerIn,
                  fn.colored(Faction.ALPHA),
                  fn.colored(Faction.BRAVO),
                  0,
                  0,
                  0,
                  0
               )
            );
         }
      }

      // 2. 向后兼容：非托管、非编辑的传统静态维度
      for (ServerLevel level : server.getAllLevels()) {
         ResourceKey<Level> key = level.dimension();
         if (MapEditManager.isEditDimension(key) || ExternalMapBootstrap.isManagedDimension(key)) {
            continue;
         }

         int minPlayers = this.minPlayersFor(level);
         int maxPlayers = this.maxPlayersFor(level);
         BreakthroughMatch match = this.activeByWorld.get(key);
         if (match != null && !match.isEnded()) {
            rows.add(
               new BattlefieldRoomDto(
                  "bt@" + key.location(),
                  this.battleNames.getOrDefault(key, defaultBattleName(key)),
                  true,
                  mapNameOrFallback(level, key),
                  true,
                  match.totalMembers(),
                  maxPlayers,
                  minPlayers,
                  match.contains(viewerId),
                  namesOf(level).colored(Faction.ALPHA),
                  namesOf(level).colored(Faction.BRAVO),
                  match.displayTickets(Faction.ALPHA),
                  match.displayTickets(Faction.BRAVO),
                  match.startingTicketsHint(),
                  this.elapsedSecondsFor(key, server)
               )
            );
         } else {
            BattlefieldData data = BattlefieldData.get(level);
            if (data.isBreakthroughReady()) {
               Map<UUID, Faction> lobby = this.lobbies.get(key);
               int cur = lobby != null ? lobby.size() : 0;
               boolean viewerIn = lobby != null && lobby.containsKey(viewerId);
               rows.add(
                  new BattlefieldRoomDto(
                     "bt@" + key.location(),
                     defaultBattleName(key),
                     true,
                     mapNameOrFallback(level, key),
                     false,
                     cur,
                     maxPlayers,
                     minPlayers,
                     viewerIn,
                     namesOf(level).colored(Faction.ALPHA),
                     namesOf(level).colored(Faction.BRAVO),
                     0,
                     0,
                     0,
                     0
                  )
               );
            }
         }
      }

      return rows;
   }

   private static FactionNames namesOf(ServerLevel level) {
      return BattlefieldData.get(level).factionNames();
   }

   private static String mapNameOrFallback(ServerLevel level, ResourceKey<Level> key) {
      String name = BattlefieldData.get(level).mapName();
      return name.isBlank() ? key.location().toString() : name;
   }

   private int elapsedSecondsFor(ResourceKey<Level> key, @Nullable MinecraftServer server) {
      Long started = this.matchStartedTick.get(key);
      return started != null && server != null ? (int)Math.max(0L, (server.getTickCount() - started) / 20L) : 0;
   }

   public void quickJoin(ServerPlayer player, String key) {
      ResourceKey<Level> levelKey = this.resolveQuickJoinKey(key);
      BreakthroughMatch match = levelKey != null ? this.activeByWorld.get(levelKey) : this.activeFor(player.serverLevel());
      if (match == null || match.isEnded()) {
         this.quickJoinStandby(player, key);
      } else if (match.contains(player.getUUID())) {
         player.displayClientMessage(Component.literal("§e你已在该突破对局中"), true);
      } else {
         Faction faction = this.assignFactionForMatch(match.level(), match);
         if (faction == null) {
            player.displayClientMessage(Component.literal("§c该突破对局已满员"), true);
         } else {
            if (match.addLatecomer(player, faction)) {
               ResourceKey<Level> battleKey = levelKey != null ? levelKey : player.serverLevel().dimension();
               player.displayClientMessage(
                  Component.literal(
                     "§a已加入 " + this.battleNames.getOrDefault(battleKey, defaultBattleName(battleKey)) + " §7- " + match.data().factionNames().colored(faction)
                  ),
                  true
               );
               Act0Battlefield.broadcastRoomList(player.getServer());
            } else {
               player.displayClientMessage(Component.literal("§c无法加入该突破对局"), true);
            }
         }
      }
   }

   @Nullable
   private ResourceKey<Level> resolveQuickJoinKey(String key) {
      String raw = stripPrefix(normalizeQuickJoinKey(key));
      if (raw.isBlank()) {
         return null;
      }

      Optional<ActiveMapConfig> managed = ExternalMapBootstrap.resolveUsable(raw);
      if (managed.isPresent()) {
         BreakthroughMatch match = this.activeByKey(managed.get().dimensionKey());
         if (match != null) {
            return managed.get().dimensionKey();
         }
      }

      for (Entry<ResourceKey<Level>, BreakthroughMatch> e : this.activeByWorld.entrySet()) {
         if (!e.getValue().isEnded() && e.getKey().location().toString().equals(raw)) {
            return e.getKey();
         }
      }

      return null;
   }

   private static String stripPrefix(String raw) {
      return raw.startsWith("bt@") ? raw.substring(3).trim() : raw;
   }

   private static String normalizeQuickJoinKey(String key) {
      if (key == null) {
         return "";
      }

      String raw = key.trim();

      while (raw.length() >= 2 && (raw.startsWith("\"") && raw.endsWith("\"") || raw.startsWith("'") && raw.endsWith("'"))) {
         raw = raw.substring(1, raw.length() - 1).trim();
      }

      return raw;
   }

   public int minPlayersFor(ServerLevel level) {
      return this.minPlayersFor(BattlefieldData.get(level));
   }

   public int maxPlayersFor(ServerLevel level) {
      return this.maxPlayersFor(BattlefieldData.get(level));
   }

   private int minPlayersFor(ActiveMapConfig map) {
      return this.minPlayersFor(map.copyData());
   }

   private int maxPlayersFor(ActiveMapConfig map) {
      return this.maxPlayersFor(map.copyData());
   }

   private int minPlayersFor(BattlefieldData data) {
      return data.effectiveMinPlayers((Integer)BattlefieldConfig.MIN_PLAYERS_TO_START.get());
   }

   private int maxPlayersFor(BattlefieldData data) {
      return data.effectiveMaxPlayers((Integer)BattlefieldConfig.MAX_PLAYERS.get());
   }

   @Nullable
   private Faction assignFactionForMatch(ServerLevel level, BreakthroughMatch match) {
      int max = this.maxPlayersFor(match.data());
      if (!MatchCapacity.hasRoom(match.totalMembers(), max)) {
         return null;
      }

      int sideCap = MatchCapacity.perSideCap(max);
      return LatecomerAssignment.randomFaction(match.memberCount(Faction.ALPHA), sideCap, match.memberCount(Faction.BRAVO), sideCap);
   }

   private boolean joinLobby(ServerPlayer player, ServerLevel level) {
      return this.joinLobbyForKey(player, level.dimension(), this.maxPlayersFor(level));
   }

   private boolean joinLobbyForKey(ServerPlayer player, ResourceKey<Level> key, int max) {
      Map<UUID, Faction> lobby = this.lobbyForKey(key);
      if (lobby.containsKey(player.getUUID())) {
         return true;
      }

      if (!MatchCapacity.hasRoom(lobby.size(), max)) {
         return false;
      }

      int sideCap = MatchCapacity.perSideCap(max);
      int alphaCount = (int)lobby.values().stream().filter(f -> f == Faction.ALPHA).count();
      int bravoCount = (int)lobby.values().stream().filter(f -> f == Faction.BRAVO).count();
      Faction faction = LatecomerAssignment.randomFaction(alphaCount, sideCap, bravoCount, sideCap);
      if (faction == null) {
         return false;
      }

      this.leaveAllLobbies(player.getUUID());
      lobby.put(player.getUUID(), faction);
      return true;
   }

   private Map<UUID, Faction> lobbyFor(ServerLevel level) {
      return this.lobbyForKey(level.dimension());
   }

   private Map<UUID, Faction> lobbyForKey(ResourceKey<Level> key) {
      return this.lobbies.computeIfAbsent(key, ignored -> new LinkedHashMap<>());
   }

   private void quickJoinStandby(ServerPlayer player, String key) {
      MinecraftServer server = player.getServer();
      String raw = stripPrefix(normalizeQuickJoinKey(key));

      Optional<ActiveMapConfig> managed = ExternalMapBootstrap.resolveUsable(raw);
      if (managed.isPresent()) {
         ActiveMapConfig map = managed.get();
         if (MapEditManager.getInstance().isBusyOrActive()) {
            player.displayClientMessage(Component.literal("§c地图编辑模式进行中，暂不可加入战场"), true);
            return;
         }
         if (this.startingWorlds.contains(map.dimensionKey())) {
            player.displayClientMessage(Component.literal("§e该地图正在加载切换中，请稍候"), true);
            return;
         }
         if (Act0Battlefield.manager().isStartingOrActive(map.dimensionKey())) {
            player.displayClientMessage(Component.literal("§c该地图正在进行征服对局"), true);
            return;
         }
         if (!map.isBreakthroughReady()) {
            player.displayClientMessage(Component.literal("§c该地图尚未配置完成（缺少基地/据点/扇区）"), true);
            return;
         }
         Map<UUID, Faction> lobby = this.lobbyForKey(map.dimensionKey());
         if (lobby.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.literal("§e你已在候选名单中"), true);
            return;
         }
         if (!this.joinLobbyForKey(player, map.dimensionKey(), this.maxPlayersFor(map))) {
            player.displayClientMessage(Component.literal("§c该突破对局已满员"), true);
            return;
         }
         Faction faction = lobby.get(player.getUUID());
         player.displayClientMessage(
            Component.literal("§a已加入 " + map.displayName + " 突破候选 §7- " + map.copyData().factionNames().colored(faction)),
            true
         );
         Act0Battlefield.broadcastRoomList(server);
         this.tryAutoStartExternal(server, map);
         return;
      }

      ServerLevel standbyLevel = this.resolveStandbyLevel(server, key, player.serverLevel());
      if (standbyLevel != null
         && !MapEditManager.isEditDimension(standbyLevel.dimension())
         && !ExternalMapBootstrap.isManagedDimension(standbyLevel.dimension())
         && BattlefieldData.get(standbyLevel).isBreakthroughReady()) {
         Map<UUID, Faction> lobby = this.lobbyFor(standbyLevel);
         if (lobby.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.literal("§e你已在候选名单中"), true);
         } else if (!this.joinLobby(player, standbyLevel)) {
            player.displayClientMessage(Component.literal("§c该突破对局已满员"), true);
         } else {
            Faction faction = lobby.get(player.getUUID());
            player.displayClientMessage(Component.literal("§a已加入候选名单 §7- " + namesOf(standbyLevel).colored(faction)), true);
            Act0Battlefield.broadcastRoomList(server);
            this.tryAutoStart(standbyLevel);
         }
      } else {
         player.displayClientMessage(Component.literal("§c该突破对局不存在或已结束"), true);
      }
   }

   @Nullable
   private ServerLevel resolveStandbyLevel(MinecraftServer server, String key, ServerLevel fallbackLevel) {
      String raw = stripPrefix(normalizeQuickJoinKey(key));
      if (raw.isBlank()) {
         return fallbackLevel;
      }

      ResourceLocation loc = ResourceLocation.tryParse(raw);
      return loc == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, loc));
   }

   private void tryAutoStart(ServerLevel level) {
      if (this.activeFor(level) == null) {
         Map<UUID, Faction> lobby = this.lobbies.get(level.dimension());
         BattlefieldData data = BattlefieldData.get(level);
         if (lobby != null && data.isBreakthroughReady()) {
            if (lobby.size() >= this.minPlayersFor(level)) {
               int tickets = data.ticketsRaw() > 0 ? data.ticketsRaw() : DEFAULT_TICKETS;
               this.start(level, new BreakthroughRules.Builder().startingTickets(tickets).build());
            }
         }
      }
   }

   private void tryAutoStartExternal(MinecraftServer server, ActiveMapConfig map) {
      ResourceKey<Level> key = map.dimensionKey();
      if (this.isStartingOrActive(key) || Act0Battlefield.manager().isStartingOrActive(key)) {
         return;
      }
      if (MapEditManager.getInstance().isBusyOrActive() || BattlefieldWorldManager.getInstance().isBusy()) {
         return;
      }
      Map<UUID, Faction> lobby = this.lobbies.get(key);
      if (lobby == null || !map.isBreakthroughReady()) {
         return;
      }
      BattlefieldData snap = map.copyData();
      if (lobby.size() >= this.minPlayersFor(snap)) {
         int tickets = snap.ticketsRaw() > 0 ? snap.ticketsRaw() : DEFAULT_TICKETS;
         String err = this.startExternal(server, map, new BreakthroughRules.Builder().startingTickets(tickets).build(), map.displayName);
         if (err != null) {
            LOGGER.warn("[ACT0 突破] 外部地图 {} 自动开局失败: {}", map.dimensionId, err);
         }
      }
   }

   @Nullable
   public String start(ServerLevel level, BreakthroughRules rules) {
      return this.start(level, rules, defaultBattleName(level.dimension()), null);
   }

   @Nullable
   public String start(ServerLevel level, BreakthroughRules rules, String battleName) {
      return this.start(level, rules, battleName, null);
   }

   @Nullable
   public String start(ServerLevel level, BreakthroughRules rules, String battleName, @Nullable String templateName) {
      if (MapEditManager.isEditDimension(level.dimension())) {
         return "§c编辑维度内禁止直接开战，请先 /aew1 editsave 保存后从外部地图开局。";
      }

      Optional<ActiveMapConfig> managed = ExternalMapBootstrap.findByDimensionKey(level.dimension());
      if (managed.isPresent()) {
         return this.startExternal(level.getServer(), managed.get(), rules, battleName);
      }

      if (templateName != null && !templateName.isBlank()) {
         Optional<ActiveMapConfig> byName = ExternalMapBootstrap.resolveUsable(templateName);
         if (byName.isPresent()) {
            return this.startExternal(level.getServer(), byName.get(), rules, battleName);
         }
      }

      if (this.activeFor(level) != null) {
         return "§c该世界已有进行中的突破对局。";
      }

      Map<UUID, Faction> lobby = this.lobbyFor(level);
      if (lobby.isEmpty()) {
         return "§c还没有玩家选择阵营。";
      }

      BattlefieldData data = BattlefieldData.get(level);
      List<ControlPointDef> defs = data.points();
      if (!data.isBreakthroughReady()) {
         return "§c该世界尚未布置完毕（据点/双方基地/突破区域未设置）。";
      }

      BreakthroughMatch active = new BreakthroughMatch(level, level, rules, defs, new LinkedHashMap<>(lobby), data);
      ResourceKey<Level> key = level.dimension();
      this.activeByWorld.put(key, active);
      this.battleNames.put(key, normalizeBattleName(battleName, key));
      this.lobbyWorlds.put(key, level);
      this.matchStartedTick.put(key, (long)level.getServer().getTickCount());
      lobby.clear();
      active.begin();
      return null;
   }

   /**
    * 按 Espetro 架构异步从 {@code Act0World} 克隆只读地图模板并挂载动态战场维度，预载区块后开启突破对局。
    */
   @Nullable
   public String startExternal(MinecraftServer server, ActiveMapConfig map, BreakthroughRules rules, @Nullable String battleName) {
      if (MapEditManager.getInstance().isBusyOrActive()) {
         return "§c当前处于地图编辑模式，请先执行 /aew1 editsave 或 /aew1 editabandon。";
      }
      BattlefieldWorldManager worldManager = BattlefieldWorldManager.getInstance();
      if (!worldManager.isStartupReady()) {
         return "§c战场启动重置未就绪，外部地图暂不可用。";
      }
      ResourceKey<Level> key = map.dimensionKey();
      if (this.isStartingOrActive(key) || Act0Battlefield.manager().isStartingOrActive(key)) {
         return "§c地图 " + map.displayName + " 已有进行中或正在切换加载的对局。";
      }
      if (worldManager.isBusy()) {
         return "§c战场维度正在切换或清理中，请稍候重试。";
      }
      if (!map.isBreakthroughReady()) {
         return "§c地图 " + map.displayName + " 尚未布置完毕（据点/双方基地/突破扇区未设置）。";
      }

      Map<UUID, Faction> lobby = this.lobbyForKey(key);
      if (lobby.isEmpty()) {
         return "§c还没有玩家加入地图 " + map.displayName + " 的突破候选名单。";
      }

      Map<UUID, Faction> roster = new LinkedHashMap<>(lobby);
      lobby.clear();
      this.startingWorlds.add(key);

      Component loadingMsg = Component.literal("§e[突破] 正在克隆并准备战场维度 §f" + map.displayName + " §e(" + map.dimensionId + ")，请稍候...");
      for (UUID id : roster.keySet()) {
         ServerPlayer p = server.getPlayerList().getPlayer(id);
         if (p != null) {
            p.sendSystemMessage(loadingMsg);
         }
      }
      Act0Battlefield.broadcastRoomList(server);

      String resolvedTitle = (battleName == null || battleName.isBlank()) ? map.displayName : normalizeBattleName(battleName, key);

      worldManager.importAndLoad(server, map, result -> {
         this.startingWorlds.remove(key);
         if (!result.success() || result.level() == null) {
            String err = result.error() == null ? "未知错误" : result.error();
            Map<UUID, Faction> backLobby = this.lobbyForKey(key);
            for (Entry<UUID, Faction> e : roster.entrySet()) {
               ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
               if (p != null) {
                  backLobby.putIfAbsent(e.getKey(), e.getValue());
                  p.sendSystemMessage(Component.literal("§c[突破] 战场维度加载失败：" + err));
               }
            }
            Act0Battlefield.broadcastRoomList(server);
            return;
         }

         ServerLevel matchLevel = result.level();
         Map<UUID, Faction> onlineRoster = new LinkedHashMap<>();
         for (Entry<UUID, Faction> e : roster.entrySet()) {
            if (server.getPlayerList().getPlayer(e.getKey()) != null) {
               onlineRoster.put(e.getKey(), e.getValue());
            }
         }
         if (onlineRoster.isEmpty()) {
            LOGGER.warn("[ACT0 突破] 维度 {} 预载完成时已无在线候补玩家，自动回收战场副本", map.dimensionId);
            worldManager.cleanupBattlefield(server, map, null);
            Act0Battlefield.broadcastRoomList(server);
            return;
         }

         BattlefieldData data = BattlefieldData.get(matchLevel);
         BreakthroughMatch active = new BreakthroughMatch(matchLevel, matchLevel, rules, data.points(), onlineRoster, data);
         this.activeByWorld.put(key, active);
         this.battleNames.put(key, resolvedTitle);
         this.lobbyWorlds.put(key, matchLevel);
         this.matchStartedTick.put(key, (long)server.getTickCount());
         active.begin();
         this.broadcastStatus(server);
         Act0Battlefield.broadcastRoomList(server);
      });

      return null;
   }

   @Nullable
   public String switchAndStartExternal(ServerPlayer operator, ActiveMapConfig map, @Nullable Integer ticketsOverride) {
      MinecraftServer server = operator.getServer();
      if (MapEditManager.getInstance().isBusyOrActive()) {
         return "§c当前处于地图编辑模式，请先 /aew1 editsave 或 /aew1 editabandon。";
      }
      if (!map.isBreakthroughReady()) {
         return "§c地图 " + map.displayName + " 尚未配置完成（缺少基地/据点/突破扇区）。";
      }
      if (this.isStartingOrActive(map.dimensionKey()) || Act0Battlefield.manager().isStartingOrActive(map.dimensionKey())) {
         return "§c地图 " + map.displayName + " 已有进行中或正在加载的对局。";
      }

      Map<UUID, Faction> lobby = this.lobbyForKey(map.dimensionKey());
      if (lobby.isEmpty()) {
         int max = this.maxPlayersFor(map);
         int alpha = 0;
         int bravo = 0;
         for (ServerPlayer player : operator.serverLevel().players()) {
            if (player instanceof BotPlayer) {
               continue;
            }
            if (this.activeContaining(player.getUUID()) != null || Act0Battlefield.manager().activeContaining(player.getUUID()) != null) {
               continue;
            }
            if (!MatchCapacity.hasRoom(lobby.size(), max)) {
               break;
            }
            this.leaveAllLobbies(player.getUUID());
            Faction target = alpha <= bravo ? Faction.ALPHA : Faction.BRAVO;
            lobby.put(player.getUUID(), target);
            if (target == Faction.ALPHA) {
               alpha++;
            } else {
               bravo++;
            }
         }
      }

      int tickets = ticketsOverride != null && ticketsOverride > 0
         ? ticketsOverride
         : (map.copyData().ticketsRaw() > 0 ? map.copyData().ticketsRaw() : DEFAULT_TICKETS);
      return this.startExternal(server, map, new BreakthroughRules.Builder().startingTickets(tickets).build(), map.displayName);
   }

   public boolean stop(ServerLevel level) {
      return this.stopByKey(level.getServer(), level.dimension());
   }

   public boolean stopByKey(MinecraftServer server, ResourceKey<Level> key) {
      BreakthroughMatch active = this.activeByKey(key);
      if (active != null) {
         active.abort();
         this.finalizeEndedMatch(server, key);
         return true;
      }
      return false;
   }

   public boolean stopAny(MinecraftServer server) {
      BreakthroughMatch active = this.active();
      if (active == null) {
         return false;
      }
      return this.stopByKey(server, active.level().dimension());
   }

   private void finalizeEndedMatch(MinecraftServer server, ResourceKey<Level> key) {
      this.activeByWorld.remove(key);
      this.battleNames.remove(key);
      this.lobbyWorlds.remove(key);
      this.matchStartedTick.remove(key);
      BotManager.INSTANCE.despawnInLevel(server, key);
      ExternalMapBootstrap.findByDimensionKey(key)
         .ifPresent(map -> BattlefieldWorldManager.getInstance().cleanupBattlefield(server, map, null));
   }

   public void broadcastStatus(@Nullable MinecraftServer server) {
      if (server != null) {
         int alpha = 0;
         int bravo = 0;

         for (Map<UUID, Faction> lobby : this.lobbies.values()) {
            for (Faction f : lobby.values()) {
               if (f == Faction.ALPHA) {
                  alpha++;
               } else if (f == Faction.BRAVO) {
                  bravo++;
               }
            }
         }

         for (BreakthroughMatch match : this.activeByWorld.values()) {
            if (!match.isEnded()) {
               int ma = 0;
               int mb = 0;

               for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                  Faction f = match.factionOf(p.getUUID());
                  if (f == Faction.ALPHA) {
                     ma++;
                  } else if (f == Faction.BRAVO) {
                     mb++;
                  }
               }

               for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                  if (match.contains(p.getUUID())) {
                     p.sendSystemMessage(
                        Component.literal(
                           "§7突破进行中 §e"
                              + match.attackerTickets()
                              + " §7票 §8| §9进攻 §f"
                              + ma
                              + " §8/ §c防守 §f"
                              + mb
                              + " §8| §7区域 §f"
                              + match.currentSectorIndex()
                              + "§7/§f"
                              + match.totalSectors()
                        )
                     );
                  }
               }
            }
         }

         if (alpha + bravo != 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
               p.sendSystemMessage(Component.literal("§7突破候选 §9进攻 §f" + alpha + " §8/ §c防守 §f" + bravo));
            }
         }
      }
   }

   @SubscribeEvent
   public void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && !this.activeByWorld.isEmpty()) {
         MinecraftServer server = event.getServer();
         List<ResourceKey<Level>> ended = new ArrayList<>();

         for (Entry<ResourceKey<Level>, BreakthroughMatch> e : this.activeByWorld.entrySet()) {
            e.getValue().tick();
            if (e.getValue().isEnded()) {
               ended.add(e.getKey());
            }
         }

         if (!ended.isEmpty()) {
            for (ResourceKey<Level> key : ended) {
               this.finalizeEndedMatch(server, key);
            }

            this.broadcastStatus(server);
            Act0Battlefield.broadcastRoomList(server);
         }
      }
   }

   @SubscribeEvent
   public void onLivingDeath(LivingDeathEvent event) {
      if (event.getEntity() instanceof ServerPlayer victim) {
         BreakthroughMatch active = this.activeContaining(victim.getUUID());
         if (active != null) {
            UUID attacker = this.resolveKiller(event.getSource().getEntity(), event.getSource().getDirectEntity());
            if (active.onDeath(victim.getUUID(), attacker)) {
               event.setCanceled(true);
            }
         }
      }
   }

   @SubscribeEvent
   public void onLivingHurt(LivingHurtEvent event) {
      if (event.getEntity() instanceof ServerPlayer victim) {
         BreakthroughMatch active = this.activeContaining(victim.getUUID());
         if (active != null) {
            UUID attacker = this.resolveKiller(event.getSource().getEntity(), event.getSource().getDirectEntity());
            if (active.shouldCancelDamage(victim.getUUID(), attacker)) {
               event.setCanceled(true);
            } else {
               if (active.isEnemyHit(victim.getUUID(), attacker)) {
                  active.sendHitMarker(attacker);
               }

               active.onHurt(victim.getUUID(), attacker);
            }
         }
      }
   }

   @SubscribeEvent
   public void onLivingJump(LivingJumpEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         BreakthroughMatch active = this.activeContaining(player.getUUID());
         if (active != null && active.isDowned(player.getUUID())) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, 0.0, v.z);
         }
      }
   }

   private UUID resolveKiller(Entity attacker, Entity direct) {
      if (attacker instanceof ServerPlayer killer) {
         return killer.getUUID();
      } else {
         return direct instanceof Projectile projectile && projectile.getOwner() instanceof ServerPlayer shooter ? shooter.getUUID() : null;
      }
   }

   public void handleDownedAction(ServerPlayer player, DownedActionPacket.Action action) {
      BreakthroughMatch match = this.activeContaining(player.getUUID());
      if (match != null) {
         match.handleDownedAction(player, action);
      }
   }

   public boolean handleDeployGadget(ServerPlayer player, DeployableKind kind, ItemStack display) {
      BreakthroughMatch match = this.activeContaining(player.getUUID());
      return match != null && match.handleDeployGadget(player, kind, display);
   }

   public boolean handleSquadAction(ServerPlayer player, int kind, int targetSquadId) {
      BreakthroughMatch match = this.activeContaining(player.getUUID());
      return match != null && match.handleSquadAction(player, kind, targetSquadId);
   }

   public boolean handleSyringeRevive(ServerPlayer reviver, ServerPlayer target) {
      BreakthroughMatch match = this.activeContaining(reviver.getUUID());
      return match != null && match.handleSyringeRevive(reviver, target);
   }

   public void handleReviveHeartbeat(ServerPlayer reviver, int targetEntityId, boolean active) {
      BreakthroughMatch match = this.activeContaining(reviver.getUUID());
      if (match != null) {
         match.handleReviveHeartbeat(reviver, targetEntityId, active);
      }
   }

   public void handleDeployClassChange(ServerPlayer player, String classId) {
      BreakthroughMatch match = this.activeContaining(player.getUUID());
      if (match != null) {
         match.handleDeployClassChange(player, classId);
      }
   }

   @SubscribeEvent
   public void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
      UUID id = event.getEntity().getUUID();
      if (event.getEntity() instanceof ServerPlayer player) {
         this.leave(player);
      }

      this.leaveLobby(id);
   }

   @SubscribeEvent
   public void onPlayerLoggedIn(PlayerLoggedInEvent event) {
   }

   @SubscribeEvent
   public void onServerStopping(ServerStoppingEvent event) {
      for (BreakthroughMatch match : this.activeByWorld.values()) {
         match.abort();
      }

      this.activeByWorld.clear();
      this.battleNames.clear();
      this.lobbyWorlds.clear();
      this.matchStartedTick.clear();
      this.lobbies.clear();
      this.startingWorlds.clear();
   }

   private static String defaultBattleName(ResourceKey<Level> key) {
      return key.location().getPath();
   }

   private static String normalizeBattleName(String name, ResourceKey<Level> key) {
      if (name != null && !name.isBlank()) {
         String trimmed = name.trim();
         return trimmed.length() > 32 ? trimmed.substring(0, 32) : trimmed;
      } else {
         return defaultBattleName(key);
      }
   }
}

package org.shee33.act0.battlefield.match;

import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.minecraft.commands.CommandSourceStack;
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
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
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
import org.shee33.act0.battlefield.command.Aew1Command;
import org.shee33.act0.battlefield.core.BattleArea;
import org.shee33.act0.battlefield.core.ConquestRules;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.FactionNames;
import org.shee33.act0.battlefield.core.LatecomerAssignment;
import org.shee33.act0.battlefield.core.MapTemplate;
import org.shee33.act0.battlefield.core.MatchCapacity;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.data.ControlPointDef;
import org.shee33.act0.battlefield.deployable.DeployableKind;
import org.shee33.act0.battlefield.loadout.BattlefieldLoadoutService;
import org.shee33.act0.battlefield.network.ActionPacket;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.BattlefieldRoomDto;
import org.shee33.act0.battlefield.network.DownedActionPacket;
import org.slf4j.Logger;

public final class ConquestManager {
   private final Map<ResourceKey<Level>, Map<UUID, Faction>> lobbies = new LinkedHashMap<>();
   private final Map<ResourceKey<Level>, ConquestMatch> activeByWorld = new LinkedHashMap<>();
   private final Map<ResourceKey<Level>, String> battleNames = new LinkedHashMap<>();
   private final Map<ResourceKey<Level>, ServerLevel> lobbyWorlds = new LinkedHashMap<>();
   private final Path templateBasePath = Path.of("config", "act0_battlefield", "templates");
   private final Map<UUID, Long> lastLobbyJoinMs = new LinkedHashMap<>();
   private static final long LOBBY_JOIN_MIN_INTERVAL_MS = 200L;
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final Set<String> ALLOWED_COMMANDS_IN_MATCH = Set.of("aew1 leave", "aew1 suicide", "aew1 breakthrough leave");

   @Nullable
   public Faction join(ServerPlayer player) {
      ServerLevel level = player.m_284548_();
      if (!this.joinLobby(player, level)) {
         return null;
      }

      Act0Battlefield.broadcastRoomList(player.m_20194_());
      this.tryAutoStart(level);
      return this.lobbyFor(level).get(player.m_20148_());
   }

   public int joinAllInWorld(ServerPlayer operator) {
      ServerLevel level = operator.m_284548_();
      if (this.activeFor(level) != null) {
         operator.m_213846_(Component.m_237113_("§c该世界已有进行中的大战场，不能批量加入候选。"));
         return 0;
      }

      Map<UUID, Faction> lobby = this.lobbyFor(level);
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
      int max = this.maxPlayersFor(level);

      for (ServerPlayer player : level.m_6907_()) {
         this.leaveLobby(player.m_20148_());
         if (!MatchCapacity.hasRoom(lobby.size(), max)) {
            operator.m_213846_(Component.m_237113_("§e已达该地图人数上限 " + max + "，其余玩家未加入。"));
            break;
         }

         Faction target = alpha <= bravo ? Faction.ALPHA : Faction.BRAVO;
         lobby.put(player.m_20148_(), target);
         if (target == Faction.ALPHA) {
            alpha++;
         } else {
            bravo++;
         }

         player.m_213846_(Component.m_237113_("§6你已被加入大战场候选名单：" + namesOf(level).colored(target)));
         added++;
      }

      Act0Battlefield.broadcastRoomList(operator.m_20194_());
      operator.m_213846_(
         Component.m_237113_(
            "§a已将当前世界 §e" + added + " §a名玩家加入候选名单 §7(" + namesOf(level).alpha() + " " + alpha + " / " + namesOf(level).bravo() + " " + bravo + ")"
         )
      );
      this.tryAutoStart(level);
      return added;
   }

   public void leaveLobby(UUID id) {
      for (Map<UUID, Faction> lobby : this.lobbies.values()) {
         lobby.remove(id);
      }
   }

   public boolean leaveMatch(ServerPlayer player) {
      ConquestMatch match = this.activeContaining(player.m_20148_());
      if (match == null) {
         return false;
      }

      boolean ok = match.quitPlayer(player);
      if (match.isEnded()) {
         this.activeByWorld.values().removeIf(ConquestMatch::isEnded);
         this.lobbyWorlds.keySet().removeIf(key -> !this.activeByWorld.containsKey(key) || this.activeByWorld.get(key).isEnded());
      }

      Act0Battlefield.broadcastRoomList(player.m_20194_());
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
      return this.activeByWorld.values().stream().anyMatch(m -> !m.isEnded());
   }

   @Nullable
   public ConquestMatch active() {
      return this.activeByWorld.values().stream().filter(m -> !m.isEnded()).findFirst().orElse(null);
   }

   @Nullable
   public ConquestMatch activeFor(ServerLevel level) {
      ConquestMatch match = this.activeByWorld.get(level.m_46472_());
      return match != null && !match.isEnded() ? match : null;
   }

   @Nullable
   public ConquestMatch activeContaining(UUID playerId) {
      for (ConquestMatch match : this.activeByWorld.values()) {
         if (!match.isEnded() && match.contains(playerId)) {
            return match;
         }
      }

      return null;
   }

   public List<BattlefieldRoomDto> snapshotRooms(MinecraftServer server, UUID viewerId) {
      List<BattlefieldRoomDto> rows = new ArrayList<>();

      for (ServerLevel level : server.m_129785_()) {
         int minPlayers = this.minPlayersFor(level);
         int maxPlayers = this.maxPlayersFor(level);
         ResourceKey<Level> key = level.m_46472_();
         ConquestMatch match = this.activeByWorld.get(key);
         if (match != null && !match.isEnded()) {
            rows.add(
               new BattlefieldRoomDto(
                  "bf@" + key.m_135782_(),
                  this.battleNames.getOrDefault(key, defaultBattleName(key)),
                  false,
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
                  match.elapsedSeconds()
               )
            );
         } else {
            BattlefieldData data = BattlefieldData.get(level);
            if (data.isConquestReady()) {
               Map<UUID, Faction> lobby = this.lobbies.get(key);
               int cur = lobby != null ? lobby.size() : 0;
               boolean viewerIn = lobby != null && lobby.containsKey(viewerId);
               rows.add(
                  new BattlefieldRoomDto(
                     "bf@" + key.m_135782_(),
                     defaultBattleName(key),
                     false,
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
      return name.isBlank() ? key.m_135782_().toString() : name;
   }

   public void quickJoin(ServerPlayer player, String key) {
      ResourceKey<Level> levelKey = this.resolveQuickJoinKey(key);
      ConquestMatch match = levelKey != null ? this.activeByWorld.get(levelKey) : this.activeFor(player.m_284548_());
      if (match == null || match.isEnded()) {
         this.quickJoinStandby(player, key);
      } else if (match.contains(player.m_20148_())) {
         player.m_5661_(Component.m_237113_("§e你已在该大战场中"), true);
      } else {
         Faction faction = this.assignFactionForMatch(match.level(), match);
         if (faction == null) {
            player.m_5661_(Component.m_237113_("§c该大战场已满员"), true);
         } else {
            if (match.addLatecomer(player, faction)) {
               ResourceKey<Level> battleKey = levelKey != null ? levelKey : player.m_284548_().m_46472_();
               player.m_5661_(
                  Component.m_237113_(
                     "§a已加入 " + this.battleNames.getOrDefault(battleKey, defaultBattleName(battleKey)) + " §7- " + namesOf(match.level()).colored(faction)
                  ),
                  true
               );
            } else {
               player.m_5661_(Component.m_237113_("§c无法加入该大战场"), true);
            }
         }
      }
   }

   @Nullable
   private ResourceKey<Level> resolveQuickJoinKey(String key) {
      String raw = normalizeQuickJoinKey(key);
      if (raw.isBlank()) {
         return null;
      }

      if (raw.startsWith("bf@")) {
         raw = raw.substring(3).trim();
      }

      for (Entry<ResourceKey<Level>, ConquestMatch> e : this.activeByWorld.entrySet()) {
         if (!e.getValue().isEnded() && e.getKey().m_135782_().toString().equals(raw)) {
            return e.getKey();
         }
      }

      return null;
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

   private void quickJoinStandby(ServerPlayer player, String key) {
      MinecraftServer server = player.m_20194_();
      ServerLevel standbyLevel = this.resolveStandbyLevel(server, key, player.m_284548_());
      if (standbyLevel != null && BattlefieldData.get(standbyLevel).isConquestReady()) {
         Map<UUID, Faction> lobby = this.lobbyFor(standbyLevel);
         if (lobby.containsKey(player.m_20148_())) {
            player.m_5661_(Component.m_237113_("§e你已在候选名单中"), true);
         } else if (!this.joinLobby(player, standbyLevel)) {
            player.m_5661_(Component.m_237113_("§c该大战场已满员"), true);
         } else {
            Faction faction = lobby.get(player.m_20148_());
            player.m_5661_(Component.m_237113_("§a已加入候选名单 §7- " + namesOf(standbyLevel).colored(faction)), true);
            Act0Battlefield.broadcastRoomList(server);
            this.tryAutoStart(standbyLevel);
         }
      } else {
         player.m_5661_(Component.m_237113_("§c该大战场不存在或已结束"), true);
      }
   }

   @Nullable
   private ServerLevel resolveStandbyLevel(MinecraftServer server, String key, ServerLevel fallbackLevel) {
      String raw = normalizeQuickJoinKey(key);
      if (raw.isBlank()) {
         return fallbackLevel;
      }

      if (raw.startsWith("bf@")) {
         raw = raw.substring(3).trim();
      }

      ResourceLocation loc = ResourceLocation.m_135820_(raw);
      return loc == null ? null : server.m_129880_(ResourceKey.m_135785_(Registries.f_256858_, loc));
   }

   private void tryAutoStart(ServerLevel level) {
      if (this.activeFor(level) == null) {
         Map<UUID, Faction> lobby = this.lobbies.get(level.m_46472_());
         if (lobby != null && BattlefieldData.get(level).isConquestReady()) {
            if (lobby.size() >= this.minPlayersFor(level)) {
               this.start(level, ConquestRules.builder().startingTickets(BattlefieldData.get(level).ticketsRaw()).build());
            }
         }
      }
   }

   public int minPlayersFor(ServerLevel level) {
      return BattlefieldData.get(level).effectiveMinPlayers((Integer)BattlefieldConfig.MIN_PLAYERS_TO_START.get());
   }

   public int maxPlayersFor(ServerLevel level) {
      return BattlefieldData.get(level).effectiveMaxPlayers((Integer)BattlefieldConfig.MAX_PLAYERS.get());
   }

   @Nullable
   private Faction assignFactionForMatch(ServerLevel level, ConquestMatch match) {
      int max = this.maxPlayersFor(level);
      if (!MatchCapacity.hasRoom(match.totalMembers(), max)) {
         return null;
      }

      int sideCap = MatchCapacity.perSideCap(max);
      return LatecomerAssignment.randomFaction(match.memberCount(Faction.ALPHA), sideCap, match.memberCount(Faction.BRAVO), sideCap);
   }

   private boolean joinLobby(ServerPlayer player, ServerLevel level) {
      Map<UUID, Faction> lobby = this.lobbyFor(level);
      if (lobby.containsKey(player.m_20148_())) {
         return true;
      }

      int max = this.maxPlayersFor(level);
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

      lobby.put(player.m_20148_(), faction);
      return true;
   }

   private Map<UUID, Faction> lobbyFor(ServerLevel level) {
      return this.lobbies.computeIfAbsent(level.m_46472_(), ignored -> new LinkedHashMap<>());
   }

   @Nullable
   public String start(ServerLevel level, ConquestRules rules) {
      return this.start(level, rules, defaultBattleName(level.m_46472_()), null);
   }

   @Nullable
   public String start(ServerLevel level, ConquestRules rules, String battleName) {
      return this.start(level, rules, battleName, null);
   }

   @Nullable
   public String start(ServerLevel level, ConquestRules rules, String battleName, @Nullable String templateName) {
      if (this.activeFor(level) != null) {
         return "§c该世界已有进行中的大战场对局。";
      }

      Map<UUID, Faction> lobby = this.lobbyFor(level);
      if (lobby.isEmpty()) {
         return "§c还没有玩家选择阵营。";
      }

      BattlefieldData data = BattlefieldData.get(level);
      List<ControlPointDef> defs = data.points();
      if (!data.isConquestReady()) {
         return "§c该世界尚未布置完毕（据点/双方基地未设置）。";
      }

      if (templateName == null || templateName.isBlank()) {
         this.tryAutoSaveDefaultTemplate(level, data);
      }

      ServerLevel matchLevel;
      if (templateName != null && !templateName.isBlank()) {
         Path regionDir = MapTemplateManager.templateRegionPath(templateName, this.templateBasePath);

         try {
            MatchDimensionHelper.prepareMatchDimension(level.m_7654_(), regionDir);
         } catch (IOException e) {
            return "§c模板加载失败：" + e.getMessage();
         }

         matchLevel = MatchDimensionHelper.getMatchLevel(level.m_7654_());
         if (matchLevel == null) {
            return "§c战场维度尚未创建，请先进入一次该维度。";
         }

         MatchDimensionHelper.configureMatchLevel(matchLevel);
      } else {
         matchLevel = level;
      }

      ConquestMatch active = new ConquestMatch(matchLevel, level, rules, defs, new LinkedHashMap<>(lobby), data);
      this.activeByWorld.put(matchLevel.m_46472_(), active);
      this.battleNames.put(matchLevel.m_46472_(), normalizeBattleName(battleName, matchLevel.m_46472_()));
      this.lobbyWorlds.put(matchLevel.m_46472_(), level);
      lobby.clear();
      active.begin();
      return null;
   }

   public boolean stop(ServerLevel level) {
      ConquestMatch active = this.activeFor(level);
      if (active != null) {
         active.abort();
         this.activeByWorld.remove(level.m_46472_());
         this.battleNames.remove(level.m_46472_());
         this.lobbyWorlds.remove(level.m_46472_());
         return true;
      } else {
         return false;
      }
   }

   public void handleAction(ServerPlayer player, ActionPacket.Action action) {
      switch (action) {
         case JOIN:
            ConquestMatch active = this.activeFor(player.m_284548_());
            if (active == null) {
               long now = System.currentTimeMillis();
               Long last = this.lastLobbyJoinMs.get(player.m_20148_());
               if (last != null && now - last < 200L) {
                  return;
               }

               this.lastLobbyJoinMs.put(player.m_20148_(), now);
               if (!this.joinLobby(player, player.m_284548_())) {
                  player.m_213846_(Component.m_237113_("§c该大战场候选名单已满。"));
                  return;
               }

               Act0Battlefield.broadcastRoomList(player.m_20194_());
               this.tryAutoStart(player.m_284548_());
               return;
            }

            Faction faction = this.assignFactionForMatch(player.m_284548_(), active);
            if (faction == null) {
               player.m_213846_(Component.m_237113_("§c该对局已满员。"));
               return;
            }

            if (active.addLatecomer(player, faction)) {
               return;
            }

            player.m_213846_(Component.m_237113_("§c该世界对局进行中，无法加入。"));
            break;
         case LEAVE:
            this.leaveLobby(player.m_20148_());
            break;
         case START:
            if (!player.m_20310_(2)) {
               player.m_213846_(Component.m_237113_("§c只有管理员可以开局。"));
            } else {
               String err = this.start(
                  player.m_284548_(), ConquestRules.builder().startingTickets(BattlefieldData.get(player.m_284548_()).ticketsRaw()).build()
               );
               if (err == null) {
                  Act0Battlefield.broadcastRoomList(player.m_20194_());
                  return;
               }

               player.m_213846_(Component.m_237113_(err));
            }
            break;
         case STOP:
            if (player.m_20310_(2)) {
               this.stop(player.m_284548_());
               Act0Battlefield.broadcastRoomList(player.m_20194_());
               return;
            }

            player.m_213846_(Component.m_237113_("§c只有管理员可以停止。"));
            break;
         case OPEN:
            this.openFor(player);
            return;
         case REFRESH:
      }

      Act0Battlefield.broadcastRoomList(player.m_20194_());
   }

   public void openFor(ServerPlayer player) {
      BattlefieldNetwork.sendOpenBrowser(player);
   }

   @SubscribeEvent
   public void onCommand(CommandEvent event) {
      if (((CommandSourceStack)event.getParseResults().getContext().getSource()).m_81373_() instanceof ServerPlayer player) {
         if (!player.m_20310_(2) && this.activeContaining(player.m_20148_()) != null) {
            if (!ALLOWED_COMMANDS_IN_MATCH.contains(commandPath(event))) {
               event.setCanceled(true);
               player.m_213846_(Component.m_237113_("§c大战场中无法使用该指令，使用退出按钮可离开。"));
            }
         }
      }
   }

   private static String commandPath(CommandEvent event) {
      StringBuilder sb = new StringBuilder();

      for (ParsedCommandNode<CommandSourceStack> node : event.getParseResults().getContext().getNodes()) {
         if (sb.length() > 0) {
            sb.append(' ');
         }

         sb.append(node.getNode().getName());
      }

      return sb.toString();
   }

   @SubscribeEvent
   public void onRegisterCommands(RegisterCommandsEvent event) {
      Aew1Command.register(event.getDispatcher());
   }

   @SubscribeEvent
   public void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && !this.activeByWorld.isEmpty()) {
         List<ResourceKey<Level>> ended = new ArrayList<>();

         for (Entry<ResourceKey<Level>, ConquestMatch> e : this.activeByWorld.entrySet()) {
            e.getValue().tick();
            if (e.getValue().isEnded()) {
               ended.add(e.getKey());
            }
         }

         if (!ended.isEmpty()) {
            MinecraftServer server = event.getServer();

            for (ResourceKey<Level> key : ended) {
               ServerLevel lobbyLevel = this.lobbyWorlds.get(key);
               if (lobbyLevel != null) {
                  for (ServerPlayer player : server.m_6846_().m_11314_()) {
                     ConquestMatch match = this.activeByWorld.get(key);
                     if (match != null && match.contains(player.m_20148_())) {
                        player.m_8999_(lobbyLevel, player.m_20185_(), player.m_20186_(), player.m_20189_(), player.m_146908_(), player.m_146909_());
                     }
                  }
               }

               try {
                  MatchDimensionHelper.cleanupMatchDimension(server);
               } catch (IOException var10) {
               }

               this.activeByWorld.remove(key);
               this.battleNames.remove(key);
               this.lobbyWorlds.remove(key);
            }

            Act0Battlefield.broadcastRoomList(server);
         }
      }
   }

   @SubscribeEvent
   public void onLivingDeath(LivingDeathEvent event) {
      if (event.getEntity() instanceof ServerPlayer victim) {
         ConquestMatch active = this.activeContaining(victim.m_20148_());
         if (active != null) {
            if (active.onDeath(victim.m_20148_(), this.resolveKiller(event.getSource().m_7639_(), event.getSource().m_7640_()))) {
               event.setCanceled(true);
            }
         }
      }
   }

   @SubscribeEvent
   public void onLivingHurt(LivingHurtEvent event) {
      if (event.getEntity() instanceof ServerPlayer victim) {
         ConquestMatch active = this.activeContaining(victim.m_20148_());
         if (active != null) {
            UUID attacker = this.resolveKiller(event.getSource().m_7639_(), event.getSource().m_7640_());
            if (active.shouldCancelDamage(victim.m_20148_(), attacker)) {
               event.setCanceled(true);
            } else {
               if (active.isEnemyHit(victim.m_20148_(), attacker)) {
                  active.sendHitMarker(attacker);
               }

               active.onHurt(victim.m_20148_(), attacker);
            }
         }
      }
   }

   @SubscribeEvent
   public void onLivingJump(LivingJumpEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         ConquestMatch active = this.activeContaining(player.m_20148_());
         if (active != null && active.isDowned(player.m_20148_())) {
            Vec3 v = player.m_20184_();
            player.m_20334_(v.f_82479_, 0.0, v.f_82481_);
         }
      }
   }

   private UUID resolveKiller(Entity attacker, Entity direct) {
      if (attacker instanceof ServerPlayer killer) {
         return killer.m_20148_();
      } else {
         return direct instanceof Projectile projectile && projectile.m_19749_() instanceof ServerPlayer shooter ? shooter.m_20148_() : null;
      }
   }

   public void spotEnemy(ServerPlayer spotter, int targetId) {
      ConquestMatch match = this.activeContaining(spotter.m_20148_());
      if (match != null) {
         match.spotEnemy(spotter, targetId);
      }
   }

   public void markPing(ServerPlayer player, double x, double z) {
      ConquestMatch match = this.activeContaining(player.m_20148_());
      if (match != null) {
         match.broadcastPing(player, x, z);
      } else {
         BreakthroughMatch breakthrough = Act0Battlefield.BREAKTHROUGH_MANAGER.activeContaining(player.m_20148_());
         if (breakthrough != null) {
            breakthrough.broadcastPing(player, x, z);
         }
      }
   }

   public void handleDownedAction(ServerPlayer player, DownedActionPacket.Action action) {
      ConquestMatch match = this.activeContaining(player.m_20148_());
      if (match != null) {
         match.handleDownedAction(player, action);
      }
   }

   public boolean handleDeployGadget(ServerPlayer player, DeployableKind kind, ItemStack display) {
      ConquestMatch match = this.activeContaining(player.m_20148_());
      return match != null && match.handleDeployGadget(player, kind, display);
   }

   public boolean handleSquadAction(ServerPlayer player, int kind, int targetSquadId) {
      ConquestMatch match = this.activeContaining(player.m_20148_());
      return match != null && match.handleSquadAction(player, kind, targetSquadId);
   }

   public boolean handleSyringeRevive(ServerPlayer reviver, ServerPlayer target) {
      ConquestMatch match = this.activeContaining(reviver.m_20148_());
      return match != null && match.handleSyringeRevive(reviver, target);
   }

   public void handleReviveHeartbeat(ServerPlayer reviver, int targetEntityId, boolean active) {
      ConquestMatch match = this.activeContaining(reviver.m_20148_());
      if (match != null) {
         match.handleReviveHeartbeat(reviver, targetEntityId, active);
      }
   }

   public void handleDeployClassChange(ServerPlayer player, String classId) {
      ConquestMatch match = this.activeContaining(player.m_20148_());
      if (match != null) {
         match.handleDeployClassChange(player, classId);
      }
   }

   @SubscribeEvent
   public void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
      UUID id = event.getEntity().m_20148_();
      if (event.getEntity() instanceof ServerPlayer player) {
         this.leaveMatch(player);
      }

      this.leaveLobby(id);
   }

   @SubscribeEvent
   public void onPlayerLoggedIn(PlayerLoggedInEvent event) {
   }

   @SubscribeEvent
   public void onServerStopping(ServerStoppingEvent event) {
      for (ConquestMatch match : this.activeByWorld.values()) {
         match.abort();
      }

      this.activeByWorld.clear();
      this.battleNames.clear();
      this.lobbyWorlds.clear();
      this.lobbies.clear();
      BattlefieldLoadoutService.resetDiagnostics();
   }

   private static String defaultBattleName(ResourceKey<Level> key) {
      return key.m_135782_().m_135815_();
   }

   private static String normalizeBattleName(String name, ResourceKey<Level> key) {
      if (name != null && !name.isBlank()) {
         String trimmed = name.trim();
         return trimmed.length() > 32 ? trimmed.substring(0, 32) : trimmed;
      } else {
         return defaultBattleName(key);
      }
   }

   private void tryAutoSaveDefaultTemplate(ServerLevel level, BattlefieldData data) {
      List<MapTemplate> templates;
      try {
         templates = MapTemplateManager.listTemplates(this.templateBasePath);
      } catch (IOException e) {
         LOGGER.warn("读取模板列表失败，跳过默认模板自动生成: {}", e.getMessage());
         return;
      }

      if (templates.isEmpty()) {
         BattleArea area = data.effectiveArea();
         if (!area.isSet()) {
            LOGGER.warn("当前世界战斗区域未设置，跳过默认模板自动生成。");
         } else {
            try {
               MapTemplateManager.saveTemplate("default", level, area, this.templateBasePath);
               Component feedback = Component.m_237113_("§e首次使用，已自动将当前世界战斗区域保存为默认模板。");

               for (ServerPlayer player : level.m_6907_()) {
                  if (player.m_20310_(2)) {
                     player.m_213846_(feedback);
                  }
               }
            } catch (IOException e) {
               LOGGER.warn("自动保存默认模板失败: {}", e.getMessage());
            } catch (IllegalArgumentException e) {
               LOGGER.warn("默认模板参数无效: {}", e.getMessage());
            }
         }
      }
   }
}

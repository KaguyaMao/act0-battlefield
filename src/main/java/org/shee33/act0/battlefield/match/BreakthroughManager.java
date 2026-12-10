package org.shee33.act0.battlefield.match;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
import org.shee33.act0.battlefield.core.BreakthroughRules;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.FactionNames;
import org.shee33.act0.battlefield.core.LatecomerAssignment;
import org.shee33.act0.battlefield.core.MatchCapacity;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.data.ControlPointDef;
import org.shee33.act0.battlefield.deployable.DeployableKind;
import org.shee33.act0.battlefield.network.BattlefieldRoomDto;
import org.shee33.act0.battlefield.network.DownedActionPacket;
import org.slf4j.Logger;

public final class BreakthroughManager {
   private final Map<ResourceKey<Level>, Map<UUID, Faction>> lobbies = new LinkedHashMap<>();
   private final Map<ResourceKey<Level>, BreakthroughMatch> activeByWorld = new LinkedHashMap<>();
   private final Map<ResourceKey<Level>, String> battleNames = new LinkedHashMap<>();
   private final Map<ResourceKey<Level>, ServerLevel> lobbyWorlds = new LinkedHashMap<>();
   private final Map<ResourceKey<Level>, Long> matchStartedTick = new LinkedHashMap<>();
   private static final Logger LOGGER = LogUtils.getLogger();

   @Nullable
   public Faction join(ServerLevel level, ServerPlayer player) {
      if (!this.joinLobby(player, level)) {
         return null;
      }

      this.broadcastStatus(player.getServer());
      Act0Battlefield.broadcastRoomList(player.getServer());
      this.tryAutoStart(level);
      return this.lobbyFor(level).get(player.getUUID());
   }

   public void leaveLobby(UUID id) {
      for (Map<UUID, Faction> lobby : this.lobbies.values()) {
         lobby.remove(id);
      }
   }

   public boolean leave(ServerPlayer player) {
      BreakthroughMatch match = this.activeContaining(player.getUUID());
      if (match == null) {
         return false;
      }

      boolean ok = match.quitPlayer(player);
      if (match.isEnded()) {
         this.activeByWorld.values().removeIf(BreakthroughMatch::isEnded);
         this.lobbyWorlds.keySet().removeIf(key -> !this.activeByWorld.containsKey(key) || this.activeByWorld.get(key).isEnded());
         this.battleNames.keySet().removeIf(key -> !this.activeByWorld.containsKey(key));
         this.matchStartedTick.keySet().removeIf(key -> !this.activeByWorld.containsKey(key));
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
      return this.activeByWorld.values().stream().anyMatch(m -> !m.isEnded());
   }

   @Nullable
   public BreakthroughMatch active() {
      return this.activeByWorld.values().stream().filter(m -> !m.isEnded()).findFirst().orElse(null);
   }

   @Nullable
   public BreakthroughMatch activeFor(ServerLevel level) {
      BreakthroughMatch match = this.activeByWorld.get(level.dimension());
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

      for (ServerLevel level : server.getAllLevels()) {
         int minPlayers = this.minPlayersFor(level);
         int maxPlayers = this.maxPlayersFor(level);
         ResourceKey<Level> key = level.dimension();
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

   private String participantNamesFor(BreakthroughMatch match, @Nullable MinecraftServer server) {
      if (server == null) {
         return "";
      }

      List<String> names = new ArrayList<>();

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (match.contains(p.getUUID())) {
            names.add(p.getGameProfile().getName());
         }
      }

      return String.join(", ", names);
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
                     "§a已加入 " + this.battleNames.getOrDefault(battleKey, defaultBattleName(battleKey)) + " §7- " + namesOf(match.level()).colored(faction)
                  ),
                  true
               );
            } else {
               player.displayClientMessage(Component.literal("§c无法加入该突破对局"), true);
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

      if (raw.startsWith("bt@")) {
         raw = raw.substring(3).trim();
      }

      for (Entry<ResourceKey<Level>, BreakthroughMatch> e : this.activeByWorld.entrySet()) {
         if (!e.getValue().isEnded() && e.getKey().location().toString().equals(raw)) {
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

   public int minPlayersFor(ServerLevel level) {
      return BattlefieldData.get(level).effectiveMinPlayers((Integer)BattlefieldConfig.MIN_PLAYERS_TO_START.get());
   }

   public int maxPlayersFor(ServerLevel level) {
      return BattlefieldData.get(level).effectiveMaxPlayers((Integer)BattlefieldConfig.MAX_PLAYERS.get());
   }

   @Nullable
   private Faction assignFactionForMatch(ServerLevel level, BreakthroughMatch match) {
      int max = this.maxPlayersFor(level);
      if (!MatchCapacity.hasRoom(match.totalMembers(), max)) {
         return null;
      }

      int sideCap = MatchCapacity.perSideCap(max);
      return LatecomerAssignment.randomFaction(match.memberCount(Faction.ALPHA), sideCap, match.memberCount(Faction.BRAVO), sideCap);
   }

   private boolean joinLobby(ServerPlayer player, ServerLevel level) {
      Map<UUID, Faction> lobby = this.lobbyFor(level);
      if (lobby.containsKey(player.getUUID())) {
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

      lobby.put(player.getUUID(), faction);
      return true;
   }

   private Map<UUID, Faction> lobbyFor(ServerLevel level) {
      return this.lobbies.computeIfAbsent(level.dimension(), ignored -> new LinkedHashMap<>());
   }

   private void quickJoinStandby(ServerPlayer player, String key) {
      MinecraftServer server = player.getServer();
      ServerLevel standbyLevel = this.resolveStandbyLevel(server, key, player.serverLevel());
      if (standbyLevel != null && BattlefieldData.get(standbyLevel).isBreakthroughReady()) {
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
      String raw = normalizeQuickJoinKey(key);
      if (raw.isBlank()) {
         return fallbackLevel;
      }

      if (raw.startsWith("bt@")) {
         raw = raw.substring(3).trim();
      }

      ResourceLocation loc = ResourceLocation.tryParse(raw);
      return loc == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, loc));
   }

   private void tryAutoStart(ServerLevel level) {
      if (this.activeFor(level) == null) {
         Map<UUID, Faction> lobby = this.lobbies.get(level.dimension());
         if (lobby != null && BattlefieldData.get(level).isBreakthroughReady()) {
            if (lobby.size() >= this.minPlayersFor(level)) {
               this.start(level, BreakthroughRules.standard());
            }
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

      ServerLevel matchLevel = level;
      BreakthroughMatch active = new BreakthroughMatch(matchLevel, level, rules, defs, new LinkedHashMap<>(lobby), data);
      ResourceKey<Level> key = matchLevel.dimension();
      this.activeByWorld.put(key, active);
      this.battleNames.put(key, normalizeBattleName(battleName, key));
      this.lobbyWorlds.put(key, level);
      this.matchStartedTick.put(key, (long)matchLevel.getServer().getTickCount());
      lobby.clear();
      active.begin();
      return null;
   }

   public boolean stop(ServerLevel level) {
      BreakthroughMatch active = this.activeFor(level);
      if (active != null) {
         active.abort();
         ResourceKey<Level> key = level.dimension();
         this.activeByWorld.remove(key);
         this.battleNames.remove(key);
         this.lobbyWorlds.remove(key);
         this.matchStartedTick.remove(key);
         return true;
      } else {
         return false;
      }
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
               this.activeByWorld.remove(key);
               this.battleNames.remove(key);
               this.lobbyWorlds.remove(key);
               this.matchStartedTick.remove(key);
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

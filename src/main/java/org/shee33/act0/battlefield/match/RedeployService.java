package org.shee33.act0.battlefield.match;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.GameType;
import org.shee33.act0.battlefield.bot.mc.BotGunBridge;
import org.shee33.act0.battlefield.bot.mc.BotManager;
import org.shee33.act0.battlefield.bot.mc.BotSpawner;
import org.shee33.act0.battlefield.core.BattleArea;
import org.shee33.act0.battlefield.core.CapturePoint;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.PointSpawnRing;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.data.ControlPointDef;
import org.shee33.act0.battlefield.loadout.BattlefieldLoadoutService;
import org.shee33.act0.battlefield.loadout.LoadoutConfigService;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.DeployAllyDto;
import org.shee33.act0.battlefield.network.DeployLoadoutDto;
import org.shee33.act0.battlefield.network.DeployPointDto;
import org.shee33.act0.battlefield.network.DeploySquadMateDto;
import org.shee33.act0.battlefield.network.DeployStatusDto;
import org.slf4j.Logger;

public final class RedeployService {
   private static final Logger LOGGER = LogUtils.getLogger();
   private final MinecraftServer server;
   private final ServerLevel level;
   private final BattlefieldData data;
   private static final int MAX_FOOD_LEVEL = 20;
   private static final int STAND_SEARCH_RANGE = 4;
   private static final int[] ZERO_ONLY = new int[]{0};
   private static final int[] UP_DOWN = new int[]{1, -1};
   private final Map<UUID, Faction> factionOf;
   private final SquadManager squadManager;
   private final List<CapturePoint> points;
   private final List<ControlPointDef> defs;
   private final Map<UUID, Long> downedUntil;
   private final Map<UUID, Integer> escapeTicks;
   private final Map<UUID, Long> lastHurtTick;
   private final Consumer<UUID> cancelRevive;
   private final int redeployDelayTicks;
   private final int spawnProtectionTicks;
   private final String matchModeName;
   private final String arenaKey;
   private final Map<UUID, Long> redeployReadyTick = new LinkedHashMap<>();
   private final Map<UUID, String> deploySelection = new LinkedHashMap<>();
   private final Map<UUID, String> deployTarget = new LinkedHashMap<>();
   private final Map<UUID, GameType> redeployOriginalMode = new LinkedHashMap<>();
   private final Map<UUID, Long> protectedUntil = new LinkedHashMap<>();
   private final Map<UUID, Integer> spectateTarget = new LinkedHashMap<>();
   private final Map<UUID, RedeployService.PanState> deployPanState = new LinkedHashMap<>();
   private final Map<UUID, Long> lastSlotOverrideTick = new LinkedHashMap<>();
   private final Set<UUID> pendingLoadoutResync = new LinkedHashSet<>();
   private static final int MIN_SLOT_OVERRIDE_INTERVAL_TICKS = 2;
   private static final int PAN_DURATION_TICKS = 18;
   private boolean fireLocked;

   public RedeployService(
      ServerLevel level,
      BattlefieldData data,
      Map<UUID, Faction> factionOf,
      SquadManager squadManager,
      List<CapturePoint> points,
      List<ControlPointDef> defs,
      Map<UUID, Long> downedUntil,
      Map<UUID, Integer> escapeTicks,
      Map<UUID, Long> lastHurtTick,
      Consumer<UUID> cancelRevive,
      int spawnProtectionTicks,
      int redeployDelayTicks,
      String matchModeName,
      String arenaKey
   ) {
      this.server = level.getServer();
      this.level = level;
      this.data = data;
      this.factionOf = factionOf;
      this.squadManager = squadManager;
      this.points = points;
      this.defs = defs;
      this.downedUntil = downedUntil;
      this.escapeTicks = escapeTicks;
      this.lastHurtTick = lastHurtTick;
      this.cancelRevive = cancelRevive;
      this.spawnProtectionTicks = spawnProtectionTicks;
      this.redeployDelayTicks = redeployDelayTicks;
      this.matchModeName = matchModeName;
      this.arenaKey = arenaKey;
   }

   public boolean isRedeploying(UUID id) {
      return this.redeployReadyTick.containsKey(id) || this.deployPanState.containsKey(id);
   }

   public boolean consumeProtection(UUID id) {
      Long until = this.protectedUntil.get(id);
      if (until != null) {
         if (this.server.getTickCount() < until) {
            return true;
         }

         this.protectedUntil.remove(id);
      }

      return false;
   }

   public void removeProtection(UUID id) {
      this.protectedUntil.remove(id);
   }

   public void setFireLocked(boolean fireLocked) {
      this.fireLocked = fireLocked;
   }

   public void beginRedeploy(ServerPlayer player, Faction faction) {
      UUID id = player.getUUID();
      this.spectateTarget.put(id, this.nearestSquadmateEntityId(player, id, faction));
      long readyTick = this.server.getTickCount() + this.redeployDelayTicks;
      this.redeployReadyTick.put(id, readyTick);
      this.deploySelection.put(id, "");
      this.deployTarget.put(id, "");
      this.redeployOriginalMode.putIfAbsent(id, player.gameMode.getGameModeForPlayer());
      player.setGameMode(GameType.SPECTATOR);
      player.setInvulnerable(true);
      player.setDeltaMovement(0.0, 0.0, 0.0);
      this.teleportToDeployOverview(player, faction);
      if (!player.isSpectator()) {
         player.setGameMode(GameType.SPECTATOR);
      }

      player.setInvulnerable(true);
      player.setDeltaMovement(0.0, 0.0, 0.0);
      BattlefieldNetwork.sendDeploy(player, true, this.deployStatus(player));
      BattlefieldNetwork.sendDeployLoadout(player, this.deployLoadoutFor(player));
      this.pushLoadoutConfig(player);
      player.sendSystemMessage(Component.literal("§6选择部署点，准备重返战场。"));
   }

   public void tickHungerLock() {
      for (UUID id : this.factionOf.keySet()) {
         ServerPlayer p = this.player(id);
         if (p != null && p.level() == this.level) {
            FoodData food = p.getFoodData();
            food.setFoodLevel(20);
            food.setSaturation(0.0F);
            food.setExhaustion(0.0F);
         }
      }
   }

   public void processRedeployTick() {
      this.tickDeployPan();
      if (!this.redeployReadyTick.isEmpty()) {
         if (this.server.getTickCount() % 20L == 0L) {
            for (UUID id : new ArrayList<>(this.redeployReadyTick.keySet())) {
               ServerPlayer p = this.player(id);
               Faction faction = this.factionOf.get(id);
               if (p != null && faction != null) {
                  if (!p.isSpectator()) {
                     p.setGameMode(GameType.SPECTATOR);
                     p.setInvulnerable(true);
                     p.setDeltaMovement(0.0, 0.0, 0.0);
                  }

                  this.teleportToDeployOverview(p, faction);
                  BattlefieldNetwork.sendDeploy(p, true, this.deployStatus(p));
                  if (this.pendingLoadoutResync.remove(id)) {
                     BattlefieldNetwork.sendDeployLoadout(p, this.deployLoadoutFor(p));
                     this.pushLoadoutConfig(p);
                  }
               }
            }
         }
      }
   }

   public void handleDeployAction(ServerPlayer player, String kind) {
      UUID id = player.getUUID();
      Faction faction = this.factionOf.get(id);
      this.handleDeployAction(player, kind, faction != null ? this.bestDeployTarget(id, faction, normalizeDeployKind(kind)) : "");
   }

   public void refreshDeployStatus(ServerPlayer player) {
      UUID id = player.getUUID();
      Faction faction = this.factionOf.get(id);
      if (faction != null && this.redeployReadyTick.containsKey(id)) {
         BattlefieldNetwork.sendDeploy(player, true, this.deployStatus(player));
      } else {
         BattlefieldNetwork.sendDeploy(player, false, DeployStatusDto.inactive());
      }
   }

   public void handleClassChange(ServerPlayer player, String classId) {
      UUID id = player.getUUID();
      if (this.redeployReadyTick.containsKey(id)) {
         long now = this.server.getTickCount();
         if (isSlotOverrideThrottled(this.lastSlotOverrideTick.get(id), now)) {
            this.pendingLoadoutResync.add(id);
         } else {
            this.lastSlotOverrideTick.put(id, now);
            BattlefieldLoadoutService.setSelectedClass(player, this.arenaKey, classId);
            BattlefieldNetwork.sendDeployLoadout(player, this.deployLoadoutFor(player));
            this.pushLoadoutConfig(player);
         }
      }
   }

   static boolean isSlotOverrideThrottled(@Nullable Long lastTick, long nowTick) {
      return lastTick != null && nowTick - lastTick < 2L;
   }

   private DeployLoadoutDto deployLoadoutFor(ServerPlayer player) {
      Faction faction = this.factionOf.get(player.getUUID());
      return BattlefieldLoadoutService.readDeployLoadout(player, this.arenaKey, faction);
   }

   private void pushLoadoutConfig(ServerPlayer player) {
      BattlefieldNetwork.sendLoadoutConfig(player, LoadoutConfigService.snapshot(player, this.arenaKey));
      MatchFormationSession formations = MatchFormationSession.forArena(this.arenaKey);
      if (formations != null) {
         formations.pushLoadout(player);
      }
   }

   /** Re-sends the deploy-screen loadout summary after a formation pick changed it. */
   public void refreshDeployLoadout(ServerPlayer player) {
      if (this.redeployReadyTick.containsKey(player.getUUID())) {
         BattlefieldNetwork.sendDeployLoadout(player, this.deployLoadoutFor(player));
      }
   }

   public void handleDeployAction(ServerPlayer player, String kind, String targetId) {
      UUID id = player.getUUID();
      Faction faction = this.factionOf.get(id);
      MatchFormationSession formations = MatchFormationSession.forArena(this.arenaKey);
      if (formations != null && formations.isSelecting()) {
         // Nobody enters the field before both formations are decided: the loadout would be wrong.
         return;
      }

      if (faction != null && this.redeployReadyTick.containsKey(id)) {
         String normalized = normalizeDeployKind(kind);
         String target = targetId != null ? targetId : "";
         if (!this.canDeployTo(id, faction, normalized, target)) {
            BattlefieldNetwork.sendDeploy(player, true, this.deployStatus(player));
         } else {
            this.deploySelection.put(id, normalized);
            this.deployTarget.put(id, target);
            if (this.server.getTickCount() >= this.redeployReadyTick.getOrDefault(id, 0L)) {
               this.beginDeployPan(player, faction, normalized, target);
            } else {
               BattlefieldNetwork.sendDeploy(player, true, this.deployStatus(player));
            }
         }
      }
   }

   public void onPlayerLogin(ServerPlayer player, Faction faction) {
      UUID id = player.getUUID();
      if (this.redeployReadyTick.containsKey(id)) {
         this.redeployOriginalMode.putIfAbsent(id, player.gameMode.getGameModeForPlayer());
         player.setGameMode(GameType.SPECTATOR);
         player.setInvulnerable(true);
         player.setDeltaMovement(0.0, 0.0, 0.0);
         this.teleportToDeployOverview(player, faction);
         BattlefieldNetwork.sendDeploy(player, true, this.deployStatus(player));
      }
   }

   public void clearRedeployState(ServerPlayer player, boolean restoreOriginalMode) {
      UUID id = player.getUUID();
      this.redeployReadyTick.remove(id);
      this.deploySelection.remove(id);
      this.deployTarget.remove(id);
      this.spectateTarget.remove(id);
      this.deployPanState.remove(id);
      GameType original = this.redeployOriginalMode.remove(id);
      GameType targetMode = restoreOriginalMode && original != null ? original : GameType.ADVENTURE;
      if (targetMode == GameType.SPECTATOR) {
         targetMode = GameType.ADVENTURE;
      }

      player.setGameMode(targetMode);
      player.setInvulnerable(false);
      player.setDeltaMovement(0.0, 0.0, 0.0);
   }

   public void deployDirect(ServerPlayer player, Faction faction) {
      String kind = this.bestDeployKind(player.getUUID(), faction);
      this.beginDeployPan(player, faction, kind, this.bestDeployTarget(player.getUUID(), faction, kind));
   }

   public void clearAll() {
      this.redeployReadyTick.clear();
      this.deploySelection.clear();
      this.deployTarget.clear();
      this.redeployOriginalMode.clear();
      this.protectedUntil.clear();
      this.spectateTarget.clear();
      this.deployPanState.clear();
      this.lastSlotOverrideTick.clear();
      this.pendingLoadoutResync.clear();
   }

   public void clearLoadoutOverride(UUID id) {
      this.lastSlotOverrideTick.remove(id);
      this.pendingLoadoutResync.remove(id);
   }

   private int nearestSquadmateEntityId(ServerPlayer player, UUID id, Faction faction) {
      int best = -1;
      double bestDist = Double.MAX_VALUE;

      for (DeploySquadMateDto mate : this.squadManager.deploySquadMateDtos(id, faction)) {
         double dx = mate.x() - player.getX();
         double dy = mate.y() - player.getY();
         double dz = mate.z() - player.getZ();
         double dist = dx * dx + dy * dy + dz * dz;
         if (dist < bestDist) {
            bestDist = dist;
            best = mate.entityId();
         }
      }

      return best;
   }

   private DeployStatusDto deployStatus(ServerPlayer player) {
      UUID id = player.getUUID();
      Faction faction = this.factionOf.get(id);
      if (faction != null && this.redeployReadyTick.containsKey(id)) {
         BattlefieldData.BaseSpawn squad = this.squadManager.bestSquadSpawn(id, faction);
         BattlefieldData.BaseSpawn base = this.data.base(faction);
         List<DeployPointDto> pointDtos = this.deployPointDtos(faction);
         List<DeploySquadMateDto> squadDtos = this.squadManager.deploySquadMateDtos(id, faction);
         List<DeployAllyDto> allyDtos = this.deployAllyDtos(id, faction);
         boolean canSquad = squadDtos.stream().anyMatch(DeploySquadMateDto::deployable);
         boolean canPoint = pointDtos.stream().anyMatch(DeployPointDto::deployable);
         boolean canBase = base != null;
         long readyTick = this.redeployReadyTick.getOrDefault(id, (long)this.server.getTickCount());
         int remain = (int)Math.max(0L, readyTick - this.server.getTickCount());
         String selected = this.deploySelection.getOrDefault(id, "");
         String target = this.deployTarget.getOrDefault(id, "");
         if (!selected.isBlank() && !this.canDeployTo(id, faction, selected, target)) {
            selected = "";
            target = "";
            this.deploySelection.put(id, selected);
            this.deployTarget.put(id, target);
         }

         BattleArea area = this.data.mapViewArea();
         boolean areaExplicit = this.data.areaOverride().isSet();
         String mapName = this.server.getWorldData().getLevelName();
         return new DeployStatusDto(
            true,
            canSquad,
            canPoint,
            canBase,
            selected,
            target,
            remain,
            base != null ? base.x() : 0.0,
            base != null ? base.y() + 1.0 : 0.0,
            base != null ? base.z() : 0.0,
            squad != null ? squad.x() : 0.0,
            squad != null ? squad.y() + 1.0 : 0.0,
            squad != null ? squad.z() : 0.0,
            pointDtos,
            squadDtos,
            allyDtos,
            area.isSet(),
            area.minX(),
            area.minY(),
            area.minZ(),
            area.maxX(),
            area.maxY(),
            area.maxZ(),
            areaExplicit,
            areaBoundaryDtos(this.data),
            this.spectateTarget.getOrDefault(id, -1),
            this.matchModeName,
            mapName
         );
      } else {
         return DeployStatusDto.inactive();
      }
   }

   private static List<double[]> areaBoundaryDtos(BattlefieldData data) {
      List<double[]> out = new ArrayList<>();

      for (BlockPos p : data.areaBoundary()) {
         out.add(new double[]{p.getX() + 0.5, p.getZ() + 0.5});
      }

      return out;
   }

   private List<DeployPointDto> deployPointDtos(Faction faction) {
      List<DeployPointDto> list = new ArrayList<>();

      for (int i = 0; i < this.defs.size(); i++) {
         ControlPointDef def = this.defs.get(i);
         CapturePoint point = this.points.get(i);
         boolean deployable = this.pointDeployable(i, faction);
         List<double[]> boundary = new ArrayList<>(def.boundary().size());

         for (BlockPos v : def.boundary()) {
            boundary.add(new double[]{v.getX() + 0.5, v.getZ() + 0.5});
         }

         list.add(
            new DeployPointDto(
               Integer.toString(def.pointId()),
               def.name(),
               factionCode(point.owner()),
               deployable,
               def.pos().getX() + 0.5,
               def.pos().getY() + 1.5,
               def.pos().getZ() + 0.5,
               boundary
            )
         );
      }

      return list;
   }

   private List<DeployAllyDto> deployAllyDtos(UUID self, Faction faction) {
      List<DeployAllyDto> list = new ArrayList<>();

      for (UUID otherId : filterAllyCandidateIds(self, faction, this.factionOf, this.squadManager)) {
         ServerPlayer other = this.player(otherId);
         if (other != null && other.level() == this.level && other.isAlive() && !other.isSpectator() && !this.downedUntil.containsKey(otherId)) {
            list.add(
               new DeployAllyDto(otherId.toString(), other.getGameProfile().getName(), other.getId(), other.getX(), other.getY() + 1.0, other.getZ())
            );
         }
      }

      return list;
   }

   static List<UUID> filterAllyCandidateIds(UUID self, Faction selfFaction, Map<UUID, Faction> factionOf, SquadManager squadManager) {
      List<UUID> out = new ArrayList<>();

      for (Entry<UUID, Faction> e : factionOf.entrySet()) {
         UUID id = e.getKey();
         if (!id.equals(self) && e.getValue() == selfFaction && !squadManager.isSameSquad(self, id)) {
            out.add(id);
         }
      }

      return out;
   }

   private String bestDeployKind(UUID id, Faction faction) {
      if (this.squadManager.firstDeployableSquadMate(id, faction) != null) {
         return "squad";
      } else {
         return this.firstDeployablePointId(faction) != null ? "point" : "base";
      }
   }

   private String bestDeployTarget(UUID id, Faction faction, String kind) {
      if ("point".equals(kind)) {
         String point = this.firstDeployablePointId(faction);
         return point != null ? point : "";
      } else if ("squad".equals(kind)) {
         DeploySquadMateDto mate = this.squadManager.firstDeployableSquadMate(id, faction);
         return mate != null ? mate.id() : "";
      } else {
         return "";
      }
   }

   public boolean canDeployTo(ServerPlayer player, String kind, String targetId) {
      UUID id = player.getUUID();
      Faction faction = this.factionOf.get(id);
      return faction == null ? false : this.canDeployTo(id, faction, normalizeDeployKind(kind), targetId != null ? targetId : "");
   }

   private boolean canDeployTo(UUID id, Faction faction, String kind, String targetId) {
      return switch (kind) {
         case "squad" -> this.squadManager.squadMateSpawn(id, faction, targetId) != null;
         case "point" -> this.pointSpawn(faction, targetId) != null;
         case "base" -> this.data.base(faction) != null;
         default -> false;
      };
   }

   private static String normalizeDeployKind(String kind) {
      return !"squad".equals(kind) && !"point".equals(kind) && !"base".equals(kind) ? "base" : kind;
   }

   @Nullable
   private boolean pointDeployable(int index, Faction faction) {
      CapturePoint point = this.points.get(index);
      return point.owner() == faction && !point.deployBlocked();
   }

   private String firstDeployablePointId(Faction faction) {
      for (int i = 0; i < this.points.size(); i++) {
         if (this.pointDeployable(i, faction)) {
            return Integer.toString(this.defs.get(i).pointId());
         }
      }

      return null;
   }

   @Nullable
   private BattlefieldData.BaseSpawn pointSpawn(Faction faction, String targetId) {
      for (int i = 0; i < this.defs.size(); i++) {
         ControlPointDef def = this.defs.get(i);
         if (Integer.toString(def.pointId()).equals(targetId)) {
            if (!this.pointDeployable(i, faction)) {
               return null;
            }

            return this.peripheralSpawn(def, faction);
         }
      }

      return null;
   }

   private BattlefieldData.BaseSpawn peripheralSpawn(ControlPointDef def, Faction faction) {
      double centerX = def.pos().getX() + 0.5;
      double centerZ = def.pos().getZ() + 0.5;

      for (PointSpawnRing.Offset offset : PointSpawnRing.rankByEnemyDistance(
         PointSpawnRing.candidates(def.radius()), centerX, centerZ, this.enemyPositions(faction)
      )) {
         double x = centerX + offset.dx();
         double z = centerZ + offset.dz();
         Integer y = this.standableY(x, z, def.pos().getY());
         if (y != null) {
            return new BattlefieldData.BaseSpawn(x, y.intValue(), z, yawTowards(x, z, centerX, centerZ), 0.0F);
         }
      }

      return new BattlefieldData.BaseSpawn(centerX, def.pos().getY() + 1, centerZ, 0.0F, 0.0F);
   }

   private List<double[]> enemyPositions(Faction faction) {
      List<double[]> out = new ArrayList<>();

      for (Entry<UUID, Faction> e : this.factionOf.entrySet()) {
         if (e.getValue() != faction && !this.downedUntil.containsKey(e.getKey())) {
            ServerPlayer enemy = this.player(e.getKey());
            if (enemy != null && enemy.level() == this.level && enemy.isAlive() && !enemy.isSpectator()) {
               out.add(new double[]{enemy.getX(), enemy.getZ()});
            }
         }
      }

      return out;
   }

   @Nullable
   private Integer standableY(double x, double z, int baseY) {
      for (int d = 0; d <= 4; d++) {
         for (int sign : d == 0 ? ZERO_ONLY : UP_DOWN) {
            int y = baseY + sign * d;
            if (this.isStandable(x, y, z)) {
               return y;
            }
         }
      }

      return null;
   }

   private boolean isStandable(double x, int y, double z) {
      BlockPos feet = BlockPos.containing(x, y, z);
      return y - 1 >= this.level.getMinBuildHeight() && y + 1 < this.level.getMaxBuildHeight()
         ? !this.level.getBlockState(feet).blocksMotion() && !this.level.getBlockState(feet.above()).blocksMotion() && this.level.getBlockState(feet.below()).blocksMotion()
         : false;
   }

   static float yawTowards(double fromX, double fromZ, double toX, double toZ) {
      return (float)(Math.toDegrees(Math.atan2(toZ - fromZ, toX - fromX)) - 90.0);
   }

   private void teleportToDeployOverview(ServerPlayer player, Faction faction) {
      BattlefieldData.BaseSpawn view = this.deployOverviewSpawn(faction);
      player.teleportTo(this.level, view.x(), view.y(), view.z(), view.yaw(), view.pitch());
      player.setDeltaMovement(0.0, 0.0, 0.0);
   }

   private BattlefieldData.BaseSpawn deployOverviewSpawn(Faction faction) {
      double minX = Double.MAX_VALUE;
      double maxX = -Double.MAX_VALUE;
      double minZ = Double.MAX_VALUE;
      double maxZ = -Double.MAX_VALUE;
      double maxY = this.level.getMinBuildHeight() + 64;

      for (ControlPointDef def : this.defs) {
         minX = Math.min(minX, def.pos().getX());
         maxX = Math.max(maxX, def.pos().getX());
         minZ = Math.min(minZ, def.pos().getZ());
         maxZ = Math.max(maxZ, def.pos().getZ());
         maxY = Math.max(maxY, def.pos().getY());
      }

      BattlefieldData.BaseSpawn a = this.data.base(Faction.ALPHA);
      BattlefieldData.BaseSpawn b = this.data.base(Faction.BRAVO);

      for (BattlefieldData.BaseSpawn spawn : new BattlefieldData.BaseSpawn[]{a, b}) {
         if (spawn != null) {
            minX = Math.min(minX, spawn.x());
            maxX = Math.max(maxX, spawn.x());
            minZ = Math.min(minZ, spawn.z());
            maxZ = Math.max(maxZ, spawn.z());
            maxY = Math.max(maxY, spawn.y());
         }
      }

      if (minX == Double.MAX_VALUE) {
         BattlefieldData.BaseSpawn fallback = this.data.base(faction);
         return fallback != null
            ? new BattlefieldData.BaseSpawn(fallback.x(), fallback.y() + 64.0, fallback.z(), 180.0F, 90.0F)
            : new BattlefieldData.BaseSpawn(0.5, maxY + 64.0, 0.5, 180.0F, 90.0F);
      } else {
         double cx = (minX + maxX) * 0.5;
         double cz = (minZ + maxZ) * 0.5;
         double span = Math.max(maxX - minX, maxZ - minZ);
         double height = Math.max(48.0, Math.min(140.0, span * 0.65 + 32.0));
         return new BattlefieldData.BaseSpawn(cx + 0.5, maxY + height, cz + 0.5, 180.0F, 90.0F);
      }
   }

   @Nullable
   private BattlefieldData.BaseSpawn resolveSpawn(UUID id, Faction f, String kind, String targetId) {
      BattlefieldData.BaseSpawn spawn = switch (kind) {
         case "squad" -> this.squadManager.squadMateSpawn(id, f, targetId);
         case "point" -> this.pointSpawn(f, targetId);
         default -> this.data.base(f);
      };
      return spawn != null ? spawn : this.data.base(f);
   }

   private void beginDeployPan(ServerPlayer p, Faction f, String kind, String targetId) {
      UUID id = p.getUUID();
      BattlefieldData.BaseSpawn spawn = this.resolveSpawn(id, f, kind, targetId);
      boolean hasSpawn = spawn != null;
      double endX = hasSpawn ? spawn.x() : p.getX();
      double endY = hasSpawn ? spawn.y() : p.getY();
      double endZ = hasSpawn ? spawn.z() : p.getZ();
      float endYaw = hasSpawn ? spawn.yaw() : p.getYRot();
      float endPitch = hasSpawn ? spawn.pitch() : p.getXRot();
      this.redeployReadyTick.remove(id);
      this.deploySelection.remove(id);
      this.deployTarget.remove(id);
      double startX = p.getX();
      double startY = p.getY();
      double startZ = p.getZ();
      float startYaw = p.getYRot();
      float startPitch = p.getXRot();
      this.deployPanState
         .put(
            id,
            new RedeployService.PanState(
               f, kind, targetId, hasSpawn, startX, startY, startZ, startYaw, startPitch, endX, endY, endZ, endYaw, endPitch, this.server.getTickCount()
            )
         );
      BattlefieldNetwork.sendDeployPan(p, startX, startY, startZ, startYaw, startPitch, endX, endY, endZ, endYaw, endPitch, 18);
      BattlefieldNetwork.sendDeploy(p, false, DeployStatusDto.inactive());
   }

   private void tickDeployPan() {
      if (!this.deployPanState.isEmpty()) {
         for (UUID id : new ArrayList<>(this.deployPanState.keySet())) {
            RedeployService.PanState pan = this.deployPanState.get(id);
            ServerPlayer p = this.player(id);
            if (p == null) {
               this.deployPanState.remove(id);
            } else {
               long elapsed = this.server.getTickCount() - pan.startTick();
               if (elapsed >= 18L) {
                  this.deployPanState.remove(id);
                  this.finishDeploy(p, pan);
               } else {
                  float t = easeOutCubic(Mth.clamp((float)elapsed / 18.0F, 0.0F, 1.0F));
                  double x = Mth.lerp(t, pan.startX(), pan.endX());
                  double y = Mth.lerp(t, pan.startY(), pan.endY());
                  double z = Mth.lerp(t, pan.startZ(), pan.endZ());
                  float yaw = pan.startYaw() + Mth.wrapDegrees(pan.endYaw() - pan.startYaw()) * t;
                  float pitch = Mth.lerp(t, pan.startPitch(), pan.endPitch());
                  ConnectionSafeTeleport.teleport(p, x, y, z, yaw, pitch);
                  p.setDeltaMovement(0.0, 0.0, 0.0);
               }
            }
         }
      }
   }

   private static float easeOutCubic(float t) {
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   private void finishDeploy(ServerPlayer p, RedeployService.PanState pan) {
      UUID id = p.getUUID();
      BotManager.INSTANCE.onRespawn(id);
      p.teleportTo(this.level, pan.endX(), pan.endY(), pan.endZ(), pan.endYaw(), pan.endPitch());
      p.setDeltaMovement(0.0, 0.0, 0.0);
      p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
      if (pan.hasSpawn()) {
         BattlefieldNetwork.sendDeploySpawnFx(p, this.deployLocationLabel(pan.kind(), pan.targetId(), pan.faction()));
         BattlefieldFx.deployLanding(this.level, pan.endX(), pan.endY(), pan.endZ(), pan.faction());
      }

      this.clearRedeployState(p, false);
      this.escapeTicks.remove(id);
      this.downedUntil.remove(id);
      this.cancelRevive.accept(id);
      p.setPose(Pose.STANDING);
      BattlefieldLoadoutService.apply(p, this.arenaKey, this.factionOf.get(id));
      this.drawIssuedGunForBot(p);
      p.setHealth(p.getMaxHealth());
      p.getFoodData().setFoodLevel(20);
      this.lastHurtTick.remove(id);
      p.removeEffect(MobEffects.REGENERATION);
      this.protectedUntil.put(id, (long)this.server.getTickCount() + this.spawnProtectionTicks);
      p.sendSystemMessage(Component.literal("§a已部署，短暂无敌保护已启动。"));
      BattlefieldNetwork.sendDeploy(p, false, DeployStatusDto.inactive());
      BattlefieldNetwork.sendFireLock(p, this.fireLocked);
   }

   private void drawIssuedGunForBot(ServerPlayer p) {
      if (BotSpawner.isBot(p)) {
         if (!BotGunBridge.drawMainHand(p)) {
            LOGGER.warn("[ACT0] bot {} 部署后主手没有 TaCZ 枪械，本次配装未发到武器，它将无法开火", p.getGameProfile().getName());
         }
      }
   }

   private String deployLocationLabel(String kind, String targetId, Faction f) {
      if ("point".equals(kind)) {
         for (ControlPointDef def : this.defs) {
            if (Integer.toString(def.pointId()).equals(targetId)) {
               return def.name();
            }
         }
      }

      if ("squad".equals(kind)) {
         return "小队信标";
      } else {
         return f == Faction.ALPHA ? "ALPHA基地" : "BRAVO基地";
      }
   }

   @Nullable
   public BattlefieldData.BaseSpawn livingSquadmateSpawn(UUID self) {
      return this.squadManager.livingSquadmateSpawn(self);
   }

   @Nullable
   public BattlefieldData.BaseSpawn forwardSpawn(Faction f) {
      BattlefieldData.BaseSpawn enemyBase = this.data.base(f.opponent());
      ControlPointDef best = null;
      double bestDist = Double.MAX_VALUE;

      for (int i = 0; i < this.points.size(); i++) {
         if (this.points.get(i).owner() == f) {
            ControlPointDef def = this.defs.get(i);
            if (enemyBase == null) {
               best = def;
               break;
            }

            double dx = def.pos().getX() - enemyBase.x();
            double dz = def.pos().getZ() - enemyBase.z();
            double d = dx * dx + dz * dz;
            if (d < bestDist) {
               bestDist = d;
               best = def;
            }
         }
      }

      return best == null
         ? null
         : new BattlefieldData.BaseSpawn(best.pos().getX() + 0.5, best.pos().getY() + 1, best.pos().getZ() + 0.5, 0.0F, 0.0F);
   }

   @Nullable
   public BattlefieldData.BaseSpawn baseSpawn(Faction f) {
      return this.data.base(f);
   }

   @Nullable
   private ServerPlayer player(UUID id) {
      return this.server.getPlayerList().getPlayer(id);
   }

   private static int factionCode(@Nullable Faction faction) {
      if (faction == Faction.ALPHA) {
         return 1;
      } else {
         return faction == Faction.BRAVO ? 2 : 0;
      }
   }

   private record PanState(
      Faction faction,
      String kind,
      String targetId,
      boolean hasSpawn,
      double startX,
      double startY,
      double startZ,
      float startYaw,
      float startPitch,
      double endX,
      double endY,
      double endZ,
      float endYaw,
      float endPitch,
      long startTick
   ) {
   }
}

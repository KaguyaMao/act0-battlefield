package org.shee33.act0.battlefield.match;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team.Visibility;
import org.shee33.act0.battlefield.BattlefieldConfig;
import org.shee33.act0.battlefield.bot.mc.BotManager;
import org.shee33.act0.battlefield.core.CapturePoint;
import org.shee33.act0.battlefield.core.ConquestRules;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.formation.FlowStep;
import org.shee33.act0.battlefield.core.MatchPhase;
import org.shee33.act0.battlefield.core.SquadJoinRules;
import org.shee33.act0.battlefield.core.SupplyRules;
import org.shee33.act0.battlefield.core.TicketPool;
import org.shee33.act0.battlefield.data.ArenaKey;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.data.ControlPointDef;
import org.shee33.act0.battlefield.deployable.DeployableKind;
import org.shee33.act0.battlefield.deployable.DeployableService;
import org.shee33.act0.battlefield.integration.MatchResultBroadcaster;
import org.shee33.act0.battlefield.network.BattleHudDto;
import org.shee33.act0.battlefield.network.BattleResultDto;
import org.shee33.act0.battlefield.network.BattleTabDto;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.CapturePointEventPacket;
import org.shee33.act0.battlefield.network.ControlPointHudDto;
import org.shee33.act0.battlefield.network.DownedActionPacket;
import org.shee33.act0.battlefield.network.DownedMateDto;
import org.shee33.act0.battlefield.network.SquadMateHudDto;
import org.shee33.act0.battlefield.network.SquadRosterDto;
import org.shee33.act0.battlefield.network.TabEntryDto;
import org.shee33.act0.battlefield.reg.BattlefieldRegistry;

public final class ConquestMatch {
   private final int captureInterval;
   private final double captureDelta;
   private final int hudInterval;
   private final int iffSyncInterval;
   private final int breathHealDelayTicks;
   private final int escapeBoundaryTicks;
   private final int downedDurationTicks;
   private final int reviveDurationTicks;
   private final MinecraftServer server;
   private final ServerLevel level;
   private final ServerLevel lobbyLevel;
   private final ConquestRules rules;
   private final TicketPool tickets;
   private final List<ControlPointDef> defs;
   private final List<CapturePoint> points;
   private static final double PING_MAX_RANGE = 256.0;
   private final Map<UUID, Faction> factionOf = new LinkedHashMap<>();
   private final SquadManager squadManager;
   private final KillTracker killTracker;
   private final RedeployService redeployService;
   private final String arenaKey;
   private final Map<UUID, Long> lastHurtTick = new LinkedHashMap<>();
   private final List<PlayerTeam> nameTagTeams = new ArrayList<>();
   private final Map<UUID, Set<UUID>> visibleEnemyGlows = new LinkedHashMap<>();
   private static final double FRIENDLY_GLOW_RANGE = 32.0;
   private final BattlefieldData data;
   private final Map<UUID, Integer> escapeTicks = new LinkedHashMap<>();
   private final Map<UUID, Long> downedUntil = new LinkedHashMap<>();
   private final Map<UUID, Double> downedLastGoodY = new LinkedHashMap<>();
   private static final double DOWNED_MAX_Y_RISE_PER_TICK = 0.2;
   private final Map<UUID, NonNullList<ItemStack>> downedInventoryCache = new LinkedHashMap<>();
   private final Map<UUID, UUID> revivingTarget = new LinkedHashMap<>();
   private final Map<UUID, Long> revivingStarted = new LinkedHashMap<>();
   private final Map<UUID, Long> revivingHeartbeat = new LinkedHashMap<>();
   private final Map<UUID, Integer> revivingDuration = new LinkedHashMap<>();
   private final DeployableService deployables = new DeployableService();
   private boolean deployablesWereSent = false;
   private final Map<UUID, Integer> lastRosterHash = new LinkedHashMap<>();
   private static final double REVIVE_VIEW_DOT = 0.5;
   private static final int REVIVE_HEARTBEAT_TIMEOUT_TICKS = 10;
   private final Map<UUID, Long> spottedUntil = new LinkedHashMap<>();
   private final Map<UUID, Long> spotFirstTick = new LinkedHashMap<>();
   private final Map<UUID, Long> lastSpotTick = new LinkedHashMap<>();
   private static final long SPOT_DURATION_TICKS = 100L;
   private static final long SPOT_MIN_INTERVAL_TICKS = 4L;
   private final Map<UUID, Integer> captureTime = new LinkedHashMap<>();
   private final Map<UUID, ConquestMatch.PendingDeath> pendingDeaths = new LinkedHashMap<>();
   private final Map<UUID, Integer> lastHudHash = new LinkedHashMap<>();
   private final Map<UUID, Integer> lastTabHash = new LinkedHashMap<>();
   private final Map<UUID, Long> callHelpCooldownUntil = new LinkedHashMap<>();
   private static final int CALL_HELP_COOLDOWN_TICKS = 60;
   private final Map<Integer, Long> defendNotificationCooldown = new LinkedHashMap<>();
   private final Map<Integer, CapturePoint.CaptureStatus> lastCaptureStatus = new LinkedHashMap<>();
   private boolean ended;
   private boolean paused;
   @Nullable
   private Faction winner;
   private int captureAccum;
   private int hudAccum;
   private int iffAccum;
   private long startedTick;
   private int startCountdownTicks;
   private int startCountdownLastSecond = -1;
   private long alphaEmptySinceTick = -1L;
   private long bravoEmptySinceTick = -1L;
   private static final long EMPTY_FACTION_TIMEOUT_TICKS = 1200L;
   /** Formation vote/reveal before the deploy countdown; null = legacy map presets. */
   @Nullable
   private final MatchFormationSession formations;

   public ConquestMatch(
      ServerLevel level, ServerLevel lobbyLevel, ConquestRules rules, List<ControlPointDef> defs, Map<UUID, Faction> roster, BattlefieldData data
   ) {
      this.server = level.getServer();
      this.level = level;
      this.lobbyLevel = lobbyLevel;
      this.rules = rules;
      this.data = data;
      this.captureInterval = (Integer)BattlefieldConfig.CAPTURE_INTERVAL.get();
      this.captureDelta = this.captureInterval / 20.0;
      this.hudInterval = (Integer)BattlefieldConfig.HUD_INTERVAL.get();
      int squadSize = Math.min(4, (Integer)BattlefieldConfig.SQUAD_SIZE.get());
      int redeployDelayTicks = (Integer)BattlefieldConfig.REDEPLOY_DELAY_TICKS.get();
      int spawnProtectionTicks = (Integer)BattlefieldConfig.SPAWN_PROTECTION_TICKS.get();
      double squadDeployEnemyBlockRadius = (Double)BattlefieldConfig.SQUAD_DEPLOY_ENEMY_BLOCK_RADIUS.get();
      this.iffSyncInterval = (Integer)BattlefieldConfig.IFF_SYNC_INTERVAL.get();
      this.breathHealDelayTicks = (Integer)BattlefieldConfig.BREATH_HEAL_DELAY_TICKS.get();
      this.escapeBoundaryTicks = (Integer)BattlefieldConfig.ESCAPE_BOUNDARY_TICKS.get();
      this.downedDurationTicks = (Integer)BattlefieldConfig.DOWNED_DURATION_TICKS.get();
      this.reviveDurationTicks = (Integer)BattlefieldConfig.REVIVE_DURATION_TICKS.get();
      this.tickets = new TicketPool(rules.startingTickets());
      this.defs = new ArrayList<>(defs);
      this.points = new ArrayList<>(defs.size());

      for (ControlPointDef def : this.defs) {
         this.points.add(new CapturePoint(def.pointId(), def.name()));
      }

      this.factionOf.putAll(roster);
      this.killTracker = new KillTracker(this.factionOf, this.server, this.points, this.defs);

      for (UUID id : roster.keySet()) {
         this.killTracker.initPlayer(id);
      }

      this.squadManager = new SquadManager(squadSize, this.factionOf);
      this.squadManager.buildSquads();
      this.squadManager.initDeployContext(this::player, level, this.downedUntil, squadDeployEnemyBlockRadius);
      this.arenaKey = ArenaKey.of(lobbyLevel);
      this.redeployService = new RedeployService(
         level,
         data,
         this.factionOf,
         this.squadManager,
         this.points,
         defs,
         this.downedUntil,
         this.escapeTicks,
         this.lastHurtTick,
         this::cancelRevive,
         spawnProtectionTicks,
         redeployDelayTicks,
         "征服模式",
         this.arenaKey
      );
      this.formations = MatchFormationSession.open(
         this.server,
         this.arenaKey,
         "征服",
         this.factionOf,
         this.squadManager::squadIdOf,
         this.data::factionNames,
         this.redeployService::refreshDeployLoadout,
         MatchFormationSession.conquestFirstSide()
      );
   }

   public void begin() {
      boolean selecting = this.formationSelecting();
      // While formations are voted on, the deploy countdown waits; see startDeployCountdown().
      this.startCountdownTicks = selecting ? 0 : (Integer)BattlefieldConfig.START_COUNTDOWN_TICKS.get();
      this.startCountdownLastSecond = -1;
      this.setupNameTagTeams();

      for (Entry<UUID, Faction> e : this.factionOf.entrySet()) {
         ServerPlayer p = this.player(e.getKey());
         if (p != null) {
            this.beginRedeploy(p, e.getValue());
            p.sendSystemMessage(Component.literal("§6大战场即将开始！你属于 " + this.coloredFaction(e.getValue()) + "§6，在部署界面选好配装和部署点后点确认进入对局。"));
         }
      }

      if (selecting) {
         this.formations.broadcastFlow();
         this.showTitle("§e编制投票", "§7双方依次投票选择本局编制", 5, 30, 8);
      } else {
         this.showTitle("§e准备", "§7部署界面选好配装与部署点，5 秒后对局开始", 5, 30, 8);
      }

      this.broadcastHud();
   }

   private boolean formationSelecting() {
      return this.formations != null && this.formations.isSelecting();
   }

   /** Called once the formation reveal ends: starts the usual deploy countdown. */
   private void startDeployCountdown() {
      this.startCountdownTicks = (Integer)BattlefieldConfig.START_COUNTDOWN_TICKS.get();
      this.startCountdownLastSecond = -1;
      this.setupNameTagTeams();
      for (UUID id : this.factionOf.keySet()) {
         ServerPlayer p = this.player(id);
         if (p != null) {
            this.redeployService.refreshDeployLoadout(p);
            this.redeployService.refreshDeployStatus(p);
         }
      }

      this.showTitle("§e准备", "§7部署界面选好兵种、配装与部署点", 5, 30, 8);
   }

   @Nullable
   public MatchFormationSession formations() {
      return this.formations;
   }

   public boolean addLatecomer(ServerPlayer player, Faction faction) {
      UUID id = player.getUUID();
      if (!this.ended && faction != null && !this.factionOf.containsKey(id)) {
         this.factionOf.put(id, faction);
         this.killTracker.initPlayer(id);
         RelativeTeamSync.reset(id);
         this.squadManager.assignLatecomer(id, faction);
         this.setupNameTagTeams();
         this.beginRedeploy(player, faction);
         if (this.formations != null) {
            this.formations.onMemberJoined(player);
         }

         this.broadcast("§b" + player.getGameProfile().getName() + " §7加入了 " + this.coloredFaction(faction) + "§7。");
         this.broadcastHud();
         return true;
      } else {
         return false;
      }
   }

   public boolean quitPlayer(ServerPlayer player) {
      UUID id = player.getUUID();
      Faction faction = this.factionOf.remove(id);
      if (faction == null) {
         return false;
      }

      this.clearRelativeTeamsFor(player);
      this.clearEnemyGlowFor(player);
      this.clearEnemyGlowTarget(player);
      if (this.formations != null) {
         this.formations.onMemberLeft(id);
         this.formations.clearClient(player);
      }

      this.clearRedeployState(player, true);
      MatchReturnLocation.returnToMainWorld(player, this.data);
      player.getInventory().clearContent();
      BattlefieldNetwork.clearHud(player);
      BattlefieldNetwork.sendFireLock(player, false);
      this.killTracker.removePlayer(id);
      this.redeployService.removeProtection(id);
      this.redeployService.clearLoadoutOverride(id);
      this.lastHurtTick.remove(id);
      this.escapeTicks.remove(id);
      this.downedUntil.remove(id);
      this.downedLastGoodY.remove(id);
      this.downedInventoryCache.remove(id);
      this.pendingDeaths.remove(id);
      this.cancelRevive(id);
      this.lastHudHash.remove(id);
      this.lastTabHash.remove(id);
      this.callHelpCooldownUntil.remove(id);
      this.squadManager.removeMember(id);
      this.setupNameTagTeams();
      this.broadcast("§e" + player.getGameProfile().getName() + " §7退出了本对局。");
      player.sendSystemMessage(Component.literal("§7已退出大战场。"));
      if (this.factionOf.isEmpty()) {
         this.ended = true;
         this.clearAllEnemyGlows();
         this.clearAllRelativeTeams();
         this.clearNameTagTeams();
      } else {
         this.broadcastHud();
      }

      return true;
   }

   private void checkEmptyFactionTimeout() {
      long now = this.server.getTickCount();
      boolean alphaEmpty = this.factionOf.values().stream().noneMatch(f -> f == Faction.ALPHA);
      boolean bravoEmpty = this.factionOf.values().stream().noneMatch(f -> f == Faction.BRAVO);
      if (!alphaEmpty || bravoEmpty) {
         this.alphaEmptySinceTick = -1L;
      } else if (this.alphaEmptySinceTick < 0L) {
         this.alphaEmptySinceTick = now;
      } else if (now - this.alphaEmptySinceTick >= 1200L) {
         this.end(Faction.BRAVO);
         return;
      }

      if (!bravoEmpty || alphaEmpty) {
         this.bravoEmptySinceTick = -1L;
      } else if (this.bravoEmptySinceTick < 0L) {
         this.bravoEmptySinceTick = now;
      } else if (now - this.bravoEmptySinceTick >= 1200L) {
         this.end(Faction.ALPHA);
      }
   }

   public void tick() {
      if (!this.ended && !this.paused) {
         this.checkEmptyFactionTimeout();
         if (!this.ended && this.formationSelecting()) {
            if (this.formations.tick()) {
               this.startDeployCountdown();
            }

            if (++this.hudAccum >= this.hudInterval) {
               this.hudAccum = 0;
               this.broadcastHud();
            }

            return;
         }

         if (!this.ended) {
            if (this.startCountdownTicks > 0) {
               this.tickStartCountdown();
               if (++this.hudAccum >= this.hudInterval) {
                  this.hudAccum = 0;
                  this.broadcastHud();
               }
            } else {
               if (++this.captureAccum >= this.captureInterval) {
                  this.captureAccum = 0;
                  this.resolveCaptureAndBleed();
                  if (this.ended) {
                     return;
                  }
               }

               this.processRedeployTick();
               this.squadManager.tick(this.server.getTickCount());
               if (++this.iffAccum >= this.iffSyncInterval) {
                  this.iffAccum = 0;
                  this.syncEnemyIdentification();
               }

               this.redeployService.tickHungerLock();
               this.tickBreathHealing();
               this.tickEscapeBoundary();
               this.tickDownedPlayers();
               this.tickRevives();
               this.deployables.tick(this.level, this.server.getTickCount(), this::sameFaction, this.downedUntil::containsKey);
               this.tickSpotted();
               if (!this.ended) {
                  if (++this.hudAccum >= this.hudInterval) {
                     this.hudAccum = 0;
                     this.broadcastHud();
                  }
               }
            }
         }
      }
   }

   public ConquestMatch.ZoneOccupancy occupancyOf(ControlPointDef def) {
      int alpha = 0;
      int bravo = 0;

      for (Entry<UUID, Faction> e : this.factionOf.entrySet()) {
         ServerPlayer p = this.holdingPlayer(e.getKey());
         if (p != null && def.contains(p.getX(), p.getY(), p.getZ())) {
            if (e.getValue() == Faction.ALPHA) {
               alpha++;
            } else {
               bravo++;
            }
         }
      }

      return new ConquestMatch.ZoneOccupancy(alpha, bravo);
   }

   @Nullable
   private ServerPlayer holdingPlayer(UUID id) {
      ServerPlayer p = this.player(id);
      return p != null && p.level() == this.level && p.isAlive() && !p.isSpectator() && !this.downedUntil.containsKey(id) ? p : null;
   }

   private void creditHoldTime(ControlPointDef def, @Nullable Faction owner) {
      if (owner != null) {
         for (Entry<UUID, Faction> e : this.factionOf.entrySet()) {
            if (e.getValue() == owner) {
               ServerPlayer p = this.holdingPlayer(e.getKey());
               if (p != null && def.contains(p.getX(), p.getY(), p.getZ())) {
                  this.captureTime.merge(e.getKey(), this.captureInterval, Integer::sum);
               }
            }
         }
      }
   }

   private void resolveCaptureAndBleed() {
      for (int i = 0; i < this.points.size(); i++) {
         CapturePoint point = this.points.get(i);
         ControlPointDef def = this.defs.get(i);
         ConquestMatch.ZoneOccupancy occupancy = this.occupancyOf(def);
         int alpha = occupancy.alpha();
         int bravo = occupancy.bravo();
         this.creditHoldTime(def, point.owner());
         double maxTickets = Math.max(1.0, this.rules.startingTickets());
         int alphaEffective = alpha;
         int bravoEffective = bravo;
         if (this.tickets.tickets(Faction.ALPHA) / maxTickets < 0.7) {
            alphaEffective = (int)Math.ceil(alpha * 1.5);
         }

         if (this.tickets.tickets(Faction.BRAVO) / maxTickets < 0.7) {
            bravoEffective = (int)Math.ceil(bravo * 1.5);
         }

         int pointId = this.defs.get(i).pointId();
         Faction ownerBeforeTick = point.owner();
         CapturePoint.CaptureStatus prevStatus = this.lastCaptureStatus.getOrDefault(pointId, CapturePoint.CaptureStatus.IDLE);
         boolean wasActiveContest = prevStatus == CapturePoint.CaptureStatus.CONTESTED
            || prevStatus == CapturePoint.CaptureStatus.CAPTURING
            || prevStatus == CapturePoint.CaptureStatus.NEUTRALIZED;
         CapturePoint.CaptureStatus st = point.tick(alphaEffective, bravoEffective, this.rules, this.captureDelta);
         this.lastCaptureStatus.put(pointId, st);
         if (st == CapturePoint.CaptureStatus.CAPTURED) {
            Faction owner = point.owner();
            if (owner != null) {
               this.broadcast(this.coloredFaction(owner) + " §7占领了据点 §e" + point.displayName());
               this.playToAll((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), 1.0F);
               this.actionBarNear(point.displayName(), def, this.coloredFaction(owner) + " §a已控制 " + point.displayName());
               this.rewardAttackOrder(this.defs.get(i).pointId(), owner);
               CapturePointEventPacket.Kind kind = ownerBeforeTick == null
                  ? CapturePointEventPacket.Kind.CAPTURED_NEW
                  : CapturePointEventPacket.Kind.CAPTURED_RECOVERED;
               this.sendCapturePointEvent(pointId, kind, factionCode(owner));
               Vec3 fxPos = def.zone().getCenter();
               BattlefieldFx.captureBurst(this.level, fxPos.x, fxPos.y, fxPos.z, owner);
            }
         } else if (st == CapturePoint.CaptureStatus.NEUTRALIZED) {
            this.broadcast("§7据点 §e" + point.displayName() + " §7已被中立化");
            this.playToAll((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.value(), 0.7F);
            this.clearDefendOrder(this.defs.get(i).pointId());
            this.sendCapturePointEvent(pointId, CapturePointEventPacket.Kind.LOST, factionCode(ownerBeforeTick));
            Vec3 fxPos = def.zone().getCenter();
            BattlefieldFx.lost(this.level, fxPos.x, fxPos.y, fxPos.z);
         } else if (st == CapturePoint.CaptureStatus.CONTESTED) {
            this.playNear(point.displayName(), def, (SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), 0.4F);
            this.notifyDefendOrder(point, this.defs.get(i).pointId());
            if (!wasActiveContest) {
               this.sendCapturePointEvent(pointId, CapturePointEventPacket.Kind.STARTED, 0);
               Vec3 fxPos = def.zone().getCenter();
               BattlefieldFx.contestStart(this.level, fxPos.x, fxPos.y, fxPos.z);
            }
         } else if (st == CapturePoint.CaptureStatus.CAPTURING) {
            Faction pushing = alpha > 0 ? Faction.ALPHA : Faction.BRAVO;
            this.actionBarNear(point.displayName(), def, this.coloredFaction(pushing) + " §7正在占领 " + point.displayName());
            if (!wasActiveContest) {
               this.sendCapturePointEvent(pointId, CapturePointEventPacket.Kind.STARTED, factionCode(pushing));
               Vec3 fxPos = def.zone().getCenter();
               BattlefieldFx.contestStart(this.level, fxPos.x, fxPos.y, fxPos.z);
            }
         }
      }

      int alphaPoints = this.ownedCount(Faction.ALPHA);
      int bravoPoints = this.ownedCount(Faction.BRAVO);
      this.tickets.bleed(alphaPoints, bravoPoints, this.rules, this.captureDelta);
      Faction w = this.tickets.winner();
      if (w != null) {
         this.end(w);
      }
   }

   private void rewardAttackOrder(int pointId, Faction capturer) {
      for (Entry<Integer, SquadManager.SquadOrder> e : this.squadManager.getActiveOrders().entrySet()) {
         SquadManager.SquadOrder order = e.getValue();
         if (order.attack() && order.pointId() == pointId) {
            LinkedHashSet<UUID> members = this.squadManager.getSquads().get(e.getKey());
            if (members != null && !members.isEmpty()) {
               UUID first = members.iterator().next();
               if (this.factionOf.get(first) == capturer) {
                  this.squadBroadcast(e.getKey(), "§6★ 小队完成了攻击命令！据点已占领。");
                  this.tickets.addTickets(capturer, 5);
                  this.squadBroadcast(e.getKey(), "§a" + this.coloredFaction(capturer) + " §7获得 +5 票数奖励。");
                  this.squadManager.clearOrder(e.getKey());
               }
            }
         }
      }
   }

   private void clearDefendOrder(int pointId) {
      for (Entry<Integer, SquadManager.SquadOrder> e : this.squadManager.getActiveOrders().entrySet()) {
         SquadManager.SquadOrder order = e.getValue();
         if (!order.attack() && order.pointId() == pointId) {
            this.squadManager.clearOrder(e.getKey());
            this.squadBroadcast(e.getKey(), "§7据点已被中立化，防御命令已取消。");
         }
      }
   }

   private void notifyDefendOrder(CapturePoint point, int pointId) {
      Faction owner = point.owner();
      if (owner != null) {
         long now = this.server.getTickCount();

         for (Entry<Integer, SquadManager.SquadOrder> e : this.squadManager.getActiveOrders().entrySet()) {
            SquadManager.SquadOrder order = e.getValue();
            if (!order.attack() && order.pointId() == pointId) {
               LinkedHashSet<UUID> members = this.squadManager.getSquads().get(e.getKey());
               if (members != null && !members.isEmpty()) {
                  UUID first = members.iterator().next();
                  if (this.factionOf.get(first) == owner) {
                     Long last = this.defendNotificationCooldown.get(e.getKey());
                     if (last == null || now - last >= 600L) {
                        this.defendNotificationCooldown.put(e.getKey(), now);
                        this.squadBroadcast(e.getKey(), "§e▣ 正在防守据点！保住这个位置。");
                     }
                  }
               }
            }
         }
      }
   }

   private void squadBroadcast(int squadId, String msg) {
      LinkedHashSet<UUID> members = this.squadManager.getSquads().get(squadId);
      if (members != null) {
         Component component = Component.literal(msg);

         for (UUID uid : members) {
            ServerPlayer p = this.player(uid);
            if (p != null) {
               p.sendSystemMessage(component);
            }
         }
      }
   }

   private void tickStartCountdown() {
      int secs = Math.max(0, (int)Math.ceil(this.startCountdownTicks / 20.0));
      if (secs != this.startCountdownLastSecond) {
         this.startCountdownLastSecond = secs;
         if (secs > 0) {
            this.showTitle("§e§l" + secs, "§7准备进入大战场", 0, 16, 4);
            this.playToAll((SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), 1.0F + (5 - secs) * 0.12F);
         }
      }

      this.startCountdownTicks--;
      if (this.startCountdownTicks <= 0) {
         this.startCountdownTicks = 0;
         this.startedTick = this.server.getTickCount();
         this.sendFireLockToAll(false);
         this.sendMatchStartFxToAll();
         this.showTitle("§a§l战斗开始", "", 2, 24, 8);
         if (this.formations != null) {
            this.formations.setStep(FlowStep.BATTLE);
         }

         this.playToAll(SoundEvents.PLAYER_LEVELUP, 1.0F);
         this.broadcast("§a大战场正式开始！");
      }
   }

   public boolean onDeath(UUID victimId, @Nullable UUID killerId) {
      if (this.ended) {
         return false;
      }

      if (this.downedUntil.containsKey(victimId)) {
         return false;
      }

      Faction f = this.factionOf.get(victimId);
      if (f == null) {
         return false;
      }

      ServerPlayer p = this.player(victimId);
      if (p != null) {
         this.clearEnemyGlowFor(p);
         this.clearEnemyGlowTarget(p);
         p.clearFire();
         p.getFoodData().setFoodLevel(20);
         this.enterDowned(p, f, killerId);
      }

      Faction killerFaction = killerId != null ? this.factionOf.get(killerId) : null;
      this.pendingDeaths.put(victimId, new ConquestMatch.PendingDeath(killerId, killerFaction, f));
      this.lastHurtTick.remove(victimId);
      this.killTracker.onDowned(victimId, killerId);
      Faction w = this.tickets.winner();
      if (w != null) {
         this.end(w);
      } else {
         this.broadcastHud();
      }

      return true;
   }

   private void consumePendingDeath(UUID victimId) {
      ConquestMatch.PendingDeath pending = this.pendingDeaths.remove(victimId);
      if (pending != null) {
         Faction victimFaction = pending.victimFaction();
         this.killTracker.recordDeath(victimId);
         this.tickets.onDeath(victimFaction, this.rules);
         this.killTracker.handleKillCredit(victimId, pending.killerId());
      }
   }

   public void onHurt(UUID victimId, @Nullable UUID attackerId) {
      if (!this.ended && this.factionOf.containsKey(victimId)) {
         this.sendDamageDirection(victimId, attackerId);
         this.lastHurtTick.put(victimId, (long)this.server.getTickCount());
         ServerPlayer p = this.player(victimId);
         if (p != null) {
            p.removeEffect(MobEffects.REGENERATION);
         }

         if (attackerId != null && !attackerId.equals(victimId) && !this.downedUntil.containsKey(victimId) && !this.downedUntil.containsKey(attackerId)) {
            this.killTracker.recordHit(victimId, attackerId, this.server.getTickCount());
         }
      }
   }

   public void broadcastPing(ServerPlayer from, double x, double z) {
      UUID id = from.getUUID();
      if (this.factionOf.containsKey(id)) {
         double dx = x - from.getX();
         double dz = z - from.getZ();
         if (!(dx * dx + dz * dz > 65536.0)) {
            for (UUID mateId : this.factionOf.keySet()) {
               if (mateId.equals(id) || this.squadManager.isSameSquad(id, mateId)) {
                  ServerPlayer mate = this.player(mateId);
                  if (mate != null) {
                     BattlefieldNetwork.sendPing(mate, x, z);
                  }
               }
            }
         }
      }
   }

   public void sendDamageDirection(UUID victimId, @Nullable UUID attackerId) {
      if (attackerId != null && !attackerId.equals(victimId)) {
         ServerPlayer victim = this.player(victimId);
         ServerPlayer attacker = this.player(attackerId);
         if (victim != null && attacker != null) {
            float bearing = (float)Math.atan2(attacker.getX() - victim.getX(), -(attacker.getZ() - victim.getZ()));
            BattlefieldNetwork.sendDamageDirection(victim, bearing);
         }
      }
   }

   public ServerLevel level() {
      return this.level;
   }

   public boolean isEnemyHit(UUID victimId, @Nullable UUID attackerId) {
      if (victimId != null && attackerId != null && !victimId.equals(attackerId)) {
         Faction victimFaction = this.factionOf.get(victimId);
         Faction attackerFaction = this.factionOf.get(attackerId);
         return victimFaction != null && attackerFaction != null && victimFaction != attackerFaction;
      } else {
         return false;
      }
   }

   public void sendHitMarker(@Nullable UUID attackerId) {
      if (attackerId != null) {
         ServerPlayer attacker = this.player(attackerId);
         if (attacker != null) {
            BattlefieldNetwork.sendHitFeedback(attacker, false);
         }
      }
   }

   public boolean shouldCancelDamage(UUID victimId, @Nullable UUID attackerId) {
      if (!this.factionOf.containsKey(victimId)) {
         return false;
      } else if (this.formationSelecting() || this.startCountdownTicks > 0) {
         return true;
      } else if (this.redeployService.isRedeploying(victimId)) {
         return true;
      } else if (this.downedUntil.containsKey(victimId)) {
         return true;
      } else {
         ServerPlayer victim = this.player(victimId);
         if (victim != null && victim.isSpectator()) {
            return true;
         } else if (this.redeployService.consumeProtection(victimId)) {
            return true;
         } else if (attackerId != null && !attackerId.equals(victimId)) {
            Faction vf = this.factionOf.get(victimId);
            Faction af = this.factionOf.get(attackerId);
            return vf != null && vf == af;
         } else {
            return false;
         }
      }
   }

   public void onPlayerLogin(ServerPlayer player) {
      UUID id = player.getUUID();
      Faction faction = this.factionOf.get(id);
      if (faction != null) {
         if (this.downedUntil.containsKey(id)) {
            this.downedUntil.remove(id);
            this.downedLastGoodY.remove(id);
            player.removeAllEffects();
            player.setPose(Pose.STANDING);
            player.sendSystemMessage(Component.literal("§c你掉线时倒地过久，已阵亡。"));
            this.beginRedeploy(player, faction);
         } else {
            BattlefieldNetwork.sendVanillaHudMode(player, this.data.vanillaHudMode(), this.data.pointZoneHud());
            this.redeployService.onPlayerLogin(player, faction);
            if (this.formations != null) {
               this.formations.onMemberJoined(player);
            }

            if (!this.redeployService.isRedeploying(id)) {
               player.setInvulnerable(false);
               BattlefieldNetwork.sendBattleHud(player, this.buildHudFor(player));
               BattlefieldNetwork.sendBattleTab(player, this.buildTabFor(player));
            }
         }
      }
   }

   private void beginRedeploy(ServerPlayer player, Faction faction) {
      this.downedInventoryCache.remove(player.getUUID());
      BattlefieldNetwork.sendFireLock(player, false);
      BattlefieldNetwork.sendDownedClearedFeedback(player);
      this.redeployService.beginRedeploy(player, faction);
   }

   private void processRedeployTick() {
      this.redeployService.processRedeployTick();
   }

   public void handleDeployAction(ServerPlayer player, String kind) {
      this.redeployService.handleDeployAction(player, kind);
   }

   public void refreshDeployStatus(ServerPlayer player) {
      this.redeployService.refreshDeployStatus(player);
   }

   public void handleDeployAction(ServerPlayer player, String kind, String targetId) {
      this.redeployService.handleDeployAction(player, kind, targetId);
   }

   public boolean canDeployTo(ServerPlayer player, String kind, String targetId) {
      return this.redeployService.canDeployTo(player, kind, targetId);
   }

   public void handleDeployClassChange(ServerPlayer player, String classId) {
      this.redeployService.handleClassChange(player, classId);
   }

   private void deploy(ServerPlayer p, Faction f) {
      this.redeployService.deployDirect(p, f);
   }

   private void clearRedeployState(ServerPlayer player, boolean restoreOriginalMode) {
      this.redeployService.clearRedeployState(player, restoreOriginalMode);
   }

   @Nullable
   private BattlefieldData.BaseSpawn livingSquadmateSpawn(UUID self) {
      return this.squadManager.livingSquadmateSpawn(self);
   }

   @Nullable
   private BattlefieldData.BaseSpawn forwardSpawn(Faction f) {
      return this.redeployService.forwardSpawn(f);
   }

   private void end(Faction w) {
      if (!this.ended) {
         if (this.formations != null) {
            this.formations.close();
         }

         BotManager.INSTANCE.onMatchEnded(this.level.dimension());
         this.ended = true;
         this.winner = w;
         this.clearNameTagTeams();
         this.broadcast("§6§l对局结束：" + this.coloredFaction(w) + " §6§l取得票数压制。");
         this.broadcastServerResult(w);
         this.broadcastMatchResult(w);

         for (Entry<UUID, Faction> e : this.factionOf.entrySet()) {
            ServerPlayer p = this.player(e.getKey());
            if (p != null) {
               if (this.redeployService.isRedeploying(e.getKey())) {
                  this.clearRedeployState(p, true);
               } else {
                  p.setInvulnerable(false);
               }

               this.sendPersonalResult(p, e.getValue(), w);
               BattlefieldNetwork.sendBattleResult(p, this.buildResultFor(p, w));
               MatchReturnLocation.returnToMainWorld(p, this.data);
               p.getInventory().clearContent();
               BattlefieldNetwork.clearHud(p);
            }
         }

         this.redeployService.clearAll();
         this.deployables.clearAll(this.level);
         this.lastHurtTick.clear();
         this.escapeTicks.clear();
         this.downedUntil.clear();
         this.downedLastGoodY.clear();
         this.downedInventoryCache.clear();
         this.pendingDeaths.clear();
         this.revivingTarget.clear();
         this.revivingStarted.clear();
         this.revivingHeartbeat.clear();
         this.killTracker.clearTransient();
         this.spottedUntil.clear();
         this.spotFirstTick.clear();
         this.lastSpotTick.clear();
         this.captureTime.clear();
         this.callHelpCooldownUntil.clear();
         this.defendNotificationCooldown.clear();
         this.lastCaptureStatus.clear();
         this.lastHudHash.clear();
         this.lastTabHash.clear();
         this.clearAllEnemyGlows();
         this.clearAllRelativeTeams();
         this.sendFireLockToAll(false);
      }
   }

   private void sendPersonalResult(ServerPlayer player, Faction mine, Faction winner) {
      boolean won = mine == winner;
      this.sendTitle(player, won ? "§a§l胜利" : "§c§l失败", this.coloredFaction(winner) + " §7取得胜利", 5, 60, 15);
      UUID id = player.getUUID();
      player.sendSystemMessage(
         Component.literal(
            "§6战报 §8| "
               + (won ? "§a胜利" : "§c失败")
               + " §8| §7剩余票数 "
               + this.coloredFaction(Faction.ALPHA)
               + " §f"
               + this.tickets.displayTickets(Faction.ALPHA)
               + " §8/ "
               + this.coloredFaction(Faction.BRAVO)
               + " §f"
               + this.tickets.displayTickets(Faction.BRAVO)
               + " §8| §7你的 K/D §e"
               + this.killTracker.killsOf(id)
               + "§7/§c"
               + this.killTracker.deathsOf(id)
         )
      );
   }

   private void broadcastServerResult(Faction winner) {
      ConquestMatch.TopKiller top = this.topKiller();
      String mvp = top.kills() > 0 ? " §8| §7击杀王 §e" + top.name() + " §7(" + top.kills() + "杀)" : "";
      String cap = "";
      int capTime = 0;

      for (Entry<UUID, Integer> e : this.captureTime.entrySet()) {
         if (e.getValue() > capTime) {
            capTime = e.getValue();
            ServerPlayer p = this.player(e.getKey());
            cap = p != null ? p.getGameProfile().getName() : "?";
         }
      }

      String cp = capTime > 0 ? " §8| §7占点王 §e" + cap + " §7(" + capTime / 20 + "秒)" : "";
      int bestK = 0;
      int bestId = 0;

      for (Entry<Integer, LinkedHashSet<UUID>> e : this.squadManager.getSquads().entrySet()) {
         int t = e.getValue().stream().mapToInt(uid -> this.killTracker.killsOf(uid)).sum();
         if (t > bestK) {
            bestK = t;
            bestId = e.getKey();
         }
      }

      String sq = bestK > 0 ? " §8| §7最佳小队 §e第" + displaySquad(bestId) + "小队 §7(" + bestK + "杀)" : "";
      Component message = Component.literal(
         "§6[ACT0赛果] §f大战场 · 征服 §8| §a"
            + this.factionName(winner)
            + " §7胜出 §8| §7票数 "
            + this.coloredFaction(Faction.ALPHA)
            + " §f"
            + this.tickets.displayTickets(Faction.ALPHA)
            + " §8/ "
            + this.coloredFaction(Faction.BRAVO)
            + " §f"
            + this.tickets.displayTickets(Faction.BRAVO)
            + mvp
            + cp
            + sq
      );

      for (ServerPlayer online : this.server.getPlayerList().getPlayers()) {
         online.sendSystemMessage(message);
      }
   }

   private void broadcastMatchResult(Faction winner) {
      ConquestMatch.TopKiller top = this.topKiller();
      MatchResultBroadcaster.sendBattlefieldResult(
         this.battleId(),
         "大战场",
         this.elapsedSeconds(),
         this.factionName(winner),
         List.of(this.factionName(winner)),
         top.name(),
         top.kills(),
         this.factionName(Faction.ALPHA)
            + " "
            + this.tickets.displayTickets(Faction.ALPHA)
            + " / "
            + this.factionName(Faction.BRAVO)
            + " "
            + this.tickets.displayTickets(Faction.BRAVO)
      );
   }

   private String battleId() {
      return this.level.dimension().location() + ":" + this.startedTick;
   }

   private ConquestMatch.TopKiller topKiller() {
      UUID topId = null;
      int topKills = -1;

      for (Entry<UUID, Integer> e : this.killTracker.getKills().entrySet()) {
         int value = e.getValue() == null ? 0 : e.getValue();
         if (topId == null || value > topKills || value == topKills && this.nameOf(e.getKey()).compareToIgnoreCase(this.nameOf(topId)) < 0) {
            topId = e.getKey();
            topKills = value;
         }
      }

      return topId == null ? new ConquestMatch.TopKiller("暂无击杀王", 0) : new ConquestMatch.TopKiller(this.nameOf(topId), Math.max(0, topKills));
   }

   private String nameOf(UUID id) {
      ServerPlayer p = this.player(id);
      return p != null ? p.getGameProfile().getName() : id.toString().substring(0, 8);
   }

   private static int displaySquad(int squadId) {
      return squadId >= 101 ? squadId - 100 : Math.max(0, squadId);
   }

   private BattleResultDto buildResultFor(ServerPlayer viewer, Faction winner) {
      List<TabEntryDto> entries = new ArrayList<>();

      for (Entry<UUID, Faction> e : this.factionOf.entrySet()) {
         UUID id = e.getKey();
         ServerPlayer p = this.player(id);
         String name = p != null ? p.getGameProfile().getName() : id.toString().substring(0, 8);
         int ping = p != null ? p.latency : -1;
         entries.add(
            new TabEntryDto(
               name,
               factionCode(e.getValue()),
               this.killTracker.killsOf(id),
               this.killTracker.deathsOf(id),
               ping,
               p == null ? 2 : (this.downedUntil.containsKey(id) ? 3 : 0),
               displaySquad(this.squadManager.getSquadOf().getOrDefault(id, 0))
            )
         );
      }

      entries.sort(Comparator.comparingInt(TabEntryDto::kills).reversed().thenComparingInt(TabEntryDto::deaths).thenComparing(TabEntryDto::name));
      UUID viewerId = viewer.getUUID();
      String topCapturer = "";
      int topCapturerTime = 0;

      for (Entry<UUID, Integer> e : this.captureTime.entrySet()) {
         if (e.getValue() > topCapturerTime) {
            topCapturerTime = e.getValue();
            ServerPlayer p = this.player(e.getKey());
            topCapturer = p != null ? p.getGameProfile().getName() : "?";
         }
      }

      int bestSquadKills = 0;
      int bestSquadId = 0;

      for (Entry<Integer, LinkedHashSet<UUID>> e : this.squadManager.getSquads().entrySet()) {
         int total = e.getValue().stream().mapToInt(id -> this.killTracker.killsOf(id)).sum();
         if (total > bestSquadKills) {
            bestSquadKills = total;
            bestSquadId = e.getKey();
         }
      }

      String bestSquad = bestSquadId > 0 ? "第" + displaySquad(bestSquadId) + "小队" : "";
      return new BattleResultDto(
         factionCode(winner),
         factionCode(this.factionOf.get(viewerId)),
         this.tickets.displayTickets(Faction.ALPHA),
         this.tickets.displayTickets(Faction.BRAVO),
         this.factionName(Faction.ALPHA),
         this.factionName(Faction.BRAVO),
         this.killTracker.killsOf(viewerId),
         this.killTracker.deathsOf(viewerId),
         entries,
         topCapturer,
         topCapturerTime / 20,
         bestSquad,
         bestSquadKills,
         this.elapsedSeconds(),
         0,
         0
      );
   }

   public void abort() {
      if (!this.ended) {
         if (this.formations != null) {
            this.formations.close();
         }

         this.ended = true;
         this.clearNameTagTeams();

         for (UUID id : this.factionOf.keySet()) {
            ServerPlayer p = this.player(id);
            if (p != null) {
               if (this.redeployService.isRedeploying(id)) {
                  this.clearRedeployState(p, true);
                  p.setInvulnerable(false);
               }

               MatchReturnLocation.returnToMainWorld(p, this.data);
               p.getInventory().clearContent();
               BattlefieldNetwork.clearHud(p);
            }
         }

         this.redeployService.clearAll();
         this.deployables.clearAll(this.level);
         this.lastHurtTick.clear();
         this.escapeTicks.clear();
         this.downedUntil.clear();
         this.downedLastGoodY.clear();
         this.downedInventoryCache.clear();
         this.pendingDeaths.clear();
         this.revivingTarget.clear();
         this.revivingStarted.clear();
         this.revivingHeartbeat.clear();
         this.killTracker.clearTransient();
         this.spottedUntil.clear();
         this.spotFirstTick.clear();
         this.lastSpotTick.clear();
         this.captureTime.clear();
         this.callHelpCooldownUntil.clear();
         this.defendNotificationCooldown.clear();
         this.lastCaptureStatus.clear();
         this.lastHudHash.clear();
         this.lastTabHash.clear();
         this.clearAllEnemyGlows();
         this.clearAllRelativeTeams();
         this.sendFireLockToAll(false);
      }
   }

   private void setupNameTagTeams() {
      this.clearNameTagTeams();
      Scoreboard scoreboard = this.server.getScoreboard();
      PlayerTeam alpha = this.createNameTagTeam(scoreboard, Faction.ALPHA);
      PlayerTeam bravo = this.createNameTagTeam(scoreboard, Faction.BRAVO);

      for (Entry<UUID, Faction> e : this.factionOf.entrySet()) {
         ServerPlayer p = this.player(e.getKey());
         if (p != null) {
            scoreboard.addPlayerToTeam(p.getScoreboardName(), e.getValue() == Faction.ALPHA ? alpha : bravo);
         }
      }
   }

   private PlayerTeam createNameTagTeam(Scoreboard scoreboard, Faction faction) {
      String teamName = this.scoreboardTeamName(faction);
      PlayerTeam existing = scoreboard.getPlayerTeam(teamName);
      if (existing != null) {
         scoreboard.removePlayerTeam(existing);
      }

      PlayerTeam team = scoreboard.addPlayerTeam(teamName);
      team.setNameTagVisibility(Visibility.HIDE_FOR_OTHER_TEAMS);
      team.setColor(faction == Faction.ALPHA ? ChatFormatting.BLUE : ChatFormatting.RED);
      this.nameTagTeams.add(team);
      return team;
   }

   private void clearNameTagTeams() {
      if (!this.nameTagTeams.isEmpty()) {
         Scoreboard scoreboard = this.server.getScoreboard();

         for (PlayerTeam team : new ArrayList<>(this.nameTagTeams)) {
            PlayerTeam live = scoreboard.getPlayerTeam(team.getName());
            if (live != null) {
               scoreboard.removePlayerTeam(live);
            }
         }

         this.nameTagTeams.clear();
      }
   }

   private String scoreboardTeamName(Faction faction) {
      String suffix = faction == Faction.ALPHA ? "a" : "b";
      String base = "bf" + Integer.toHexString(System.identityHashCode(this)) + suffix;
      return base.length() <= 16 ? base : base.substring(0, 16);
   }

   private void syncEnemyIdentification() {
      if (!this.factionOf.isEmpty()) {
         for (UUID viewerId : new ArrayList<>(this.factionOf.keySet())) {
            ServerPlayer viewer = this.player(viewerId);
            if (!this.canViewerIdentify(viewer)) {
               this.clearEnemyGlowFor(viewerId);
            } else {
               this.syncRelativeTeams(viewer, viewerId);
               Set<UUID> active = this.visibleEnemyGlows.computeIfAbsent(viewerId, ignored -> new HashSet<>());
               Set<UUID> shouldKeep = new HashSet<>();

               for (UUID targetId : this.factionOf.keySet()) {
                  if (!targetId.equals(viewerId) && !shouldKeep.contains(targetId)) {
                     ServerPlayer target = this.player(targetId);
                     if (this.shouldShowFriendlyGlow(viewer, target)) {
                        shouldKeep.add(targetId);
                        if (active.add(targetId)) {
                           GlowSync.showGlowTo(viewer, target);
                        }
                     } else if (active.remove(targetId) && target != null) {
                        GlowSync.hideGlowFrom(viewer, target);
                     }
                  }
               }

               for (UUID stale : new HashSet<>(active)) {
                  if (!shouldKeep.contains(stale)) {
                     ServerPlayer target = this.player(stale);
                     if (target != null) {
                        GlowSync.hideGlowFrom(viewer, target);
                     }

                     active.remove(stale);
                  }
               }
            }
         }
      }
   }

   private void syncRelativeTeams(ServerPlayer viewer, UUID viewerId) {
      Faction mine = this.factionOf.get(viewerId);
      RelativeTeamSync.sync(
         viewer,
         this.factionOf.keySet(),
         this::player,
         id -> {
            if (mine != null && this.factionOf.get(id) == mine) {
               return this.downedUntil.containsKey(id) && this.canRevive(viewer, viewerId, id)
                  ? RelativeTeamSync.Relation.FRIENDLY_DOWNED
                  : RelativeTeamSync.Relation.FRIENDLY;
            } else {
               return RelativeTeamSync.Relation.ENEMY;
            }
         }
      );
   }

   private boolean canViewerIdentify(@Nullable ServerPlayer viewer) {
      return viewer != null && viewer.level() == this.level && viewer.isAlive() && !viewer.isSpectator()
         ? !this.redeployService.isRedeploying(viewer.getUUID())
         : false;
   }

   private boolean shouldShowFriendlyGlow(ServerPlayer viewer, @Nullable ServerPlayer target) {
      if (target != null && target.level() == this.level && target.isAlive() && !target.isSpectator()) {
         UUID viewerId = viewer.getUUID();
         UUID targetId = target.getUUID();
         Faction viewerFaction = this.factionOf.get(viewerId);
         Faction targetFaction = this.factionOf.get(targetId);
         if (viewerFaction == null || viewerFaction != targetFaction) {
            return false;
         } else {
            return this.redeployService.isRedeploying(targetId) ? false : viewer.distanceToSqr(target) <= 1024.0;
         }
      } else {
         return false;
      }
   }

   private boolean isInFrontOf(ServerPlayer viewer, ServerPlayer target, double minDot) {
      Vec3 eyes = viewer.getEyePosition();
      Vec3 toTarget = target.getEyePosition().subtract(eyes);
      return toTarget.lengthSqr() < 1.0E-4 ? true : viewer.getViewVector(1.0F).normalize().dot(toTarget.normalize()) >= minDot;
   }

   private void clearEnemyGlowFor(ServerPlayer viewer) {
      if (viewer != null) {
         this.clearEnemyGlowFor(viewer.getUUID());
         this.clearRelativeTeamsFor(viewer);
      }
   }

   private void clearEnemyGlowFor(UUID viewerId) {
      Set<UUID> active = this.visibleEnemyGlows.remove(viewerId);
      if (active != null && !active.isEmpty()) {
         ServerPlayer viewer = this.player(viewerId);
         if (viewer != null) {
            for (UUID targetId : active) {
               ServerPlayer target = this.player(targetId);
               if (target != null) {
                  GlowSync.hideGlowFrom(viewer, target);
               }
            }
         }
      }
   }

   private void clearEnemyGlowTarget(ServerPlayer target) {
      if (target != null) {
         UUID targetId = target.getUUID();

         for (Entry<UUID, Set<UUID>> e : new ArrayList<>(this.visibleEnemyGlows.entrySet())) {
            if (e.getValue().remove(targetId)) {
               ServerPlayer viewer = this.player(e.getKey());
               if (viewer != null) {
                  RelativeTeamSync.removeTarget(viewer, target);
                  GlowSync.hideGlowFrom(viewer, target);
               }
            }
         }
      }
   }

   private void clearAllEnemyGlows() {
      for (UUID viewerId : new ArrayList<>(this.visibleEnemyGlows.keySet())) {
         this.clearEnemyGlowFor(viewerId);
      }

      this.visibleEnemyGlows.clear();
   }

   private void clearRelativeTeamsFor(ServerPlayer viewer) {
      RelativeTeamSync.clear(viewer);
   }

   private void clearAllRelativeTeams() {
      for (UUID viewerId : this.factionOf.keySet()) {
         ServerPlayer viewer = this.player(viewerId);
         if (viewer != null) {
            this.clearRelativeTeamsFor(viewer);
         }
      }
   }

   private void tickBreathHealing() {
      long now = this.server.getTickCount();

      for (UUID id : this.factionOf.keySet()) {
         ServerPlayer p = this.player(id);
         if (p != null && p.level() == this.level && p.isAlive() && !p.isSpectator() && !this.redeployService.isRedeploying(id)) {
            if (p.getHealth() >= p.getMaxHealth()) {
               p.removeEffect(MobEffects.REGENERATION);
               this.lastHurtTick.remove(id);
            } else {
               long last = this.lastHurtTick.getOrDefault(id, now);
               if (now - last >= this.breathHealDelayTicks) {
                  p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1, false, false, true));
               }
            }
         }
      }
   }

   private void broadcastHud() {
      this.broadcastDeployables();
      this.broadcastSquadRosters();

      for (UUID id : this.factionOf.keySet()) {
         ServerPlayer p = this.player(id);
         if (p != null) {
            BattleHudDto hud = this.buildHudFor(p);
            int hudHash = Objects.hash(
               hud.alphaTickets(),
               hud.bravoTickets(),
               hud.points().hashCode(),
               hud.focusState(),
               hud.focusProgress(),
               hud.squad().hashCode(),
               hud.downedMates().hashCode(),
               hud.revivingName(),
               hud.revivingProgress(),
               hud.isSquadLeader(),
               hud.streak(),
               hud.focusFaction(),
               hud.squadOrderPointId(),
               hud.squadOrderAttack()
            );
            Integer prevHudHash = this.lastHudHash.get(id);
            if (prevHudHash == null || prevHudHash != hudHash) {
               BattlefieldNetwork.sendBattleHud(p, hud);
               this.lastHudHash.put(id, hudHash);
            }

            BattleTabDto tab = this.buildTabFor(p);
            int tabHash = Objects.hash(tab.alphaTickets(), tab.bravoTickets(), tab.myFaction(), tab.alpha().hashCode(), tab.bravo().hashCode());
            Integer prevTabHash = this.lastTabHash.get(id);
            if (prevTabHash == null || prevTabHash != tabHash) {
               BattlefieldNetwork.sendBattleTab(p, tab);
               this.lastTabHash.put(id, tabHash);
            }
         }
      }
   }

   private BattleTabDto buildTabFor(ServerPlayer viewer) {
      List<TabEntryDto> alpha = new ArrayList<>();
      List<TabEntryDto> bravo = new ArrayList<>();

      for (Entry<UUID, Faction> e : this.factionOf.entrySet()) {
         UUID id = e.getKey();
         ServerPlayer p = this.player(id);
         String name = p != null ? p.getGameProfile().getName() : id.toString().substring(0, 8);
         int state = p == null ? 2 : (this.downedUntil.containsKey(id) ? 3 : (!p.isSpectator() && !this.redeployService.isRedeploying(id) ? 0 : 1));
         int ping = p != null ? p.latency : -1;
         int sq = displaySquad(this.squadManager.getSquadOf().getOrDefault(id, 0));
         TabEntryDto dto = new TabEntryDto(name, factionCode(e.getValue()), this.killTracker.killsOf(id), this.killTracker.deathsOf(id), ping, state, sq);
         if (e.getValue() == Faction.ALPHA) {
            alpha.add(dto);
         } else {
            bravo.add(dto);
         }
      }

      Comparator<TabEntryDto> order = Comparator.comparingInt(TabEntryDto::kills)
         .reversed()
         .thenComparingInt(TabEntryDto::deaths)
         .thenComparing(TabEntryDto::name);
      alpha.sort(order);
      bravo.sort(order);
      return new BattleTabDto(
         factionCode(this.factionOf.get(viewer.getUUID())),
         this.tickets.displayTickets(Faction.ALPHA),
         this.tickets.displayTickets(Faction.BRAVO),
         this.factionName(Faction.ALPHA),
         this.factionName(Faction.BRAVO),
         alpha,
         bravo
      );
   }

   private BattleHudDto buildHudFor(ServerPlayer viewer) {
      List<ControlPointHudDto> pointDtos = new ArrayList<>(this.points.size());

      for (int i = 0; i < this.points.size(); i++) {
         CapturePoint point = this.points.get(i);
         ControlPointDef def = this.defs.get(i);
         int owner = factionCode(point.owner());
         int pressure = point.level() > 0.02 ? 1 : (point.level() < -0.02 ? 2 : 0);
         int progress = Math.min(100, Math.max(0, (int)Math.round(Math.abs(point.level()) * 100.0)));
         List<double[]> boundary = new ArrayList<>(def.boundary().size());

         for (BlockPos vertex : def.boundary()) {
            boundary.add(new double[]{vertex.getX() + 0.5, vertex.getY() + 1.0, vertex.getZ() + 0.5});
         }

         pointDtos.add(
            new ControlPointHudDto(
               point.displayName(),
               owner,
               pressure,
               progress,
               def.pos().getX() + 0.5 + def.markerOffsetX(),
               def.pos().getY() + def.markerOffsetY(),
               def.pos().getZ() + 0.5 + def.markerOffsetZ(),
               def.markerScale(),
               def.markerDistance(),
               def.pointId(),
               boundary
            )
         );
      }

      Faction viewerFaction = this.factionOf.get(viewer.getUUID());
      List<SquadMateHudDto> squad = this.squadHudFor(viewer);
      ConquestMatch.FocusHud focus = this.focusFor(viewer, viewerFaction);
      List<DownedMateDto> downedMates = this.getDownedMateDtos(viewer.getUUID());
      String revivingName = this.getRevivingName(viewer.getUUID());
      int revivingProgress = this.getRevivingProgress(viewer.getUUID());
      String beingRevivedByName = this.getBeingRevivedByName(viewer.getUUID());
      int beingRevivedProgress = this.getBeingRevivedProgress(viewer.getUUID());
      return new BattleHudDto(
         factionCode(viewerFaction),
         this.tickets.displayTickets(Faction.ALPHA),
         this.tickets.displayTickets(Faction.BRAVO),
         Math.max(1, (int)Math.ceil(this.rules.startingTickets())),
         pointDtos,
         squad,
         focus.name(),
         focus.state(),
         focus.progress(),
         focus.faction(),
         downedMates,
         revivingName != null ? revivingName : "",
         revivingProgress,
         beingRevivedByName != null ? beingRevivedByName : "",
         beingRevivedProgress,
         this.squadManager.isSquadLeader(viewer.getUUID()),
         this.killTracker.killStreakOf(viewer.getUUID()),
         this.squadOrderPointId(viewer.getUUID()),
         this.squadOrderAttack(viewer.getUUID())
      );
   }

   private int squadOrderPointId(UUID playerId) {
      Integer squadId = this.squadManager.getSquadOf().get(playerId);
      if (squadId == null) {
         return 0;
      }

      SquadManager.SquadOrder order = this.squadManager.getOrder(squadId);
      return order != null ? order.pointId() : 0;
   }

   private boolean squadOrderAttack(UUID playerId) {
      Integer squadId = this.squadManager.getSquadOf().get(playerId);
      if (squadId == null) {
         return false;
      }

      SquadManager.SquadOrder order = this.squadManager.getOrder(squadId);
      return order != null && order.attack();
   }

   private List<SquadMateHudDto> squadHudFor(ServerPlayer viewer) {
      List<SquadMateHudDto> squad = new ArrayList<>();
      Integer squadId = this.squadManager.getSquadOf().get(viewer.getUUID());
      LinkedHashSet<UUID> members = squadId == null ? null : this.squadManager.getSquads().get(squadId);
      if (members != null && !members.isEmpty()) {
         UUID viewerId = viewer.getUUID();
         this.addSquadMate(squad, viewer, true, this.squadManager.isSquadLeader(viewerId));

         for (UUID mateId : members) {
            if (squad.size() >= this.squadManager.getSquadSize()) {
               break;
            }

            if (!mateId.equals(viewerId)) {
               ServerPlayer mate = this.player(mateId);
               if (mate != null) {
                  this.addSquadMate(squad, mate, false, this.squadManager.isSquadLeader(mateId));
               }
            }
         }

         return squad;
      } else {
         this.addSquadMate(squad, viewer, true, false);
         return squad;
      }
   }

   private ConquestMatch.FocusHud focusFor(ServerPlayer viewer, @Nullable Faction viewerFaction) {
      if (viewerFaction == null) {
         return ConquestMatch.FocusHud.NONE;
      }

      for (int i = 0; i < this.defs.size(); i++) {
         ControlPointDef def = this.defs.get(i);
         if (def.contains(viewer.getX(), viewer.getY(), viewer.getZ())) {
            CapturePoint point = this.points.get(i);
            ConquestMatch.ZoneOccupancy occupancy = this.occupancyOf(def);
            int alpha = occupancy.alpha();
            int bravo = occupancy.bravo();
            boolean contested = alpha > 0 && bravo > 0;
            int progress = captureProgressFor(point, viewerFaction);
            if (contested) {
               return new ConquestMatch.FocusHud(point.displayName(), 3, progress, 0);
            }

            if (point.owner() == viewerFaction) {
               return new ConquestMatch.FocusHud(point.displayName(), 2, progress, factionCode(viewerFaction));
            }

            return new ConquestMatch.FocusHud(point.displayName(), 1, progress, factionCode(viewerFaction));
         }
      }

      return ConquestMatch.FocusHud.NONE;
   }

   private static int captureProgressFor(CapturePoint point, Faction faction) {
      double signed = faction == Faction.ALPHA ? point.level() : -point.level();
      double normalized = (signed + 1.0) * 0.5;
      return Math.max(0, Math.min(100, (int)Math.round(normalized * 100.0)));
   }

   private void addSquadMate(List<SquadMateHudDto> squad, ServerPlayer player, boolean self, boolean isSquadLeader) {
      int hp = (int)Math.ceil(player.getHealth() / Math.max(1.0F, player.getMaxHealth()) * 100.0F);
      hp = Math.max(0, Math.min(100, hp));
      boolean downed = this.downedUntil.containsKey(player.getUUID());
      squad.add(
         new SquadMateHudDto(player.getGameProfile().getName(), hp, player.isAlive() || downed, self, downed, isSquadLeader, player.getX(), player.getZ())
      );
   }

   private String factionName(Faction faction) {
      return this.formations != null ? this.formations.sideName(faction) : this.data.factionNames().name(faction);
   }

   private String coloredFaction(Faction faction) {
      return faction.colorCode() + this.factionName(faction);
   }

   static int factionCode(@Nullable Faction faction) {
      if (faction == Faction.ALPHA) {
         return 1;
      } else {
         return faction == Faction.BRAVO ? 2 : 0;
      }
   }

   private void tickEscapeBoundary() {
      if (this.server.getTickCount() % 20L == 0L) {
         if (this.data.effectiveArea().isSet()) {
            for (Entry<UUID, Faction> e : new ArrayList<>(this.factionOf.entrySet())) {
               UUID id = e.getKey();
               if (!this.redeployService.isRedeploying(id)) {
                  ServerPlayer p = this.player(id);
                  if (p != null && p.isAlive() && !p.isSpectator()) {
                     if (this.data.containsInArea(p.getX(), p.getY(), p.getZ())) {
                        if (this.escapeTicks.remove(id) != null) {
                           BattlefieldNetwork.sendOutOfBounds(p, false, 0, 0);
                        }
                     } else {
                        int ticks = this.escapeTicks.merge(id, 20, Integer::sum);
                        int remain = Math.max(0, this.escapeBoundaryTicks - ticks);
                        int remainSeconds = (remain + 19) / 20;
                        if (remain <= 0) {
                           this.escapeTicks.remove(id);
                           BattlefieldNetwork.sendOutOfBounds(p, false, 0, 0);
                           EscapeBoundaryPenalty.killDesertion(p);
                        } else {
                           BattlefieldNetwork.sendOutOfBounds(p, true, remainSeconds, Math.max(1, this.escapeBoundaryTicks / 20));
                           if (ticks % 60 == 0) {
                              p.displayClientMessage(Component.literal("§c⚠ 返回作战区域！" + remainSeconds + " 秒后将被击杀"), true);
                              p.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.MASTER, 0.6F, 1.0F);
                           }
                        }
                     }
                  } else {
                     this.escapeTicks.remove(id);
                  }
               }
            }
         }
      }
   }

   private void actionBarNear(String pointName, ControlPointDef def, String msg) {
      for (UUID id : this.factionOf.keySet()) {
         ServerPlayer p = this.player(id);
         if (p != null && def.contains(p.getX(), p.getY(), p.getZ())) {
            p.displayClientMessage(Component.literal(msg), true);
         }
      }
   }

   private void playNear(String pointName, ControlPointDef def, SoundEvent sound, float pitch) {
      for (UUID id : this.factionOf.keySet()) {
         ServerPlayer p = this.player(id);
         if (p != null && def.contains(p.getX(), p.getY(), p.getZ())) {
            p.playNotifySound(sound, SoundSource.MASTER, 0.4F, pitch);
         }
      }
   }

   private void cacheAndClearInventoryForDowned(ServerPlayer p) {
      Inventory inv = p.getInventory();
      int size = inv.getContainerSize();
      NonNullList<ItemStack> snapshot = NonNullList.withSize(size, ItemStack.EMPTY);

      for (int i = 0; i < size; i++) {
         snapshot.set(i, inv.getItem(i).copy());
         inv.setItem(i, ItemStack.EMPTY);
      }

      this.downedInventoryCache.put(p.getUUID(), snapshot);
   }

   private void restoreDownedInventory(ServerPlayer p) {
      NonNullList<ItemStack> snapshot = this.downedInventoryCache.remove(p.getUUID());
      if (snapshot != null) {
         Inventory inv = p.getInventory();
         int size = Math.min(snapshot.size(), inv.getContainerSize());

         for (int i = 0; i < size; i++) {
            inv.setItem(i, (ItemStack)snapshot.get(i));
         }
      }
   }

   private void enterDowned(ServerPlayer p, Faction f, @Nullable UUID killerId) {
      UUID id = p.getUUID();
      this.cancelRevive(id);
      long until = this.server.getTickCount() + this.downedDurationTicks;
      this.downedUntil.put(id, until);
      this.downedLastGoodY.put(id, p.getY());
      this.cacheAndClearInventoryForDowned(p);
      BattlefieldNetwork.sendFireLock(p, true);
      p.setHealth(1.0F);
      p.setPose(Pose.SWIMMING);
      p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, this.downedDurationTicks, 5, false, false));
      p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, this.downedDurationTicks, 5, false, false));
      p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20, 0, false, false));
      if (killerId != null) {
         ServerPlayer killer = this.player(killerId);
         if (killer != null) {
            Vec3 from = p.getEyePosition();
            Vec3 to = killer.getEyePosition();
            double dx = to.x - from.x;
            double dy = to.y - from.y;
            double dz = to.z - from.z;
            double h = Math.sqrt(dx * dx + dz * dz);
            float yaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
            float pitch = (float)(-Math.toDegrees(Math.atan2(dy, h)));
            ConnectionSafeTeleport.teleport(p, p.getX(), p.getY(), p.getZ(), yaw, pitch);
         }
      }

      String killerName = killerId != null ? this.nameOf(killerId) : "未知";
      p.sendSystemMessage(Component.literal("§c你被 " + killerName + " 击倒了！§7长按空格放弃 · 队友按住F瞄准你即可救援"));
      p.displayClientMessage(Component.literal("§c§l倒地！等待队友救援"), true);
      BattlefieldNetwork.sendDownedFeedback(p);
      BattlefieldFx.downed(this.level, p.getX(), p.getY(), p.getZ());

      for (UUID mateId : this.factionOf.keySet()) {
         if (!mateId.equals(id) && this.factionOf.get(mateId) == f) {
            ServerPlayer mate = this.player(mateId);
            if (mate != null) {
               mate.displayClientMessage(Component.literal("§c" + p.getGameProfile().getName() + " 倒地 · 按住F瞄准救援"), true);
            }
         }
      }
   }

   private void tickDownedPlayers() {
      if (!this.downedUntil.isEmpty()) {
         for (UUID id : this.downedUntil.keySet()) {
            ServerPlayer p = this.player(id);
            if (p != null) {
               if (p.getPose() != Pose.SWIMMING) {
                  p.setPose(Pose.SWIMMING);
               }

               double lastGoodY = this.downedLastGoodY.getOrDefault(id, p.getY());
               if (p.getY() - lastGoodY > 0.2) {
                  ConnectionSafeTeleport.teleport(p, p.getX(), lastGoodY, p.getZ(), p.getYRot(), p.getXRot());
                  Vec3 v = p.getDeltaMovement();
                  if (v.y > 0.0) {
                     p.setDeltaMovement(v.x, 0.0, v.z);
                  }
               } else {
                  this.downedLastGoodY.put(id, p.getY());
               }
            }
         }

         long now = this.server.getTickCount();
         List<UUID> expired = new ArrayList<>();

         for (Entry<UUID, Long> e : this.downedUntil.entrySet()) {
            UUID id = e.getKey();
            if (!this.revivingTarget.containsValue(id)) {
               if (now >= e.getValue()) {
                  expired.add(id);
               } else {
                  int secs = (int)Math.max(1L, (e.getValue() - now) / 20L);
                  if ((e.getValue() - now) % 20L == 0L) {
                     ServerPlayer p = this.player(id);
                     if (p != null) {
                        p.displayClientMessage(Component.literal("§c倒地 " + secs + " 秒后阵亡..."), true);
                     }
                  }
               }
            }
         }

         for (UUID id : expired) {
            this.consumePendingDeath(id);
            this.downedUntil.remove(id);
            this.downedLastGoodY.remove(id);
            ServerPlayer p = this.player(id);
            Faction f = this.factionOf.get(id);
            if (p != null && f != null) {
               p.removeAllEffects();
               p.setPose(Pose.STANDING);
               p.sendSystemMessage(Component.literal("§4救援时间已过，你阵亡了。"));
               this.beginRedeploy(p, f);
            }
         }
      }
   }

   private void tickRevives() {
      if (!this.revivingStarted.isEmpty()) {
         long now = this.server.getTickCount();
         List<UUID> toComplete = new ArrayList<>();
         List<UUID> toCancel = new ArrayList<>();

         for (Entry<UUID, Long> e : this.revivingStarted.entrySet()) {
            UUID reviverId = e.getKey();
            UUID targetId = this.revivingTarget.get(reviverId);
            ServerPlayer reviver = this.player(reviverId);
            ServerPlayer target = this.player(targetId);
            if (reviver != null
               && target != null
               && this.downedUntil.containsKey(targetId)
               && !this.downedUntil.containsKey(reviverId)
               && this.canRevive(reviver, reviverId, targetId)
               && !(target.distanceToSqr(reviver) > 16.0)
               && this.isInFrontOf(reviver, target, 0.5)) {
               if (holdsSyringe(reviver)) {
                  this.revivingHeartbeat.put(reviverId, now);
               }

               Long lastHeartbeat = this.revivingHeartbeat.get(reviverId);
               if (lastHeartbeat == null || now - lastHeartbeat > 10L) {
                  toCancel.add(reviverId);
               } else if (now >= e.getValue() + this.reviveDurationOf(reviverId)) {
                  toComplete.add(reviverId);
               }
            } else {
               toCancel.add(reviverId);
            }
         }

         for (UUID reviverId : toCancel) {
            this.cancelRevive(reviverId);
         }

         for (UUID reviverId : toComplete) {
            UUID targetId = this.revivingTarget.remove(reviverId);
            this.revivingStarted.remove(reviverId);
            this.revivingHeartbeat.remove(reviverId);
            this.revivingDuration.remove(reviverId);
            ServerPlayer target = this.player(targetId);
            ServerPlayer reviver = this.player(reviverId);
            if (target != null && reviver != null) {
               this.downedUntil.remove(targetId);
               this.downedLastGoodY.remove(targetId);
               this.pendingDeaths.remove(targetId);
               this.restoreDownedInventory(target);
               BattlefieldNetwork.sendFireLock(target, false);
               target.removeAllEffects();
               target.setPose(Pose.STANDING);
               target.setHealth(target.getMaxHealth() * 0.5F);
               target.sendSystemMessage(Component.literal("§a" + reviver.getGameProfile().getName() + " §a救起了你！"));
               target.displayClientMessage(Component.literal("§a已被救起"), true);
               BattlefieldNetwork.sendRevivedFeedback(target, reviver.getGameProfile().getName());
               reviver.sendSystemMessage(Component.literal("§a你救起了 " + target.getGameProfile().getName()));
               reviver.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.MASTER, 0.8F, 1.2F);
               target.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.MASTER, 0.8F, 1.2F);
               if (holdsSyringe(reviver)) {
                  reviver.getCooldowns().addCooldown((Item)BattlefieldRegistry.MEDIC_SYRINGE.get(), 40);
               }
            }
         }
      }
   }

   public boolean canRevive(ServerPlayer reviver, UUID targetId) {
      return this.canRevive(reviver, reviver.getUUID(), targetId);
   }

   private boolean canRevive(ServerPlayer reviver, UUID reviverId, UUID targetId) {
      Faction rf = this.factionOf.get(reviverId);
      return rf != null && rf == this.factionOf.get(targetId) ? this.squadManager.isSameSquad(reviverId, targetId) || holdsSyringe(reviver) : false;
   }

   private static boolean holdsSyringe(ServerPlayer player) {
      return player.getMainHandItem().is((Item)BattlefieldRegistry.MEDIC_SYRINGE.get())
         || player.getOffhandItem().is((Item)BattlefieldRegistry.MEDIC_SYRINGE.get());
   }

   private int reviveDurationOf(UUID reviverId) {
      Integer d = this.revivingDuration.get(reviverId);
      return d == null ? this.reviveDurationTicks : d;
   }

   private boolean sameFaction(UUID a, UUID b) {
      Faction fa = this.factionOf.get(a);
      return fa != null && fa == this.factionOf.get(b);
   }

   public boolean handleSyringeRevive(ServerPlayer reviver, ServerPlayer target) {
      UUID reviverId = reviver.getUUID();
      UUID targetId = target.getUUID();
      if (!this.ended && this.factionOf.containsKey(reviverId)) {
         if (!reviver.getCooldowns().isOnCooldown((Item)BattlefieldRegistry.MEDIC_SYRINGE.get())
            && !this.downedUntil.containsKey(reviverId)
            && this.downedUntil.containsKey(targetId)
            && this.canRevive(reviver, reviverId, targetId)) {
            if (target.distanceToSqr(reviver) > 16.0) {
               reviver.displayClientMessage(Component.literal("§c距离太远"), true);
               return true;
            }

            long now = this.server.getTickCount();
            if (!targetId.equals(this.revivingTarget.get(reviverId))) {
               this.revivingTarget.put(reviverId, targetId);
               this.revivingStarted.put(reviverId, now);
               this.revivingDuration.put(reviverId, SupplyRules.reviveDuration(this.reviveDurationTicks, true));
               reviver.displayClientMessage(Component.literal("§a正在救援 " + target.getGameProfile().getName() + "..."), true);
            }

            this.revivingHeartbeat.put(reviverId, now);
            return true;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   public boolean handleDeployGadget(ServerPlayer player, DeployableKind kind, ItemStack display) {
      UUID id = player.getUUID();
      if (!this.ended && this.factionOf.containsKey(id) && !this.downedUntil.containsKey(id)) {
         this.deployables.deploy(this.level, player, kind, display, this.server.getTickCount(), 600);
         return true;
      } else {
         return false;
      }
   }

   private void broadcastDeployables() {
      long now = this.server.getTickCount();
      boolean empty = this.deployables.isEmpty();
      if (!empty || this.deployablesWereSent) {
         this.deployablesWereSent = !empty;

         for (UUID id : this.factionOf.keySet()) {
            ServerPlayer p = this.player(id);
            if (p != null) {
               BattlefieldNetwork.sendDeployables(p, this.deployables.snapshotFor(now, owner -> this.sameFaction(owner, id)));
            }
         }
      }
   }

   private void broadcastSquadRosters() {
      for (UUID id : this.factionOf.keySet()) {
         ServerPlayer p = this.player(id);
         if (p != null) {
            SquadRosterDto roster = this.squadRosterFor(id);
            int hash = roster.hashCode();
            Integer prev = this.lastRosterHash.get(id);
            if (prev == null || prev != hash) {
               this.lastRosterHash.put(id, hash);
               BattlefieldNetwork.sendSquadRoster(p, roster);
            }
         }
      }
   }

   public SquadRosterDto squadRosterFor(UUID viewerId) {
      Faction f = this.factionOf.get(viewerId);
      if (f == null) {
         return SquadRosterDto.empty();
      }

      List<SquadRosterDto.Squad> out = new ArrayList<>();

      for (int squadId : this.squadManager.squadIdsOf(f)) {
         LinkedHashSet<UUID> members = this.squadManager.getSquads().get(squadId);
         if (members != null) {
            List<SquadRosterDto.Member> list = new ArrayList<>();

            for (UUID memberId : members) {
               ServerPlayer p = this.player(memberId);
               if (p != null) {
                  list.add(
                     new SquadRosterDto.Member(
                        p.getGameProfile().getName(), memberId.equals(viewerId), this.squadManager.isSquadLeader(memberId), this.downedUntil.containsKey(memberId)
                     )
                  );
               }
            }

            out.add(new SquadRosterDto.Squad(squadId, this.squadManager.isLocked(squadId), list));
         }
      }

      return new SquadRosterDto(this.squadManager.squadIdOf(viewerId), out);
   }

   public boolean handleSquadAction(ServerPlayer player, int kind, int targetSquadId) {
      UUID id = player.getUUID();
      if (!this.ended && this.factionOf.containsKey(id)) {
         switch (kind) {
            case 0:
               if (!SquadJoinRules.canToggleLock(this.squadManager.isSquadLeader(id), this.squadManager.squadIdOf(id))) {
                  player.displayClientMessage(Component.literal("§c只有队长可以锁定小队"), true);
                  return true;
               }

               boolean locked = this.squadManager.toggleLock(id);
               player.displayClientMessage(Component.literal(locked ? "§e小队已锁定" : "§a小队已解锁"), true);
               break;
            case 1:
               if (!this.squadManager.leaveSquad(id)) {
                  player.displayClientMessage(Component.literal("§7你当前未加入任何小队"), true);
                  return true;
               }

               player.displayClientMessage(Component.literal("§a已离开小队"), true);
               break;
            case 2:
               SquadJoinRules.Result r = this.squadManager.joinSquad(id, targetSquadId);
               if (r != SquadJoinRules.Result.OK) {
                  player.displayClientMessage(Component.literal(switch (r) {
                     case FULL -> "§c该小队已满";
                     case LOCKED -> "§c该小队已锁定";
                     case ALREADY_IN -> "§7你已在该小队中";
                     default -> "§c无法加入该小队";
                  }), true);
                  return true;
               }

               player.displayClientMessage(Component.literal("§a已加入小队 " + targetSquadId), true);
               break;
            default:
               return true;
         }

         this.setupNameTagTeams();
         this.broadcastHud();
         return true;
      } else {
         return false;
      }
   }

   private void cancelRevive(UUID reviverId) {
      this.revivingTarget.remove(reviverId);
      boolean wasReviving = this.revivingStarted.remove(reviverId) != null;
      this.revivingHeartbeat.remove(reviverId);
      this.revivingDuration.remove(reviverId);
      if (wasReviving) {
         ServerPlayer reviver = this.player(reviverId);
         if (reviver != null) {
            reviver.displayClientMessage(Component.literal("§c救援中断"), true);
         }
      }
   }

   public void handleReviveHeartbeat(ServerPlayer reviver, int targetEntityId, boolean active) {
      UUID reviverId = reviver.getUUID();
      if (!active) {
         if (this.revivingStarted.containsKey(reviverId)) {
            this.cancelRevive(reviverId);
         }
      } else if (!this.downedUntil.containsKey(reviverId)) {
         if (this.level.getEntity(targetEntityId) instanceof ServerPlayer target) {
            UUID var9 = target.getUUID();
            if (this.downedUntil.containsKey(var9)) {
               if (this.canRevive(reviver, reviverId, var9)) {
                  if (!(target.distanceToSqr(reviver) > 16.0) && this.isInFrontOf(reviver, target, 0.5)) {
                     long now = this.server.getTickCount();
                     this.revivingHeartbeat.put(reviverId, now);
                     if (!this.revivingStarted.containsKey(reviverId)) {
                        this.revivingTarget.put(reviverId, var9);
                        this.revivingStarted.put(reviverId, now);
                        this.revivingDuration.put(reviverId, SupplyRules.reviveDuration(this.reviveDurationTicks, holdsSyringe(reviver)));
                        reviver.displayClientMessage(Component.literal("§a正在救援 " + target.getGameProfile().getName() + "..."), true);
                     } else if (!var9.equals(this.revivingTarget.get(reviverId))) {
                        this.revivingTarget.put(reviverId, var9);
                        this.revivingStarted.put(reviverId, now);
                        this.revivingDuration.put(reviverId, SupplyRules.reviveDuration(this.reviveDurationTicks, holdsSyringe(reviver)));
                     }
                  }
               }
            }
         }
      }
   }

   public boolean isDowned(UUID id) {
      return this.downedUntil.containsKey(id);
   }

   public void handleDownedAction(ServerPlayer player, DownedActionPacket.Action action) {
      UUID id = player.getUUID();
      if (this.downedUntil.containsKey(id)) {
         Faction f = this.factionOf.get(id);
         if (f != null) {
            if (action == DownedActionPacket.Action.GIVE_UP) {
               this.consumePendingDeath(id);
               this.downedUntil.remove(id);
               this.downedLastGoodY.remove(id);
               player.removeAllEffects();
               player.setPose(Pose.STANDING);
               player.sendSystemMessage(Component.literal("§7你放弃了救援。"));
               this.beginRedeploy(player, f);
            } else if (action == DownedActionPacket.Action.CALL_HELP) {
               long now = this.server.getTickCount();
               Long cooldownUntil = this.callHelpCooldownUntil.get(id);
               if (cooldownUntil != null && now < cooldownUntil) {
                  return;
               }

               this.callHelpCooldownUntil.put(id, now + 60L);
               player.displayClientMessage(Component.literal("§e已呼叫救援"), true);
               player.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, 0.6F, 1.5F);

               for (UUID mateId : this.factionOf.keySet()) {
                  if (this.factionOf.get(mateId) == f && !mateId.equals(id)) {
                     ServerPlayer mate = this.player(mateId);
                     if (mate != null) {
                        mate.displayClientMessage(Component.literal("§c§l" + player.getGameProfile().getName() + " §c呼叫救援！"), true);
                        mate.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, 0.4F, 1.8F);
                     }
                  }
               }
            }
         }
      }
   }

   public void spotEnemy(ServerPlayer spotter, int targetEntityId) {
      if (spotter != null) {
         long now = this.server.getTickCount();
         Long lastTick = this.lastSpotTick.get(spotter.getUUID());
         if (lastTick == null || now - lastTick >= 4L) {
            Faction spotterFaction = this.factionOf.get(spotter.getUUID());
            if (spotterFaction != null) {
               if (this.level.getEntity(targetEntityId) instanceof ServerPlayer enemy && enemy != spotter) {
                  Faction enemyFaction = this.factionOf.get(enemy.getUUID());
                  if (enemyFaction != null && enemyFaction != spotterFaction) {
                     this.lastSpotTick.put(spotter.getUUID(), now);
                     UUID targetUuid = enemy.getUUID();
                     long firstTick = this.spotFirstTick.computeIfAbsent(targetUuid, ignored -> now);
                     this.spottedUntil.put(targetUuid, firstTick + 100L);

                     for (UUID mateId : this.factionOf.keySet()) {
                        if (this.factionOf.get(mateId) == spotterFaction) {
                           ServerPlayer mate = this.player(mateId);
                           if (mate != null) {
                              GlowSync.showGlowTo(mate, enemy);
                           }
                        }
                     }

                     spotter.displayClientMessage(Component.literal("§e已标记敌人 §c" + enemy.getGameProfile().getName()), true);
                  }
               }
            }
         }
      }
   }

   private void tickSpotted() {
      if (!this.spottedUntil.isEmpty()) {
         long now = this.server.getTickCount();
         List<UUID> expired = new ArrayList<>();

         for (Entry<UUID, Long> e : this.spottedUntil.entrySet()) {
            if (now >= e.getValue()) {
               expired.add(e.getKey());
            }
         }

         for (UUID id : expired) {
            this.spottedUntil.remove(id);
            this.spotFirstTick.remove(id);
            ServerPlayer target = this.player(id);
            if (target != null) {
               target.setGlowingTag(false);
            }
         }
      }
   }

   public int downedSeconds(UUID id) {
      Long until = this.downedUntil.get(id);
      return until == null ? 0 : (int)Math.max(0L, (until - this.server.getTickCount()) / 20L);
   }

   List<DownedMateDto> getDownedMateDtos(UUID viewerId) {
      Faction viewerFaction = this.factionOf.get(viewerId);
      if (viewerFaction == null) {
         return List.of();
      }

      ServerPlayer viewer = this.player(viewerId);
      if (viewer == null) {
         return List.of();
      }

      List<DownedMateDto> list = new ArrayList<>();

      for (Entry<UUID, Long> e : this.downedUntil.entrySet()) {
         Faction f = this.factionOf.get(e.getKey());
         if (f == viewerFaction && this.canRevive(viewer, viewerId, e.getKey())) {
            ServerPlayer p = this.player(e.getKey());
            if (p != null) {
               int remain = (int)Math.max(0L, (e.getValue() - this.server.getTickCount()) / 20L);
               list.add(new DownedMateDto(p.getGameProfile().getName(), p.getX(), p.getY() + 1.0, p.getZ(), remain));
            }
         }
      }

      return list;
   }

   int getRevivingProgress(UUID reviverId) {
      Long started = this.revivingStarted.get(reviverId);
      if (started == null) {
         return 0;
      }

      long elapsed = this.server.getTickCount() - started;
      return (int)Math.min(100L, Math.round((double)elapsed / this.reviveDurationOf(reviverId) * 100.0));
   }

   @Nullable
   String getRevivingName(UUID reviverId) {
      UUID targetId = this.revivingTarget.get(reviverId);
      if (targetId == null) {
         return null;
      }

      ServerPlayer target = this.player(targetId);
      return target != null ? target.getGameProfile().getName() : null;
   }

   int getBeingRevivedProgress(UUID targetId) {
      UUID reviverId = this.findReviverOf(targetId);
      return reviverId == null ? 0 : this.getRevivingProgress(reviverId);
   }

   @Nullable
   String getBeingRevivedByName(UUID targetId) {
      UUID reviverId = this.findReviverOf(targetId);
      if (reviverId == null) {
         return null;
      }

      ServerPlayer reviver = this.player(reviverId);
      return reviver != null ? reviver.getGameProfile().getName() : null;
   }

   @Nullable
   private UUID findReviverOf(UUID targetId) {
      for (Entry<UUID, UUID> e : this.revivingTarget.entrySet()) {
         if (e.getValue().equals(targetId)) {
            return e.getKey();
         }
      }

      return null;
   }

   private int ownedCount(Faction f) {
      int n = 0;

      for (CapturePoint p : this.points) {
         if (p.owner() == f) {
            n++;
         }
      }

      return n;
   }

   @Nullable
   private ServerPlayer player(UUID id) {
      return this.server.getPlayerList().getPlayer(id);
   }

   private void broadcast(String msg) {
      for (UUID id : this.factionOf.keySet()) {
         ServerPlayer p = this.player(id);
         if (p != null) {
            p.sendSystemMessage(Component.literal(msg));
         }
      }
   }

   private void sendFireLockToAll(boolean locked) {
      for (UUID id : this.factionOf.keySet()) {
         ServerPlayer p = this.player(id);
         if (p != null) {
            BattlefieldNetwork.sendFireLock(p, locked);
         }
      }
   }

   private void sendMatchStartFxToAll() {
      for (UUID id : this.factionOf.keySet()) {
         ServerPlayer p = this.player(id);
         if (p != null) {
            BattlefieldNetwork.sendMatchStartFx(p);
         }
      }
   }

   private void showTitle(String title, String sub, int fadeIn, int stay, int fadeOut) {
      ClientboundSetTitlesAnimationPacket anim = new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut);
      ClientboundSetTitleTextPacket titlePacket = new ClientboundSetTitleTextPacket(Component.literal(title));
      ClientboundSetSubtitleTextPacket subPacket = sub != null && !sub.isBlank() ? new ClientboundSetSubtitleTextPacket(Component.literal(sub)) : null;

      for (UUID id : this.factionOf.keySet()) {
         ServerPlayer p = this.player(id);
         if (p != null) {
            p.connection.send(anim);
            p.connection.send(titlePacket);
            if (subPacket != null) {
               p.connection.send(subPacket);
            }
         }
      }
   }

   private void sendTitle(ServerPlayer player, String title, String sub, int fadeIn, int stay, int fadeOut) {
      player.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
      player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title)));
      if (sub != null && !sub.isBlank()) {
         player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
      }
   }

   private void playToAll(SoundEvent sound, float pitch) {
      for (UUID id : this.factionOf.keySet()) {
         ServerPlayer p = this.player(id);
         if (p != null) {
            p.playNotifySound(sound, SoundSource.MASTER, 0.7F, pitch);
         }
      }
   }

   private void sendCapturePointEvent(int pointId, CapturePointEventPacket.Kind kind, int factionCode) {
      for (UUID id : this.factionOf.keySet()) {
         ServerPlayer p = this.player(id);
         if (p != null) {
            BattlefieldNetwork.sendCapturePointEvent(p, pointId, kind, factionCode);
         }
      }
   }

   public boolean isEnded() {
      return this.ended;
   }

   public void pause() {
      this.paused = true;
   }

   public void resume() {
      this.paused = false;
   }

   public boolean isPaused() {
      return this.paused;
   }

   public void setTickets(Faction faction, int amount) {
      this.tickets.setTickets(faction, amount);
   }

   public void addTickets(Faction faction, int amount) {
      this.tickets.addTickets(faction, amount);
   }

   public void subTickets(Faction faction, int amount) {
      this.tickets.subTickets(faction, amount);
   }

   public boolean contains(UUID id) {
      return this.factionOf.containsKey(id);
   }

   public int totalMembers() {
      return this.factionOf.size();
   }

   public int capacityHint() {
      return (Integer)BattlefieldConfig.MIN_PLAYERS_TO_START.get();
   }

   public int startingTicketsHint() {
      return (int)Math.ceil(this.rules.startingTickets());
   }

   public int elapsedSeconds() {
      return (int)Math.max(0L, (this.server.getTickCount() - this.startedTick) / 20L);
   }

   public String participantNames() {
      List<String> names = new ArrayList<>();

      for (UUID id : this.factionOf.keySet()) {
         ServerPlayer p = this.player(id);
         names.add(p != null ? p.getGameProfile().getName() : id.toString().substring(0, 8));
      }

      return String.join(", ", names);
   }

   @Nullable
   public Faction factionOf(UUID id) {
      return this.factionOf.get(id);
   }

   public boolean canChangeLoadout(UUID id) {
      return this.factionOf.containsKey(id) && this.redeployService.isRedeploying(id);
   }

   @Nullable
   public Faction winner() {
      return this.winner;
   }

   public int memberCount(Faction faction) {
      int n = 0;

      for (Faction f : this.factionOf.values()) {
         if (f == faction) {
            n++;
         }
      }

      return n;
   }

   public int displayTickets(Faction faction) {
      return this.tickets.displayTickets(faction);
   }

   public int ownedPoints(Faction faction) {
      return this.ownedCount(faction);
   }

   public int totalPoints() {
      return this.points.size();
   }

   public int squadIdOf(UUID id) {
      return this.squadManager.getSquadOf().getOrDefault(id, 0);
   }

   public int squadSizeOf(UUID id) {
      Integer squadId = this.squadManager.getSquadOf().get(id);
      if (squadId == null) {
         return 0;
      }

      LinkedHashSet<UUID> members = this.squadManager.getSquads().get(squadId);
      return members == null ? 0 : members.size();
   }

   public boolean isSquadLeader(UUID playerId) {
      return this.squadManager.isSquadLeader(playerId);
   }

   public boolean isSameSquad(UUID a, UUID b) {
      return this.squadManager.isSameSquad(a, b);
   }

   @Nullable
   public String setSquadOrder(UUID playerId, int pointId, boolean attack) {
      Integer squadId = this.squadManager.getSquadOf().get(playerId);
      if (squadId == null) {
         return "§c未找到你的小队。";
      }

      if (!this.squadManager.isSquadLeader(playerId)) {
         return "§c只有小队长可以下达命令。";
      }

      boolean valid = this.defs.stream().anyMatch(d -> d.pointId() == pointId);
      if (!valid) {
         return "§c找不到编号为 " + pointId + " 的据点。";
      }

      this.squadManager.setOrder(squadId, new SquadManager.SquadOrder(pointId, attack));
      return null;
   }

   public int killsOf(UUID id) {
      return this.killTracker.killsOf(id);
   }

   public int deathsOf(UUID id) {
      return this.killTracker.deathsOf(id);
   }

   public List<ConquestMatch.PointView> pointViews() {
      List<ConquestMatch.PointView> views = new ArrayList<>(this.points.size());

      for (int i = 0; i < this.points.size(); i++) {
         CapturePoint point = this.points.get(i);
         ControlPointDef def = this.defs.get(i);
         views.add(new ConquestMatch.PointView(def.pointId(), point.displayName(), point.owner(), point.level(), def.zone(), def));
      }

      return views;
   }

   public List<UUID> membersOf(Faction faction) {
      List<UUID> out = new ArrayList<>();

      for (Entry<UUID, Faction> e : this.factionOf.entrySet()) {
         if (e.getValue() == faction) {
            out.add(e.getKey());
         }
      }

      return List.copyOf(out);
   }

   public SquadManager squads() {
      return this.squadManager;
   }

   public ConquestRules rules() {
      return this.rules;
   }

   public MatchPhase phase() {
      if (this.ended) {
         return MatchPhase.ENDED;
      } else if (this.formationSelecting()) {
         return MatchPhase.COUNTDOWN;
      } else {
         return this.startCountdownTicks > 0 ? MatchPhase.COUNTDOWN : MatchPhase.LIVE;
      }
   }

   public int countdownTicksRemaining() {
      return Math.max(0, this.startCountdownTicks);
   }

   private record FocusHud(String name, int state, int progress, int faction) {
      private static final ConquestMatch.FocusHud NONE = new ConquestMatch.FocusHud("", 0, 0, 0);
   }

   private record PendingDeath(UUID killerId, Faction killerFaction, Faction victimFaction) {
   }

   public record PointView(int pointId, String displayName, @Nullable Faction owner, double level, AABB zone, ControlPointDef def) {
      public Vec3 center() {
         return this.zone.getCenter();
      }

      public boolean contains(double x, double y, double z) {
         return this.def.contains(x, y, z);
      }
   }

   private record TopKiller(String name, int kills) {
   }

   public record ZoneOccupancy(int alpha, int bravo) {
      public int of(Faction faction) {
         return faction == Faction.ALPHA ? this.alpha : this.bravo;
      }

      public boolean contested() {
         return this.alpha > 0 && this.bravo > 0;
      }
   }
}

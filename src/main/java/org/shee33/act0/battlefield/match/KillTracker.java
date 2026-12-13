package org.shee33.act0.battlefield.match;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import org.shee33.act0.battlefield.core.CapturePoint;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.data.ControlPointDef;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;

public final class KillTracker {
   private final Map<UUID, Faction> factionOf;
   private final MinecraftServer server;
   private final List<CapturePoint> points;
   private final List<ControlPointDef> defs;
   private final Map<UUID, Integer> kills = new LinkedHashMap<>();
   private final Map<UUID, Integer> deaths = new LinkedHashMap<>();
   private final Map<UUID, Integer> killStreak = new LinkedHashMap<>();
   private final Map<UUID, UUID> lastKilledBy = new LinkedHashMap<>();
   private final Map<UUID, Map<UUID, Long>> recentHits = new LinkedHashMap<>();
   private boolean firstBlood;
   private final MatchScore score = new MatchScore();

   public KillTracker(Map<UUID, Faction> factionOf, MinecraftServer server, List<CapturePoint> points, List<ControlPointDef> defs) {
      this.factionOf = factionOf;
      this.server = server;
      this.points = points;
      this.defs = defs;
   }

   public void initPlayer(UUID id) {
      this.kills.put(id, 0);
      this.deaths.put(id, 0);
   }

   public void removePlayer(UUID id) {
      this.kills.remove(id);
      this.deaths.remove(id);
      this.killStreak.remove(id);
      this.lastKilledBy.remove(id);
      this.recentHits.remove(id);
      this.score.remove(id);
   }

   /** Squad with the highest summed score, BF4's "ace squad"; squad id 0 when nobody scored. */
   public record BestSquad(int squadId, int score) {
   }

   public BestSquad bestSquad(Map<Integer, ? extends java.util.Collection<UUID>> squads) {
      int bestId = 0;
      int bestScore = 0;
      for (Entry<Integer, ? extends java.util.Collection<UUID>> e : squads.entrySet()) {
         int total = 0;
         for (UUID id : e.getValue()) {
            total += this.score.scoreOf(id);
         }

         if (total > bestScore) {
            bestScore = total;
            bestId = e.getKey();
         }
      }

      return new BestSquad(bestId, bestScore);
   }

   public MatchScore score() {
      return this.score;
   }

   /** Awards points and shows "+N label" next to the player's crosshair. */
   public void award(UUID id, MatchScore.Award award) {
      int total = this.score.award(id, award);
      ServerPlayer player = this.server.getPlayerList().getPlayer(id);
      if (player != null) {
         BattlefieldNetwork.sendScoreEvent(player, award.label(), award.points(), total);
      }
   }

   /**
    * Awards everyone of {@code faction} standing in the zone, e.g. the players present when a
    * point is captured.
    *
    * @param active the match's "on the field" test (online, alive, not downed or redeploying)
    */
   public void awardZone(ControlPointDef def, Faction faction, java.util.function.Predicate<UUID> active, MatchScore.Award award) {
      for (Entry<UUID, Faction> e : this.factionOf.entrySet()) {
         if (e.getValue() != faction || !active.test(e.getKey())) {
            continue;
         }

         ServerPlayer player = this.server.getPlayerList().getPlayer(e.getKey());
         if (player != null && def.contains(player.getX(), player.getY(), player.getZ())) {
            this.award(e.getKey(), award);
         }
      }
   }

   public void recordDeath(UUID victimId) {
      this.deaths.merge(victimId, 1, Integer::sum);
   }

   public void onDowned(UUID victimId, @Nullable UUID killerId) {
      this.killStreak.put(victimId, 0);
      this.lastKilledBy.put(victimId, killerId);
   }

   public void recordHit(UUID victimId, UUID attackerId, long tick) {
      this.recentHits.computeIfAbsent(victimId, k -> new LinkedHashMap<>()).put(attackerId, tick);
   }

   public void clearTransient() {
      this.recentHits.clear();
      this.killStreak.clear();
      this.lastKilledBy.clear();
      this.firstBlood = false;
   }

   public void handleKillCredit(UUID victimId, @Nullable UUID killerId) {
      if (killerId != null && !killerId.equals(victimId)) {
         Faction victimFaction = this.factionOf.get(victimId);
         Faction killerFaction = this.factionOf.get(killerId);
         if (victimFaction != null && killerFaction != null && victimFaction != killerFaction) {
            this.kills.merge(killerId, 1, Integer::sum);
            this.award(killerId, MatchScore.Award.KILL);
            ServerPlayer killer = this.server.getPlayerList().getPlayer(killerId);
            ServerPlayer victim = this.server.getPlayerList().getPlayer(victimId);
            String killerName = killer != null ? killer.getGameProfile().getName() : "未知";
            String victimName = victim != null ? victim.getGameProfile().getName() : "未知";
            String weapon = "";
            if (killer != null) {
               ItemStack item = killer.getMainHandItem();
               if (!item.isEmpty()) {
                  weapon = item.getHoverName().getString();
               }
            }

            for (UUID id : this.factionOf.keySet()) {
               ServerPlayer viewer = this.server.getPlayerList().getPlayer(id);
               if (viewer != null) {
                  BattlefieldNetwork.sendKillFeed(
                     viewer, killerName, victimName, ConquestMatch.factionCode(killerFaction), ConquestMatch.factionCode(victimFaction), weapon
                  );
               }
            }

            if (killer != null) {
               BattlefieldNetwork.sendHitFeedback(killer, true);
               killer.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.MASTER, 0.6F, 1.35F);
               this.killStreak.merge(killerId, 1, Integer::sum);
               int streak = this.killStreak.get(killerId);
               if (streak == 3 || streak == 5 || streak == 10 || streak == 15) {
                  killer.displayClientMessage(Component.literal("§7" + streak + " 连杀"), true);
               }

               if (!this.firstBlood) {
                  this.firstBlood = true;
                  killer.displayClientMessage(Component.literal("§e首杀"), true);
               }

               UUID prev = this.lastKilledBy.remove(killerId);
               if (prev != null && prev.equals(victimId)) {
                  killer.displayClientMessage(Component.literal("§7复仇"), true);
               }

               for (int i = 0; i < this.points.size(); i++) {
                  if (this.points.get(i).owner() == killerFaction && this.defs.get(i).contains(killer.getX(), killer.getY(), killer.getZ())) {
                     killer.displayClientMessage(Component.literal("§b守点击杀 §e" + this.defs.get(i).name()), true);
                     break;
                  }
               }
            }

            this.killStreak.put(victimId, 0);
            this.lastKilledBy.put(victimId, killerId);
            Map<UUID, Long> hitsOnVictim = this.recentHits.remove(victimId);
            if (hitsOnVictim != null) {
               long now = this.server.getTickCount();

               for (Entry<UUID, Long> e : hitsOnVictim.entrySet()) {
                  // Assist: an enemy of the victim (not the killer) hit it within the last 10 s.
                  if (!e.getKey().equals(killerId) && now - e.getValue() <= 200L && this.factionOf.get(e.getKey()) == killerFaction) {
                     this.award(e.getKey(), MatchScore.Award.ASSIST);
                     ServerPlayer assister = this.server.getPlayerList().getPlayer(e.getKey());
                     if (assister != null) {
                        assister.displayClientMessage(Component.literal("§e助攻 " + victimName), true);
                        assister.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.MASTER, 0.4F, 1.1F);
                     }
                  }
               }
            }
         }
      }
   }

   public int killsOf(UUID id) {
      return this.kills.getOrDefault(id, 0);
   }

   public int deathsOf(UUID id) {
      return this.deaths.getOrDefault(id, 0);
   }

   public int killStreakOf(UUID id) {
      return this.killStreak.getOrDefault(id, 0);
   }

   public Map<UUID, Integer> getKills() {
      return this.kills;
   }

   public Map<UUID, Integer> getDeaths() {
      return this.deaths;
   }

   public Map<UUID, Integer> getKillStreak() {
      return this.killStreak;
   }

   public Map<UUID, UUID> getLastKilledBy() {
      return this.lastKilledBy;
   }

   public Map<UUID, Map<UUID, Long>> getRecentHits() {
      return this.recentHits;
   }
}

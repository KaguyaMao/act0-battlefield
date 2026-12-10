package org.shee33.act0.battlefield.match;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.SquadJoinRules;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.network.DeploySquadMateDto;

public final class SquadManager {
   public static final int MAX_SQUAD_SIZE = 4;
   public static final int ALPHA_SQUAD_BASE = 1;
   public static final int BRAVO_SQUAD_BASE = 101;
   private final int squadSize;
   private final Map<UUID, Faction> factionOf;
   private final Map<UUID, Integer> squadOf = new LinkedHashMap<>();
   private final Map<Integer, LinkedHashSet<UUID>> squads = new LinkedHashMap<>();
   private final Map<Integer, UUID> squadLeaders = new LinkedHashMap<>();
   private final Set<Integer> lockedSquads = new LinkedHashSet<>();
   private final Map<Integer, Map<UUID, Long>> orderRequests = new LinkedHashMap<>();
   private final Map<Integer, SquadManager.SquadOrder> activeOrders = new LinkedHashMap<>();
   private Function<UUID, ServerPlayer> playerLookup;
   private ServerLevel level;
   private Map<UUID, Long> downedUntil;
   private double squadDeployEnemyBlockRadius;

   public SquadManager(int squadSize, Map<UUID, Faction> factionOf) {
      this.squadSize = squadSize;
      this.factionOf = factionOf;
   }

   void initDeployContext(Function<UUID, ServerPlayer> playerLookup, ServerLevel level, Map<UUID, Long> downedUntil, double squadDeployEnemyBlockRadius) {
      this.playerLookup = playerLookup;
      this.level = level;
      this.downedUntil = downedUntil;
      this.squadDeployEnemyBlockRadius = squadDeployEnemyBlockRadius;
   }

   public Map<UUID, Integer> getSquadOf() {
      return this.squadOf;
   }

   public Map<Integer, LinkedHashSet<UUID>> getSquads() {
      return this.squads;
   }

   public int getSquadSize() {
      return this.squadSize;
   }

   public void buildSquads() {
      this.squadOf.clear();
      this.squads.clear();
      int alphaSquad = 1;
      int bravoSquad = 101;
      int alphaCount = 0;
      int bravoCount = 0;

      for (Entry<UUID, Faction> e : this.factionOf.entrySet()) {
         int squadId;
         if (e.getValue() == Faction.ALPHA) {
            if (alphaCount > 0 && alphaCount % this.squadSize == 0) {
               alphaSquad++;
            }

            squadId = alphaSquad;
            alphaCount++;
         } else {
            if (bravoCount > 0 && bravoCount % this.squadSize == 0) {
               bravoSquad++;
            }

            squadId = bravoSquad;
            bravoCount++;
         }

         this.squadOf.put(e.getKey(), squadId);
         this.squads.computeIfAbsent(squadId, ignored -> new LinkedHashSet<>()).add(e.getKey());
      }

      for (Entry<Integer, LinkedHashSet<UUID>> entry : this.squads.entrySet()) {
         if (!this.squadLeaders.containsKey(entry.getKey()) && !entry.getValue().isEmpty()) {
            this.squadLeaders.put(entry.getKey(), entry.getValue().iterator().next());
         }
      }

      this.squadLeaders.keySet().removeIf(id -> !this.squads.containsKey(id));
      this.orderRequests.keySet().removeIf(id -> !this.squads.containsKey(id));
      this.activeOrders.keySet().removeIf(id -> !this.squads.containsKey(id));
   }

   public void assignLatecomer(UUID playerId, Faction faction) {
      List<Integer> underfull = new ArrayList<>();

      for (Entry<Integer, LinkedHashSet<UUID>> entry : this.squads.entrySet()) {
         LinkedHashSet<UUID> members = entry.getValue();
         if (!members.isEmpty() && members.size() < this.squadSize) {
            UUID firstMember = members.iterator().next();
            if (this.factionOf.get(firstMember) == faction) {
               underfull.add(entry.getKey());
            }
         }
      }

      boolean opensNewSquad = underfull.isEmpty();
      int squadId = opensNewSquad ? this.nextSquadId(faction) : underfull.get(ThreadLocalRandom.current().nextInt(underfull.size()));
      this.squadOf.put(playerId, squadId);
      this.squads.computeIfAbsent(squadId, ignored -> new LinkedHashSet<>()).add(playerId);
      if (opensNewSquad) {
         this.squadLeaders.put(squadId, playerId);
      }
   }

   public void removeMember(UUID playerId) {
      Integer squadId = this.squadOf.remove(playerId);
      if (squadId != null) {
         LinkedHashSet<UUID> members = this.squads.get(squadId);
         if (members != null) {
            members.remove(playerId);
         }

         Map<UUID, Long> requests = this.orderRequests.get(squadId);
         if (requests != null) {
            requests.remove(playerId);
         }

         if (members != null && !members.isEmpty()) {
            if (playerId.equals(this.squadLeaders.get(squadId))) {
               this.squadLeaders.put(squadId, members.iterator().next());
               if (requests != null) {
                  requests.clear();
               }

               this.activeOrders.remove(squadId);
            }
         } else {
            this.squads.remove(squadId);
            this.squadLeaders.remove(squadId);
            this.lockedSquads.remove(squadId);
            this.orderRequests.remove(squadId);
            this.activeOrders.remove(squadId);
         }
      }
   }

   private int nextSquadId(Faction faction) {
      int candidate = faction == Faction.ALPHA ? 1 : 101;

      while (this.squads.containsKey(candidate)) {
         candidate++;
      }

      return candidate;
   }

   @Nullable
   public Faction factionOfSquadId(int squadId) {
      if (squadId >= 101) {
         return Faction.BRAVO;
      } else {
         return squadId >= 1 ? Faction.ALPHA : null;
      }
   }

   public boolean isLocked(int squadId) {
      return this.lockedSquads.contains(squadId);
   }

   public boolean toggleLock(UUID playerId) {
      int squadId = this.squadIdOf(playerId);
      if (!SquadJoinRules.canToggleLock(this.isSquadLeader(playerId), squadId)) {
         return this.isLocked(squadId);
      } else if (this.lockedSquads.contains(squadId)) {
         this.lockedSquads.remove(squadId);
         return false;
      } else {
         this.lockedSquads.add(squadId);
         return true;
      }
   }

   public boolean leaveSquad(UUID playerId) {
      if (!SquadJoinRules.canLeave(this.squadIdOf(playerId))) {
         return false;
      }

      this.removeMember(playerId);
      return true;
   }

   public SquadJoinRules.Result joinSquad(UUID playerId, int targetSquadId) {
      Faction mine = this.factionOf.get(playerId);
      Faction targetFaction = this.factionOfSquadId(targetSquadId);
      LinkedHashSet<UUID> target = this.squads.get(targetSquadId);
      SquadJoinRules.Result result = SquadJoinRules.canJoin(
         this.squadIdOf(playerId), targetSquadId, target == null ? 0 : target.size(), this.isLocked(targetSquadId), mine != null && mine == targetFaction
      );
      if (result != SquadJoinRules.Result.OK) {
         return result;
      }

      this.removeMember(playerId);
      this.squadOf.put(playerId, targetSquadId);
      this.squads.computeIfAbsent(targetSquadId, ignored -> new LinkedHashSet<>()).add(playerId);
      this.squadLeaders.putIfAbsent(targetSquadId, playerId);
      return SquadJoinRules.Result.OK;
   }

   public List<Integer> squadIdsOf(Faction faction) {
      List<Integer> out = new ArrayList<>();

      for (Integer id : this.squads.keySet()) {
         if (this.factionOfSquadId(id) == faction) {
            out.add(id);
         }
      }

      Collections.sort(out);
      return out;
   }

   public boolean isSquadLeader(UUID playerId) {
      Integer squadId = this.squadOf.get(playerId);
      return squadId == null ? false : playerId.equals(this.squadLeaders.get(squadId));
   }

   public void requestOrder(UUID playerId, long currentTick) {
      Integer squadId = this.squadOf.get(playerId);
      if (squadId != null && !this.isSquadLeader(playerId)) {
         this.orderRequests.computeIfAbsent(squadId, k -> new LinkedHashMap<>()).putIfAbsent(playerId, currentTick);
      }
   }

   public void promoteLeader(int squadId, UUID newLeader) {
      LinkedHashSet<UUID> members = this.squads.get(squadId);
      if (members != null && members.contains(newLeader)) {
         this.squadLeaders.put(squadId, newLeader);
         Map<UUID, Long> requests = this.orderRequests.get(squadId);
         if (requests != null) {
            requests.clear();
         }
      }
   }

   public void tick(long currentTick) {
      for (Entry<Integer, Map<UUID, Long>> entry : new ArrayList<>(this.orderRequests.entrySet())) {
         int squadId = entry.getKey();
         UUID toPromote = null;

         for (Entry<UUID, Long> req : new ArrayList<>(entry.getValue().entrySet())) {
            if (currentTick - req.getValue() >= 1200L) {
               toPromote = req.getKey();
               break;
            }
         }

         if (toPromote != null) {
            this.promoteLeader(squadId, toPromote);
         }
      }
   }

   public int squadIdOf(UUID id) {
      return this.squadOf.getOrDefault(id, 0);
   }

   public int squadSizeOf(UUID id) {
      Integer squadId = this.squadOf.get(id);
      if (squadId == null) {
         return 0;
      }

      LinkedHashSet<UUID> members = this.squads.get(squadId);
      return members == null ? 0 : members.size();
   }

   public boolean isSameSquad(UUID a, UUID b) {
      int squadA = this.squadIdOf(a);
      return squadA != 0 && squadA == this.squadIdOf(b);
   }

   public void setOrder(int squadId, SquadManager.SquadOrder order) {
      this.activeOrders.put(squadId, order);
   }

   @Nullable
   public SquadManager.SquadOrder getOrder(int squadId) {
      return this.activeOrders.get(squadId);
   }

   public void clearOrder(int squadId) {
      this.activeOrders.remove(squadId);
   }

   public Map<Integer, SquadManager.SquadOrder> getActiveOrders() {
      return this.activeOrders;
   }

   public List<DeploySquadMateDto> deploySquadMateDtos(UUID self, Faction faction) {
      List<DeploySquadMateDto> list = new ArrayList<>();
      Integer squadId = this.squadOf.get(self);
      if (squadId == null) {
         return list;
      }

      LinkedHashSet<UUID> members = this.squads.get(squadId);
      if (members == null) {
         return list;
      }

      for (UUID mateId : members) {
         if (!mateId.equals(self)) {
            ServerPlayer mate = this.playerLookup.apply(mateId);
            if (mate != null && mate.m_9236_() == this.level && mate.m_6084_() && !mate.m_5833_()) {
               boolean deployable = !this.enemyNear(mate, faction, this.squadDeployEnemyBlockRadius) && !this.downedUntil.containsKey(mateId);
               list.add(
                  new DeploySquadMateDto(
                     mateId.toString(), mate.m_36316_().getName(), mate.m_19879_(), deployable, mate.m_20185_(), mate.m_20186_() + 1.0, mate.m_20189_()
                  )
               );
            }
         }
      }

      return list;
   }

   @Nullable
   public DeploySquadMateDto firstDeployableSquadMate(UUID self, Faction faction) {
      for (DeploySquadMateDto mate : this.deploySquadMateDtos(self, faction)) {
         if (mate.deployable()) {
            return mate;
         }
      }

      return null;
   }

   @Nullable
   public BattlefieldData.BaseSpawn bestSquadSpawn(UUID self, Faction faction) {
      DeploySquadMateDto first = this.firstDeployableSquadMate(self, faction);
      return first != null ? this.squadMateSpawn(self, faction, first.id()) : null;
   }

   @Nullable
   public BattlefieldData.BaseSpawn squadMateSpawn(UUID self, Faction faction, String targetId) {
      if (targetId != null && !targetId.isBlank()) {
         UUID mateUuid;
         try {
            mateUuid = UUID.fromString(targetId);
         } catch (IllegalArgumentException e) {
            return null;
         }

         Integer squadId = this.squadOf.get(self);
         LinkedHashSet<UUID> members = squadId == null ? null : this.squads.get(squadId);
         if (members != null && members.contains(mateUuid)) {
            ServerPlayer mate = this.playerLookup.apply(mateUuid);
            if (mate == null || mate.m_9236_() != this.level || !mate.m_6084_() || mate.m_5833_() || this.downedUntil.containsKey(mateUuid)) {
               return null;
            } else {
               return this.enemyNear(mate, faction, this.squadDeployEnemyBlockRadius)
                  ? null
                  : new BattlefieldData.BaseSpawn(mate.m_20185_(), mate.m_20186_(), mate.m_20189_(), mate.m_146908_(), mate.m_146909_());
            }
         } else {
            return null;
         }
      } else {
         return this.bestSquadSpawn(self, faction);
      }
   }

   @Nullable
   public BattlefieldData.BaseSpawn livingSquadmateSpawn(UUID self) {
      Integer squadId = this.squadOf.get(self);
      if (squadId == null) {
         return null;
      }

      LinkedHashSet<UUID> members = this.squads.get(squadId);
      if (members == null) {
         return null;
      }

      for (UUID mateId : members) {
         if (!mateId.equals(self)) {
            ServerPlayer mate = this.playerLookup.apply(mateId);
            if (mate != null && mate.m_9236_() == this.level && mate.m_6084_() && !mate.m_5833_()) {
               return new BattlefieldData.BaseSpawn(mate.m_20185_(), mate.m_20186_(), mate.m_20189_(), mate.m_146908_(), mate.m_146909_());
            }
         }
      }

      return null;
   }

   private boolean enemyNear(ServerPlayer origin, Faction faction, double radius) {
      double r2 = radius * radius;

      for (Entry<UUID, Faction> e : this.factionOf.entrySet()) {
         if (e.getValue() != faction) {
            ServerPlayer enemy = this.playerLookup.apply(e.getKey());
            if (enemy != null && enemy.m_9236_() == this.level && enemy.m_6084_() && !enemy.m_5833_() && !this.downedUntil.containsKey(e.getKey())) {
               double dx = enemy.m_20185_() - origin.m_20185_();
               double dz = enemy.m_20189_() - origin.m_20189_();
               if (dx * dx + dz * dz <= r2) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public record SquadOrder(int pointId, boolean attack) {
   }
}

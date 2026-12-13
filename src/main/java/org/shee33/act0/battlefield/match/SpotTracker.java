package org.shee33.act0.battlefield.match;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.UUID;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.SpotRules;

/**
 * Enemy spotting for one match: which enemies are spotted until when, and each spotter's cooldown.
 *
 * <p>Times are server ticks (20 per second). The match owns the faction map and player lookup;
 * this class only reads them. A spot request is checked against {@link SpotRules} (range, view
 * cone, line of sight), so a modified client cannot mark enemies it could not see.
 */
final class SpotTracker {
   /** Minimum ticks between two accepted spots by the same player. */
   static final long SPOT_COOLDOWN_TICKS = 4L;
   /** How long a spot lasts, counted from the first spot of the current marking. */
   static final long SPOT_DURATION_TICKS = 100L;

   private final Map<UUID, Faction> factionOf;
   private final Function<UUID, ServerPlayer> playerOf;
   private final Map<UUID, Long> spottedUntil = new LinkedHashMap<>();
   private final Map<UUID, Long> spotFirstTick = new LinkedHashMap<>();
   private final Map<UUID, Long> lastSpotTick = new LinkedHashMap<>();
   /** Spotted target → viewers this tracker showed its outline to, so it can take exactly those away. */
   private final Map<UUID, Set<UUID>> shownTo = new LinkedHashMap<>();

   /**
    * @param factionOf the match's live member → faction map
    * @param playerOf  online player lookup; returns null for players who are offline
    */
   SpotTracker(Map<UUID, Faction> factionOf, Function<UUID, ServerPlayer> playerOf) {
      this.factionOf = factionOf;
      this.playerOf = playerOf;
   }

   /** Handles a spot request from {@code spotter} on the entity with {@code targetEntityId}. */
   void spot(@Nullable ServerPlayer spotter, int targetEntityId, ServerLevel level, long now) {
      if (spotter == null || !spotter.isAlive() || spotter.isSpectator()) {
         // Redeploying players watch from the spectator overview and cannot spot from there.
         return;
      }

      Long lastTick = this.lastSpotTick.get(spotter.getUUID());
      if (lastTick != null && now - lastTick < SPOT_COOLDOWN_TICKS) {
         return;
      }

      Faction spotterFaction = this.factionOf.get(spotter.getUUID());
      if (spotterFaction == null) {
         return;
      }

      if (!(level.getEntity(targetEntityId) instanceof ServerPlayer enemy) || enemy == spotter) {
         return;
      }

      Faction enemyFaction = this.factionOf.get(enemy.getUUID());
      if (enemyFaction == null || enemyFaction == spotterFaction) {
         return;
      }

      if (!enemy.isAlive() || enemy.isSpectator() || !SpotRules.canSpot(level, spotter, enemy, SpotRules.SERVER_CONE_DEGREES)) {
         return;
      }

      this.lastSpotTick.put(spotter.getUUID(), now);
      UUID targetUuid = enemy.getUUID();
      long firstTick = this.spotFirstTick.computeIfAbsent(targetUuid, ignored -> now);
      this.spottedUntil.put(targetUuid, firstTick + SPOT_DURATION_TICKS);

      for (UUID mateId : this.factionOf.keySet()) {
         if (this.factionOf.get(mateId) == spotterFaction) {
            ServerPlayer mate = this.playerOf.apply(mateId);
            if (mate != null) {
               GlowSync.showGlowTo(mate, enemy);
               this.shownTo.computeIfAbsent(targetUuid, ignored -> new HashSet<>()).add(mateId);
            }
         }
      }

      spotter.displayClientMessage(Component.literal("§e已标记敌人 §c" + enemy.getGameProfile().getName()), true);
   }

   /**
    * Ends spots whose time is up and takes the outline away from the spotting side. The glow was
    * shown per viewer, so clearing the target's own glowing tag alone would leave it on screen.
    */
   void tick(long now) {
      if (this.spottedUntil.isEmpty()) {
         return;
      }

      List<UUID> expired = new ArrayList<>();
      for (Entry<UUID, Long> e : this.spottedUntil.entrySet()) {
         if (now >= e.getValue()) {
            expired.add(e.getKey());
         }
      }

      for (UUID id : expired) {
         this.spottedUntil.remove(id);
         this.spotFirstTick.remove(id);
         this.unshow(id);
      }
   }

   /** Ends every spot (match end or abort) and takes the outlines away. */
   void clear() {
      for (UUID id : new ArrayList<>(this.shownTo.keySet())) {
         this.unshow(id);
      }

      this.spottedUntil.clear();
      this.spotFirstTick.clear();
      this.lastSpotTick.clear();
   }

   private void unshow(UUID targetId) {
      Set<UUID> viewers = this.shownTo.remove(targetId);
      ServerPlayer target = this.playerOf.apply(targetId);
      if (target == null) {
         return;
      }

      target.setGlowingTag(false);
      if (viewers == null) {
         return;
      }

      for (UUID viewerId : viewers) {
         ServerPlayer viewer = this.playerOf.apply(viewerId);
         if (viewer != null && GlowSync.isShown(viewer, target)) {
            GlowSync.hideGlowFrom(viewer, target);
         }
      }
   }
}

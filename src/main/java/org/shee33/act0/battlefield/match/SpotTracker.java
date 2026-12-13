package org.shee33.act0.battlefield.match;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.shee33.act0.battlefield.core.Faction;

/**
 * Enemy spotting for one match: which enemies are spotted until when, and each spotter's cooldown.
 *
 * <p>Times are server ticks (20 per second). The match owns the faction map and player lookup;
 * this class only reads them.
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
      if (spotter == null) {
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

      this.lastSpotTick.put(spotter.getUUID(), now);
      UUID targetUuid = enemy.getUUID();
      long firstTick = this.spotFirstTick.computeIfAbsent(targetUuid, ignored -> now);
      this.spottedUntil.put(targetUuid, firstTick + SPOT_DURATION_TICKS);

      for (UUID mateId : this.factionOf.keySet()) {
         if (this.factionOf.get(mateId) == spotterFaction) {
            ServerPlayer mate = this.playerOf.apply(mateId);
            if (mate != null) {
               GlowSync.showGlowTo(mate, enemy);
            }
         }
      }

      spotter.displayClientMessage(Component.literal("§e已标记敌人 §c" + enemy.getGameProfile().getName()), true);
   }

   /** Ends spots whose time is up. */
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
         ServerPlayer target = this.playerOf.apply(id);
         if (target != null) {
            target.setGlowingTag(false);
         }
      }
   }

   void clear() {
      this.spottedUntil.clear();
      this.spotFirstTick.clear();
      this.lastSpotTick.clear();
   }
}

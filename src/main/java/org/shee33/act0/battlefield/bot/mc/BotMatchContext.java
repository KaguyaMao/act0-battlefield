package org.shee33.act0.battlefield.bot.mc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.shee33.act0.battlefield.bot.ConquestTactics;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.MatchPhase;
import org.shee33.act0.battlefield.match.ConquestMatch;
import org.shee33.act0.battlefield.match.SquadManager;

final class BotMatchContext {
   private static final Map<ResourceKey<Level>, BotMatchContext.CachedPoints> POINT_CACHE = new HashMap<>();
   private final ConquestMatch match;
   private final BotPlayer bot;
   private final Faction faction;
   private final List<BotMatchContext.PointState> points;

   private BotMatchContext(ConquestMatch match, BotPlayer bot, Faction faction, List<BotMatchContext.PointState> points) {
      this.match = match;
      this.bot = bot;
      this.faction = faction;
      this.points = points;
   }

   @Nullable
   static BotMatchContext of(BotPlayer bot, long tick) {
      ConquestMatch match = Act0Battlefield.manager().activeContaining(bot.m_20148_());
      if (match != null && !match.isEnded()) {
         Faction faction = match.factionOf(bot.m_20148_());
         return faction == null ? null : new BotMatchContext(match, bot, faction, pointsOf(match, tick));
      } else {
         return null;
      }
   }

   private static List<BotMatchContext.PointState> pointsOf(ConquestMatch match, long tick) {
      ResourceKey<Level> key = match.level().m_46472_();
      BotMatchContext.CachedPoints cached = POINT_CACHE.get(key);
      if (cached != null && cached.tick() == tick) {
         return cached.points();
      }

      List<BotMatchContext.PointState> states = new ArrayList<>();

      for (ConquestMatch.PointView view : match.pointViews()) {
         states.add(new BotMatchContext.PointState(view, match.occupancyOf(view.def())));
      }

      List<BotMatchContext.PointState> immutable = List.copyOf(states);
      POINT_CACHE.put(key, new BotMatchContext.CachedPoints(tick, immutable));
      return immutable;
   }

   static void forgetMatch(ResourceKey<Level> dimension) {
      POINT_CACHE.remove(dimension);
   }

   static void clearCache() {
      POINT_CACHE.clear();
   }

   ConquestMatch match() {
      return this.match;
   }

   Faction faction() {
      return this.faction;
   }

   MatchPhase phase() {
      return this.match.phase();
   }

   boolean live() {
      return this.match.phase() == MatchPhase.LIVE && !this.match.isPaused();
   }

   List<BotMatchContext.PointState> points() {
      return this.points;
   }

   float healthFraction() {
      float max = Math.max(1.0F, this.bot.m_21233_());
      return this.bot.m_21223_() / max;
   }

   int squadId() {
      return this.match.squadIdOf(this.bot.m_20148_());
   }

   @Nullable
   SquadManager.SquadOrder squadOrder() {
      return this.match.squads().getOrder(this.squadId());
   }

   List<UUID> squadMates() {
      List<UUID> mates = new ArrayList<>();
      LinkedHashSet<UUID> members = this.match.squads().getSquads().get(this.squadId());
      if (members != null) {
         for (UUID id : members) {
            if (!id.equals(this.bot.m_20148_())) {
               mates.add(id);
            }
         }
      }

      mates.sort(UUID::compareTo);
      return mates;
   }

   int squadRank() {
      int rank = 0;

      for (UUID mate : this.squadMates()) {
         if (mate.compareTo(this.bot.m_20148_()) < 0) {
            rank++;
         }
      }

      return rank;
   }

   List<ConquestTactics.PointAssessment> assessments() {
      SquadManager.SquadOrder order = this.squadOrder();
      List<ConquestTactics.PointAssessment> out = new ArrayList<>(this.points.size());

      for (BotMatchContext.PointState state : this.points) {
         ConquestMatch.PointView view = state.view();
         Faction owner = view.owner();
         ConquestTactics.PointStance stance = owner == null
            ? ConquestTactics.PointStance.NEUTRAL
            : (owner == this.faction ? ConquestTactics.PointStance.MINE : ConquestTactics.PointStance.ENEMY);
         double levelForMe = this.faction == Faction.ALPHA ? view.level() : -view.level();
         Vec3 center = view.center();
         double dx = center.f_82479_ - this.bot.m_20185_();
         double dz = center.f_82481_ - this.bot.m_20189_();
         out.add(
            new ConquestTactics.PointAssessment(
               view.pointId(),
               stance,
               levelForMe,
               Math.sqrt(dx * dx + dz * dz),
               state.occupancy().of(this.faction),
               state.occupancy().of(this.faction.opponent()),
               order != null && order.pointId() == view.pointId()
            )
         );
      }

      return out;
   }

   ConquestTactics.Situation situation() {
      int mine = this.match.ownedPoints(this.faction);
      int theirs = this.match.ownedPoints(this.faction.opponent());
      double ratio = this.match.startingTicketsHint() <= 0 ? 1.0 : (double)this.match.displayTickets(this.faction) / this.match.startingTicketsHint();
      return new ConquestTactics.Situation(mine, theirs, ratio);
   }

   Optional<ConquestTactics.PointAssessment> objective() {
      return ConquestTactics.pick(this.assessments(), this.situation());
   }

   @Nullable
   Vec3 pointCenter(int pointId) {
      for (BotMatchContext.PointState state : this.points) {
         if (state.view().pointId() == pointId) {
            return state.view().center();
         }
      }

      return null;
   }

   private record CachedPoints(long tick, List<BotMatchContext.PointState> points) {
   }

   record PointState(ConquestMatch.PointView view, ConquestMatch.ZoneOccupancy occupancy) {
   }
}

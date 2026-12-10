package org.shee33.act0.battlefield.match;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket.Action;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team.Visibility;

public final class RelativeTeamSync {
   private static final Set<String> initializedViewers = new HashSet<>();
   private static final Map<UUID, Map<UUID, RelativeTeamSync.Relation>> lastKnownMembers = new HashMap<>();

   private RelativeTeamSync() {
   }

   public static void sync(
      ServerPlayer viewer, Collection<UUID> players, Function<UUID, ServerPlayer> playerResolver, Function<UUID, RelativeTeamSync.Relation> relationResolver
   ) {
      if (viewer != null && players != null) {
         UUID vId = viewer.m_20148_();
         String vKey = vId.toString();
         boolean firstTime = initializedViewers.add(vKey);
         String fName = teamName(viewer, 'F');
         String dName = teamName(viewer, 'D');
         String eName = teamName(viewer, 'E');
         Scoreboard board = new Scoreboard();
         PlayerTeam friendly = board.m_83492_(fName);
         friendly.m_83351_(ChatFormatting.BLUE);
         friendly.m_83346_(Visibility.ALWAYS);
         PlayerTeam friendlyDowned = board.m_83492_(dName);
         friendlyDowned.m_83351_(ChatFormatting.GOLD);
         friendlyDowned.m_83346_(Visibility.ALWAYS);
         PlayerTeam enemy = board.m_83492_(eName);
         enemy.m_83351_(ChatFormatting.RED);
         enemy.m_83346_(Visibility.NEVER);
         if (firstTime) {
            viewer.f_8906_.m_9829_(ClientboundSetPlayerTeamPacket.m_179332_(friendly, true));
            viewer.f_8906_.m_9829_(ClientboundSetPlayerTeamPacket.m_179332_(friendlyDowned, true));
            viewer.f_8906_.m_9829_(ClientboundSetPlayerTeamPacket.m_179332_(enemy, true));
         }

         Map<UUID, RelativeTeamSync.Relation> lastKnown = lastKnownMembers.get(vId);
         Map<UUID, RelativeTeamSync.Relation> nextKnown = new HashMap<>();

         for (UUID id : players) {
            ServerPlayer target = playerResolver.apply(id);
            if (target != null) {
               RelativeTeamSync.Relation relation = relationResolver.apply(id);
               if (relation != null) {
                  nextKnown.put(id, relation);
                  RelativeTeamSync.Relation previous = lastKnown == null ? null : lastKnown.get(id);
                  if (previous != relation) {
                     if (previous != null) {
                        viewer.f_8906_
                           .m_9829_(
                              ClientboundSetPlayerTeamPacket.m_179328_(teamFor(previous, friendly, friendlyDowned, enemy), target.m_6302_(), Action.REMOVE)
                           );
                     }

                     viewer.f_8906_
                        .m_9829_(ClientboundSetPlayerTeamPacket.m_179328_(teamFor(relation, friendly, friendlyDowned, enemy), target.m_6302_(), Action.ADD));
                  }
               }
            }
         }

         if (lastKnown != null) {
            for (Entry<UUID, RelativeTeamSync.Relation> e : lastKnown.entrySet()) {
               UUID id = e.getKey();
               if (!nextKnown.containsKey(id)) {
                  ServerPlayer target = playerResolver.apply(id);
                  if (target != null) {
                     viewer.f_8906_
                        .m_9829_(
                           ClientboundSetPlayerTeamPacket.m_179328_(teamFor(e.getValue(), friendly, friendlyDowned, enemy), target.m_6302_(), Action.REMOVE)
                        );
                  }
               }
            }
         }

         lastKnownMembers.put(vId, nextKnown);
      }
   }

   private static PlayerTeam teamFor(RelativeTeamSync.Relation relation, PlayerTeam friendly, PlayerTeam friendlyDowned, PlayerTeam enemy) {
      return switch (relation) {
         case FRIENDLY -> friendly;
         case FRIENDLY_DOWNED -> friendlyDowned;
         case ENEMY -> enemy;
      };
   }

   public static void clear(ServerPlayer viewer) {
      if (viewer != null) {
         UUID vId = viewer.m_20148_();
         initializedViewers.remove(vId.toString());
         lastKnownMembers.remove(vId);
         Scoreboard board = new Scoreboard();
         PlayerTeam f = board.m_83492_(teamName(viewer, 'F'));
         PlayerTeam d = board.m_83492_(teamName(viewer, 'D'));
         PlayerTeam e = board.m_83492_(teamName(viewer, 'E'));
         viewer.f_8906_.m_9829_(ClientboundSetPlayerTeamPacket.m_179326_(f));
         viewer.f_8906_.m_9829_(ClientboundSetPlayerTeamPacket.m_179326_(d));
         viewer.f_8906_.m_9829_(ClientboundSetPlayerTeamPacket.m_179326_(e));
      }
   }

   public static void removeTarget(ServerPlayer viewer, ServerPlayer target) {
      if (viewer != null && target != null) {
         UUID vId = viewer.m_20148_();
         UUID tId = target.m_20148_();
         Map<UUID, RelativeTeamSync.Relation> lastKnown = lastKnownMembers.get(vId);
         if (lastKnown != null) {
            lastKnown.remove(tId);
         }

         Scoreboard board = new Scoreboard();
         PlayerTeam f = board.m_83492_(teamName(viewer, 'F'));
         PlayerTeam d = board.m_83492_(teamName(viewer, 'D'));
         PlayerTeam e = board.m_83492_(teamName(viewer, 'E'));
         String name = target.m_6302_();
         viewer.f_8906_.m_9829_(ClientboundSetPlayerTeamPacket.m_179328_(f, name, Action.REMOVE));
         viewer.f_8906_.m_9829_(ClientboundSetPlayerTeamPacket.m_179328_(d, name, Action.REMOVE));
         viewer.f_8906_.m_9829_(ClientboundSetPlayerTeamPacket.m_179328_(e, name, Action.REMOVE));
      }
   }

   public static void reset(UUID viewerId) {
      if (viewerId != null) {
         initializedViewers.remove(viewerId.toString());
         lastKnownMembers.remove(viewerId);
      }
   }

   private static String teamName(ServerPlayer viewer, char suffix) {
      String base = "bf" + Integer.toHexString(viewer.m_20148_().hashCode()) + suffix;
      return base.length() <= 16 ? base : base.substring(0, 16);
   }

   public enum Relation {
      FRIENDLY,
      FRIENDLY_DOWNED,
      ENEMY;
   }
}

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
         UUID vId = viewer.getUUID();
         String vKey = vId.toString();
         boolean firstTime = initializedViewers.add(vKey);
         String fName = teamName(viewer, 'F');
         String dName = teamName(viewer, 'D');
         String eName = teamName(viewer, 'E');
         Scoreboard board = new Scoreboard();
         PlayerTeam friendly = board.addPlayerTeam(fName);
         friendly.setColor(ChatFormatting.BLUE);
         friendly.setNameTagVisibility(Visibility.ALWAYS);
         PlayerTeam friendlyDowned = board.addPlayerTeam(dName);
         friendlyDowned.setColor(ChatFormatting.GOLD);
         friendlyDowned.setNameTagVisibility(Visibility.ALWAYS);
         PlayerTeam enemy = board.addPlayerTeam(eName);
         enemy.setColor(ChatFormatting.RED);
         enemy.setNameTagVisibility(Visibility.NEVER);
         if (firstTime) {
            viewer.connection.send(ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(friendly, true));
            viewer.connection.send(ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(friendlyDowned, true));
            viewer.connection.send(ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(enemy, true));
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
                        viewer.connection
                           .send(
                              ClientboundSetPlayerTeamPacket.createPlayerPacket(teamFor(previous, friendly, friendlyDowned, enemy), target.getScoreboardName(), Action.REMOVE)
                           );
                     }

                     viewer.connection
                        .send(ClientboundSetPlayerTeamPacket.createPlayerPacket(teamFor(relation, friendly, friendlyDowned, enemy), target.getScoreboardName(), Action.ADD));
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
                     viewer.connection
                        .send(
                           ClientboundSetPlayerTeamPacket.createPlayerPacket(teamFor(e.getValue(), friendly, friendlyDowned, enemy), target.getScoreboardName(), Action.REMOVE)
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
         UUID vId = viewer.getUUID();
         initializedViewers.remove(vId.toString());
         lastKnownMembers.remove(vId);
         Scoreboard board = new Scoreboard();
         PlayerTeam f = board.addPlayerTeam(teamName(viewer, 'F'));
         PlayerTeam d = board.addPlayerTeam(teamName(viewer, 'D'));
         PlayerTeam e = board.addPlayerTeam(teamName(viewer, 'E'));
         viewer.connection.send(ClientboundSetPlayerTeamPacket.createRemovePacket(f));
         viewer.connection.send(ClientboundSetPlayerTeamPacket.createRemovePacket(d));
         viewer.connection.send(ClientboundSetPlayerTeamPacket.createRemovePacket(e));
      }
   }

   public static void removeTarget(ServerPlayer viewer, ServerPlayer target) {
      if (viewer != null && target != null) {
         UUID vId = viewer.getUUID();
         UUID tId = target.getUUID();
         Map<UUID, RelativeTeamSync.Relation> lastKnown = lastKnownMembers.get(vId);
         if (lastKnown != null) {
            lastKnown.remove(tId);
         }

         Scoreboard board = new Scoreboard();
         PlayerTeam f = board.addPlayerTeam(teamName(viewer, 'F'));
         PlayerTeam d = board.addPlayerTeam(teamName(viewer, 'D'));
         PlayerTeam e = board.addPlayerTeam(teamName(viewer, 'E'));
         String name = target.getScoreboardName();
         viewer.connection.send(ClientboundSetPlayerTeamPacket.createPlayerPacket(f, name, Action.REMOVE));
         viewer.connection.send(ClientboundSetPlayerTeamPacket.createPlayerPacket(d, name, Action.REMOVE));
         viewer.connection.send(ClientboundSetPlayerTeamPacket.createPlayerPacket(e, name, Action.REMOVE));
      }
   }

   public static void reset(UUID viewerId) {
      if (viewerId != null) {
         initializedViewers.remove(viewerId.toString());
         lastKnownMembers.remove(viewerId);
      }
   }

   private static String teamName(ServerPlayer viewer, char suffix) {
      String base = "bf" + Integer.toHexString(viewer.getUUID().hashCode()) + suffix;
      return base.length() <= 16 ? base : base.substring(0, 16);
   }

   public enum Relation {
      FRIENDLY,
      FRIENDLY_DOWNED,
      ENEMY;
   }
}

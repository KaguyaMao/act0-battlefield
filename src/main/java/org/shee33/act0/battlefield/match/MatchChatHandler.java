package org.shee33.act0.battlefield.match;

import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.shee33.act0.battlefield.core.ChatMessageText;
import org.shee33.act0.battlefield.core.Faction;

public final class MatchChatHandler {
   private final ConquestManager conquestManager;
   private final BreakthroughManager breakthroughManager;

   public MatchChatHandler(ConquestManager conquestManager, BreakthroughManager breakthroughManager) {
      this.conquestManager = conquestManager;
      this.breakthroughManager = breakthroughManager;
   }

   @SubscribeEvent
   public void onServerChat(ServerChatEvent event) {
      ServerPlayer sender = event.getPlayer();
      UUID senderId = sender.getUUID();
      String messageText = messageText(event, sender.getGameProfile().getName());
      ConquestMatch conquest = this.conquestManager.activeContaining(senderId);
      if (conquest != null) {
         event.setCanceled(true);
         this.broadcast(sender, messageText, conquest::contains, conquest::factionOf, conquest::isSameSquad);
      } else {
         BreakthroughMatch breakthrough = this.breakthroughManager.activeContaining(senderId);
         if (breakthrough != null) {
            event.setCanceled(true);
            this.broadcast(sender, messageText, breakthrough::contains, breakthrough::factionOf, breakthrough::isSameSquad);
         }
      }
   }

   private static String messageText(ServerChatEvent event, String senderName) {
      return ChatMessageText.bodyOf(event.getRawText(), event.getMessage().getString(), senderName);
   }

   private void broadcast(
      ServerPlayer sender, String messageText, Predicate<UUID> isParticipant, Function<UUID, Faction> factionOf, BiPredicate<UUID, UUID> isSameSquad
   ) {
      MinecraftServer server = sender.getServer();
      if (server != null) {
         UUID senderId = sender.getUUID();
         Faction senderFaction = factionOf.apply(senderId);
         String senderName = sender.getGameProfile().getName();

         for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
            UUID viewerId = viewer.getUUID();
            if (isParticipant.test(viewerId)) {
               String color = relationColor(senderFaction, factionOf.apply(viewerId), senderId, viewerId, isSameSquad);
               viewer.sendSystemMessage(Component.literal(color + senderName + "§f: " + messageText));
            }
         }
      }
   }

   private static String relationColor(Faction senderFaction, Faction viewerFaction, UUID senderId, UUID viewerId, BiPredicate<UUID, UUID> isSameSquad) {
      if (senderFaction != null && viewerFaction != null && senderFaction == viewerFaction) {
         return isSameSquad.test(senderId, viewerId) ? "§a" : "§9";
      } else {
         return "§c";
      }
   }
}

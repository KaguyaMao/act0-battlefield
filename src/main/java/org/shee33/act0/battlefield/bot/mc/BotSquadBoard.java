package org.shee33.act0.battlefield.bot.mc;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

final class BotSquadBoard {
   static final BotSquadBoard INSTANCE = new BotSquadBoard();
   private final Map<BotSquadBoard.Key, Map<UUID, UUID>> engagements = new HashMap<>();

   private BotSquadBoard() {
   }

   void reportEngagement(ResourceKey<Level> dimension, int squadId, UUID botId, @Nullable UUID targetId) {
      Map<UUID, UUID> perSquad = this.engagements.computeIfAbsent(new BotSquadBoard.Key(dimension, squadId), k -> new HashMap<>());
      if (targetId == null) {
         perSquad.remove(botId);
      } else {
         perSquad.put(botId, targetId);
      }
   }

   boolean teammateEngaging(ResourceKey<Level> dimension, int squadId, UUID askerId, @Nullable UUID targetId) {
      Map<UUID, UUID> perSquad = this.engagements.get(new BotSquadBoard.Key(dimension, squadId));
      if (perSquad != null && targetId != null) {
         for (Entry<UUID, UUID> e : perSquad.entrySet()) {
            if (!e.getKey().equals(askerId) && targetId.equals(e.getValue())) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   void clearMatch(ResourceKey<Level> dimension) {
      Iterator<BotSquadBoard.Key> keys = this.engagements.keySet().iterator();

      while (keys.hasNext()) {
         if (keys.next().dimension().equals(dimension)) {
            keys.remove();
         }
      }
   }

   void clear() {
      this.engagements.clear();
   }

   private record Key(ResourceKey<Level> dimension, int squadId) {
   }
}

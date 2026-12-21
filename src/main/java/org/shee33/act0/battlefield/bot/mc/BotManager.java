package org.shee33.act0.battlefield.bot.mc;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.shee33.act0.battlefield.bot.AimModel;
import org.shee33.act0.battlefield.bot.BotDifficultyRegistry;
import org.shee33.act0.battlefield.bot.BotNames;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.match.ConquestMatch;

public final class BotManager {
   public static final BotManager INSTANCE = new BotManager();
   private static final BotDifficultyRegistry DIFFICULTY = new BotDifficultyRegistry();
   private final Map<UUID, BotTask> tasks = new LinkedHashMap<>();
   private BiPredicate<ServerPlayer, ServerPlayer> hostility = BotHostility::isEnemy;

   private BotManager() {
   }

   static BotDifficultyRegistry difficultyRegistry() {
      return DIFFICULTY;
   }

   public List<String> addToMatch(MinecraftServer server, ConquestMatch match, Faction faction, int count) {
      BattlefieldData.BaseSpawn base = match.data().base(faction);
      if (base == null) {
         return List.of();
      }

      Set<String> taken = new LinkedHashSet<>(this.activeNames());
      List<String> names = BotNames.pick(count, taken, server.getTickCount());
      List<String> added = new ArrayList<>();
      ServerLevel level = match.level();

      for (String name : names) {
         BotPlayer bot = BotSpawner.spawn(server, level, name, base.x(), base.y(), base.z(), base.yaw(), base.pitch());
         if (bot != null) {
            if (!match.addLatecomer(bot, faction)) {
               BotSpawner.despawn(server, bot);
            } else {
               this.tasks.put(bot.getUUID(), new BotTask(bot));
               added.add(name);
            }
         }
      }

      return added;
   }

   public List<String> spawnBare(MinecraftServer server, ServerLevel level, double x, double y, double z, int count) {
      Set<String> taken = new LinkedHashSet<>(this.activeNames());
      List<String> added = new ArrayList<>();

      for (String name : BotNames.pick(count, taken, server.getTickCount())) {
         BotPlayer bot = BotSpawner.spawn(server, level, name, x, y, z, 0.0F, 0.0F);
         if (bot != null) {
            this.tasks.put(bot.getUUID(), new BotTask(bot));
            added.add(name);
         }
      }

      return added;
   }

   public boolean despawn(MinecraftServer server, String name) {
      BotTask task = this.tasks.remove(BotNames.uuidOf(name));
      if (task == null) {
         return false;
      }

      this.detach(server, task);
      return true;
   }

   public int despawnAll(MinecraftServer server) {
      List<BotTask> all = new ArrayList<>(this.tasks.values());
      this.tasks.clear();

      for (BotTask task : all) {
         this.detach(server, task);
      }

      BotSquadBoard.INSTANCE.clear();
      BotMatchContext.clearCache();
      return all.size();
   }

   public int despawnInLevel(MinecraftServer server, ResourceKey<Level> dimension) {
      List<BotTask> matched = new ArrayList<>();
      this.tasks.entrySet().removeIf(entry -> {
         BotTask task = entry.getValue();
         if (task.bot.serverLevel().dimension().equals(dimension)) {
            matched.add(task);
            return true;
         }
         return false;
      });

      for (BotTask task : matched) {
         this.detach(server, task);
      }

      this.onMatchEnded(dimension);
      return matched.size();
   }

   private void detach(MinecraftServer server, BotTask task) {
      ConquestMatch match = Act0Battlefield.manager().activeContaining(task.bot.getUUID());
      if (match != null && !match.isEnded()) {
         match.quitPlayer(task.bot);
      }

      task.releaseNavigation();
      BotSpawner.despawn(server, task.bot);
   }

   public List<String> activeNames() {
      List<String> names = new ArrayList<>(this.tasks.size());

      for (BotTask task : this.tasks.values()) {
         names.add(task.bot.getGameProfile().getName());
      }

      return names;
   }

   public int activeCount() {
      return this.tasks.size();
   }

   public boolean setDifficulty(String name, AimModel.Difficulty difficulty) {
      BotTask task = this.tasks.get(BotNames.uuidOf(name));
      if (task == null) {
         return false;
      }

      task.rebuildWeapon(difficulty);
      return true;
   }

   public int setDifficultyForAll(AimModel.Difficulty difficulty) {
      for (BotTask task : this.tasks.values()) {
         task.rebuildWeapon(difficulty);
      }

      return this.tasks.size();
   }

   @Nullable
   public AimModel.Difficulty difficultyOf(String name) {
      BotTask task = this.tasks.get(BotNames.uuidOf(name));
      return task != null ? task.difficulty : null;
   }

   public void setHostility(BiPredicate<ServerPlayer, ServerPlayer> hostility) {
      this.hostility = hostility;
   }

   public void onRespawn(UUID playerId) {
      BotTask task = this.tasks.get(playerId);
      if (task != null) {
         task.onRespawn();
      }
   }

   public void onMatchEnded(ResourceKey<Level> dimension) {
      BotSquadBoard.INSTANCE.clearMatch(dimension);
      BotMatchContext.forgetMatch(dimension);
   }

   @SubscribeEvent
   public void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.START && !this.tasks.isEmpty()) {
         MinecraftServer server = event.getServer();
         this.tasks.values().removeIf(taskx -> isStale(server, taskx));

         for (BotTask task : this.tasks.values()) {
            task.tick(server, this.hostility);
         }
      }
   }

   @SubscribeEvent
   public void onServerStopping(ServerStoppingEvent event) {
      this.despawnAll(event.getServer());
   }

   private static boolean isStale(MinecraftServer server, BotTask task) {
      return task.bot.isRemoved() || server.getPlayerList().getPlayer(task.bot.getUUID()) != task.bot;
   }
}

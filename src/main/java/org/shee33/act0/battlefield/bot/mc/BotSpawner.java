package org.shee33.act0.battlefield.bot.mc;

import com.mojang.authlib.GameProfile;
import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import org.shee33.act0.battlefield.bot.BotNames;

public final class BotSpawner {
   private BotSpawner() {
   }

   @Nullable
   public static BotPlayer spawn(MinecraftServer server, ServerLevel level, String name, double x, double y, double z, float yaw, float pitch) {
      Objects.requireNonNull(server, "server");
      Objects.requireNonNull(level, "level");
      Objects.requireNonNull(name, "name");
      UUID uuid = BotNames.uuidOf(name);
      if (server.getPlayerList().getPlayer(uuid) != null) {
         return null;
      }

      BotPlayer bot = new BotPlayer(server, level, new GameProfile(uuid, name));
      server.getPlayerList().placeNewPlayer(BotConnection.create(), bot);
      bot.teleportTo(level, x, y, z, yaw, pitch);
      bot.setGameMode(GameType.SURVIVAL);
      bot.setHealth(bot.getMaxHealth());
      return bot;
   }

   public static void despawn(MinecraftServer server, BotPlayer bot) {
      Objects.requireNonNull(server, "server");
      Objects.requireNonNull(bot, "bot");
      server.getPlayerList().remove(bot);
   }

   public static boolean isBot(@Nullable ServerPlayer player) {
      return player instanceof BotPlayer;
   }
}

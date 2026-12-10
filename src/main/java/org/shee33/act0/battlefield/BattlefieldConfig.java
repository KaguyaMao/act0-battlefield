package org.shee33.act0.battlefield;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.ConfigValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;

public final class BattlefieldConfig {
   public static final ForgeConfigSpec SPEC;
   public static final IntValue CAPTURE_INTERVAL;
   public static final IntValue HUD_INTERVAL;
   public static final IntValue SQUAD_SIZE;
   public static final IntValue START_COUNTDOWN_TICKS;
   public static final IntValue REDEPLOY_DELAY_TICKS;
   public static final IntValue SPAWN_PROTECTION_TICKS;
   public static final DoubleValue SQUAD_DEPLOY_ENEMY_BLOCK_RADIUS;
   public static final IntValue IFF_SYNC_INTERVAL;
   public static final IntValue BREATH_HEAL_DELAY_TICKS;
   public static final IntValue ESCAPE_BOUNDARY_TICKS;
   public static final IntValue DOWNED_DURATION_TICKS;
   public static final IntValue REVIVE_DURATION_TICKS;
   public static final DoubleValue TICKET_PER_DEATH;
   public static final IntValue MIN_PLAYERS_TO_START;
   public static final IntValue MAX_PLAYERS;
   public static final BooleanValue MINIMAP_NORTH_UP;
   public static final BooleanValue MATCH_RETURN_USE_CUSTOM_COORDS;
   public static final DoubleValue MATCH_RETURN_X;
   public static final DoubleValue MATCH_RETURN_Y;
   public static final DoubleValue MATCH_RETURN_Z;
   public static final DoubleValue MATCH_RETURN_YAW;
   public static final DoubleValue MATCH_RETURN_PITCH;
   public static final BooleanValue FORMATIONS_ENABLED;
   public static final IntValue FORMATION_POOL_SIZE;
   public static final IntValue FORMATION_VOTE_SECONDS;
   public static final IntValue FORMATION_REVEAL_SECONDS;
   public static final IntValue FORMATION_EARLY_FINISH_SECONDS;
   public static final ConfigValue<String> FORMATION_FIRST_SIDE;

   private BattlefieldConfig() {
   }

   static {
      Builder builder = new Builder();
      builder.push("gameplay");
      CAPTURE_INTERVAL = builder.comment("Tick interval between capture progress updates (10 = 0.5s)").defineInRange("captureIntervalTicks", 10, 1, 100);
      SQUAD_SIZE = builder.comment("Maximum players per squad (hard-capped at 4 by SquadManager.MAX_SQUAD_SIZE)").defineInRange("squadSize", 4, 1, 16);
      START_COUNTDOWN_TICKS = builder.comment("Ticks before match starts after begin() (100 = 5 seconds)").defineInRange("startCountdownTicks", 100, 20, 600);
      REDEPLOY_DELAY_TICKS = builder.comment("Ticks before a dead player can redeploy (100 = 5 seconds)").defineInRange("redeployDelayTicks", 100, 0, 600);
      SPAWN_PROTECTION_TICKS = builder.comment("Ticks of spawn protection after deployment (60 = 3 seconds)").defineInRange("spawnProtectionTicks", 60, 0, 600);
      SQUAD_DEPLOY_ENEMY_BLOCK_RADIUS = builder.comment("Block radius to scan for nearby enemies when squad-deploying")
         .defineInRange("squadDeployEnemyBlockRadius", 12.0, 0.0, 256.0);
      BREATH_HEAL_DELAY_TICKS = builder.comment("Ticks after last hurt before breath-healing resumes (100 = 5 seconds)")
         .defineInRange("breathHealDelayTicks", 100, 0, 600);
      ESCAPE_BOUNDARY_TICKS = builder.comment("Ticks without damage before a player is considered 'escaped' from combat (200 = 10 seconds)")
         .defineInRange("escapeBoundaryTicks", 200, 20, 1200);
      DOWNED_DURATION_TICKS = builder.comment("Ticks a player remains downed before bleeding out (300 = 15 seconds)")
         .defineInRange("downedDurationTicks", 300, 20, 1200);
      REVIVE_DURATION_TICKS = builder.comment("Ticks required to revive a downed teammate (60 = 3 seconds)").defineInRange("reviveDurationTicks", 60, 10, 600);
      TICKET_PER_DEATH = builder.comment("Tickets lost per player death (also configurable via ConquestRules)")
         .defineInRange("ticketPerDeath", 1.0, 0.0, 100.0);
      MIN_PLAYERS_TO_START = builder.comment(
            "Default auto-start threshold (combined ALPHA+BRAVO lobby size) for worlds that have not set their own via '/aew1 map minplayers'. Match capacity is a separate setting, see maxPlayers."
         )
         .defineInRange("minPlayersToStart", 8, 2, 64);
      MAX_PLAYERS = builder.comment(
            "Default match capacity (ALPHA+BRAVO combined) for worlds that have not set their own via '/aew1 map maxplayers'. Joining is refused once this many players are in the lobby or match."
         )
         .defineInRange("maxPlayers", 32, 2, 128);
      MINIMAP_NORTH_UP = builder.comment(
            "Minimap orientation. false (default) = rotating map, forward is always up. true = fixed north-up map with a rotating player arrow."
         )
         .define("minimapNorthUp", false);
      builder.pop();
      builder.push("performance");
      IFF_SYNC_INTERVAL = builder.comment(
            "Tick interval for IFF (Identify Friend/Foe) glow updates. Recommendation: 10 ticks (0.5s) provides a good balance of responsiveness and server load when combined with spatial-indexed ray tracing."
         )
         .defineInRange("iffSyncIntervalTicks", 2, 1, 40);
      HUD_INTERVAL = builder.comment("Tick interval for HUD scoreboard broadcast").defineInRange("hudIntervalTicks", 10, 1, 100);
      builder.pop();
      builder.push("matchReturn");
      MATCH_RETURN_USE_CUSTOM_COORDS = builder.comment(
            "Return location after a match ends or when leaving mid-match. true = teleport players to the custom coordinates below in the overworld; false (default) = teleport to the overworld world spawn."
         )
         .define("useCustomCoords", false);
      MATCH_RETURN_X = builder.comment("Custom return X (overworld). Only used when useCustomCoords = true.").defineInRange("returnX", 0.0, -3.0E7, 3.0E7);
      MATCH_RETURN_Y = builder.comment("Custom return Y (overworld). Only used when useCustomCoords = true.").defineInRange("returnY", 64.0, -64.0, 320.0);
      MATCH_RETURN_Z = builder.comment("Custom return Z (overworld). Only used when useCustomCoords = true.").defineInRange("returnZ", 0.0, -3.0E7, 3.0E7);
      MATCH_RETURN_YAW = builder.comment("Custom return yaw (degrees). Only used when useCustomCoords = true.").defineInRange("returnYaw", 0.0, -180.0, 180.0);
      MATCH_RETURN_PITCH = builder.comment("Custom return pitch (degrees). Only used when useCustomCoords = true.")
         .defineInRange("returnPitch", 0.0, -90.0, 90.0);
      builder.pop();
      builder.push("formations");
      FORMATIONS_ENABLED = builder.comment(
            "Formation (编制) selection before each match. Formations are JSON files in config/act0_battlefield/formations/. When disabled, or when no formation fits the map, matches use the map's legacy presets as before."
         )
         .define("enabled", true);
      FORMATION_POOL_SIZE = builder.comment("Formations drawn at random into each match's pool; each side votes among this many cards")
         .defineInRange("poolSize", 6, 1, 12);
      FORMATION_VOTE_SECONDS = builder.comment("Seconds each side has to vote for its formation").defineInRange("voteSeconds", 20, 3, 120);
      FORMATION_REVEAL_SECONDS = builder.comment("Seconds the reveal screen (both formations) stays before the deploy countdown")
         .defineInRange("revealSeconds", 6, 1, 30);
      FORMATION_EARLY_FINISH_SECONDS = builder.comment("Once every player of the voting side has voted, the vote ends after at most this many seconds")
         .defineInRange("earlyFinishSeconds", 3, 1, 30);
      FORMATION_FIRST_SIDE = builder.comment(
            "Which side votes first in Conquest: RANDOM, ALPHA or BRAVO. Breakthrough always lets the attackers (ALPHA) vote first, as in Espetro's AAS."
         )
         .define("conquestFirstSide", "RANDOM", value -> value instanceof String text && (text.equals("RANDOM") || text.equals("ALPHA") || text.equals("BRAVO")));
      builder.pop();
      SPEC = builder.build();
   }
}

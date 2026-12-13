package org.shee33.act0.battlefield.network;

import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class BattlefieldNetwork {
   /** 29: formation flow, formation loadout, vote and customize packets. 30: formation editor packets. */
   private static final String PROTOCOL = "31";
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("act0_battlefield", "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
   );

   private BattlefieldNetwork() {
   }

   public static void register() {
      int id = 0;
      CHANNEL.registerMessage(
         id++, SyncHudPacket.class, SyncHudPacket::encode, SyncHudPacket::decode, SyncHudPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++, ActionPacket.class, ActionPacket::encode, ActionPacket::decode, ActionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         id++,
         SyncBattleHudPacket.class,
         SyncBattleHudPacket::encode,
         SyncBattleHudPacket::decode,
         SyncBattleHudPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         SyncDeployPacket.class,
         SyncDeployPacket::encode,
         SyncDeployPacket::decode,
         SyncDeployPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         DeployActionPacket.class,
         DeployActionPacket::encode,
         DeployActionPacket::decode,
         DeployActionPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         id++, KillFeedPacket.class, KillFeedPacket::encode, KillFeedPacket::decode, KillFeedPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         SyncBattleTabPacket.class,
         SyncBattleTabPacket::encode,
         SyncBattleTabPacket::decode,
         SyncBattleTabPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         SyncBattleResultPacket.class,
         SyncBattleResultPacket::encode,
         SyncBattleResultPacket::decode,
         SyncBattleResultPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         SyncFireLockPacket.class,
         SyncFireLockPacket::encode,
         SyncFireLockPacket::decode,
         SyncFireLockPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         HitFeedbackPacket.class,
         HitFeedbackPacket::encode,
         HitFeedbackPacket::decode,
         HitFeedbackPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++, SpotEnemyPacket.class, SpotEnemyPacket::encode, SpotEnemyPacket::decode, SpotEnemyPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         id++,
         DownedActionPacket.class,
         DownedActionPacket::encode,
         DownedActionPacket::decode,
         DownedActionPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         id++,
         SyncBreakthroughHudPacket.class,
         SyncBreakthroughHudPacket::encode,
         SyncBreakthroughHudPacket::decode,
         SyncBreakthroughHudPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         SyncDeployLoadoutPacket.class,
         SyncDeployLoadoutPacket::encode,
         SyncDeployLoadoutPacket::decode,
         SyncDeployLoadoutPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         DeploySpawnFxPacket.class,
         DeploySpawnFxPacket::encode,
         DeploySpawnFxPacket::decode,
         DeploySpawnFxPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         DownedFeedbackPacket.class,
         DownedFeedbackPacket::encode,
         DownedFeedbackPacket::decode,
         DownedFeedbackPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         CapturePointEventPacket.class,
         CapturePointEventPacket::encode,
         CapturePointEventPacket::decode,
         CapturePointEventPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++, DeployPanPacket.class, DeployPanPacket::encode, DeployPanPacket::decode, DeployPanPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         ReviveHeartbeatPacket.class,
         ReviveHeartbeatPacket::encode,
         ReviveHeartbeatPacket::decode,
         ReviveHeartbeatPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         id++,
         SyncMatchStartFxPacket.class,
         SyncMatchStartFxPacket::encode,
         SyncMatchStartFxPacket::decode,
         SyncMatchStartFxPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         RequestBattlefieldRoomListPacket.class,
         RequestBattlefieldRoomListPacket::encode,
         RequestBattlefieldRoomListPacket::decode,
         RequestBattlefieldRoomListPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         id++,
         SyncBattlefieldRoomListPacket.class,
         SyncBattlefieldRoomListPacket::encode,
         SyncBattlefieldRoomListPacket::decode,
         SyncBattlefieldRoomListPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         OpenBattlefieldBrowserPacket.class,
         OpenBattlefieldBrowserPacket::encode,
         OpenBattlefieldBrowserPacket::decode,
         OpenBattlefieldBrowserPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         DamageDirectionPacket.class,
         DamageDirectionPacket::encode,
         DamageDirectionPacket::decode,
         DamageDirectionPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++, MarkPingPacket.class, MarkPingPacket::encode, MarkPingPacket::decode, MarkPingPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         id++, SyncPingPacket.class, SyncPingPacket::encode, SyncPingPacket::decode, SyncPingPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         SyncDeployablesPacket.class,
         SyncDeployablesPacket::encode,
         SyncDeployablesPacket::decode,
         SyncDeployablesPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         SyncSquadRosterPacket.class,
         SyncSquadRosterPacket::encode,
         SyncSquadRosterPacket::decode,
         SyncSquadRosterPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         SquadActionPacket.class,
         SquadActionPacket::encode,
         SquadActionPacket::decode,
         SquadActionPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         id++,
         RequestLoadoutConfigPacket.class,
         RequestLoadoutConfigPacket::encode,
         RequestLoadoutConfigPacket::decode,
         RequestLoadoutConfigPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         id++,
         SyncLoadoutConfigPacket.class,
         SyncLoadoutConfigPacket::encode,
         SyncLoadoutConfigPacket::decode,
         SyncLoadoutConfigPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         LoadoutSelectClassPacket.class,
         LoadoutSelectClassPacket::encode,
         LoadoutSelectClassPacket::decode,
         LoadoutSelectClassPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         id++,
         LoadoutSelectPresetPacket.class,
         LoadoutSelectPresetPacket::encode,
         LoadoutSelectPresetPacket::decode,
         LoadoutSelectPresetPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         id++,
         SyncVanillaHudPacket.class,
         SyncVanillaHudPacket::encode,
         SyncVanillaHudPacket::decode,
         SyncVanillaHudPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         SyncOutOfBoundsPacket.class,
         SyncOutOfBoundsPacket::encode,
         SyncOutOfBoundsPacket::decode,
         SyncOutOfBoundsPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      // Formation system (protocol 29). Appended so the ids of older packets stay unchanged.
      CHANNEL.registerMessage(
         id++,
         SyncFormationFlowPacket.class,
         SyncFormationFlowPacket::encode,
         SyncFormationFlowPacket::decode,
         SyncFormationFlowPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         SyncFormationLoadoutPacket.class,
         SyncFormationLoadoutPacket::encode,
         SyncFormationLoadoutPacket::decode,
         SyncFormationLoadoutPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         FormationVotePacket.class,
         FormationVotePacket::encode,
         FormationVotePacket::decode,
         FormationVotePacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         id++,
         FormationCustomizePacket.class,
         FormationCustomizePacket::encode,
         FormationCustomizePacket::decode,
         FormationCustomizePacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      // Formation editor (protocol 30).
      CHANNEL.registerMessage(
         id++,
         FormationEditorActionPacket.class,
         FormationEditorActionPacket::encode,
         FormationEditorActionPacket::decode,
         FormationEditorActionPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         id++,
         FormationEditorUploadPacket.class,
         FormationEditorUploadPacket::encode,
         FormationEditorUploadPacket::decode,
         FormationEditorUploadPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         id++,
         FormationEditorDocPacket.class,
         FormationEditorDocPacket::encode,
         FormationEditorDocPacket::decode,
         FormationEditorDocPacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++,
         FormationEditorStatePacket.class,
         FormationEditorStatePacket::encode,
         FormationEditorStatePacket::decode,
         FormationEditorStatePacket::handle,
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         id++, ScoreEventPacket.class, ScoreEventPacket::encode, ScoreEventPacket::decode, ScoreEventPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
   }

   public static void sendFormationEditorState(ServerPlayer player, FormationEditorStateDto state) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new FormationEditorStatePacket(state));
   }

   public static void sendScoreEvent(ServerPlayer player, String label, int points, int total) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScoreEventPacket(label, points, total));
   }

   public static void sendFormationEditorDoc(ServerPlayer player, FormationEditorChunk chunk) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new FormationEditorDocPacket(chunk));
   }

   public static void sendFormationFlow(ServerPlayer player, FormationFlowDto flow) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncFormationFlowPacket(flow));
   }

   public static void sendFormationLoadout(ServerPlayer player, FormationLoadoutDto loadout) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncFormationLoadoutPacket(loadout));
   }

   public static void sendDamageDirection(ServerPlayer player, float bearingRad) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new DamageDirectionPacket(bearingRad));
   }

   public static void sendSquadRoster(ServerPlayer player, SquadRosterDto roster) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncSquadRosterPacket(roster));
   }

   public static void sendDeployables(ServerPlayer player, List<DeployableDto> deployables) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncDeployablesPacket(deployables));
   }

   public static void sendPing(ServerPlayer player, double x, double z) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncPingPacket(x, z));
   }

   public static void sendOutOfBounds(ServerPlayer player, boolean active, int remainingSeconds, int totalSeconds) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncOutOfBoundsPacket(active, remainingSeconds, totalSeconds));
   }

   public static void sendHud(ServerPlayer player, String title, List<String> lines) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncHudPacket(true, title, lines));
   }

   public static void clearHud(ServerPlayer player) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncHudPacket(false, "", List.of()));
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncBattleHudPacket(false, null));
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncBattleTabPacket(false, null));
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncDeployPacket(false, DeployStatusDto.inactive()));
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncDeployablesPacket(List.of()));
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncSquadRosterPacket(SquadRosterDto.empty()));
   }

   public static void sendBattleHud(ServerPlayer player, BattleHudDto hud) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncBattleHudPacket(true, hud));
   }

   public static void sendBreakthroughHud(ServerPlayer player, BreakthroughHudDto hud) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncBreakthroughHudPacket(hud));
   }

   public static void sendVanillaHudMode(ServerPlayer player, boolean vanillaHud, boolean pointZone) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncVanillaHudPacket(vanillaHud, pointZone));
   }

   public static void sendDeployLoadout(ServerPlayer player, DeployLoadoutDto loadout) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncDeployLoadoutPacket(loadout));
   }

   public static void sendLoadoutConfig(ServerPlayer player, LoadoutConfigDto config) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncLoadoutConfigPacket(config));
   }

   public static void clearBreakthroughHud(ServerPlayer player) {
      CHANNEL.send(
         PacketDistributor.PLAYER.with(() -> player),
         new SyncBreakthroughHudPacket(new BreakthroughHudDto(false, 0, 0, 0, 0, List.of(), List.of(), 0, 0, "", 0, 0, "", 0))
      );
   }

   public static void sendDeploy(ServerPlayer player, boolean open, DeployStatusDto status) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncDeployPacket(open, status));
   }

   public static void sendFireLock(ServerPlayer player, boolean locked) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncFireLockPacket(locked));
   }

   public static void sendKillFeed(ServerPlayer player, String killer, String victim, int killerFaction, int victimFaction, String weapon) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new KillFeedPacket(killer, victim, killerFaction, victimFaction, weapon));
   }

   public static void sendHitFeedback(ServerPlayer player, boolean kill) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new HitFeedbackPacket(kill));
   }

   public static void sendDeploySpawnFx(ServerPlayer player, String pointLabel) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new DeploySpawnFxPacket(pointLabel));
   }

   public static void sendMatchStartFx(ServerPlayer player) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncMatchStartFxPacket());
   }

   public static void sendDeployPan(
      ServerPlayer player,
      double startX,
      double startY,
      double startZ,
      float startYaw,
      float startPitch,
      double endX,
      double endY,
      double endZ,
      float endYaw,
      float endPitch,
      int durationTicks
   ) {
      CHANNEL.send(
         PacketDistributor.PLAYER.with(() -> player),
         new DeployPanPacket(startX, startY, startZ, startYaw, startPitch, endX, endY, endZ, endYaw, endPitch, durationTicks)
      );
   }

   public static void sendDownedFeedback(ServerPlayer player) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new DownedFeedbackPacket((byte)0, ""));
   }

   public static void sendRevivedFeedback(ServerPlayer player, String reviverName) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new DownedFeedbackPacket((byte)1, reviverName));
   }

   public static void sendDownedClearedFeedback(ServerPlayer player) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new DownedFeedbackPacket((byte)2, ""));
   }

   public static void sendCapturePointEvent(ServerPlayer player, int pointId, CapturePointEventPacket.Kind kind, int factionCode) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new CapturePointEventPacket(pointId, kind, factionCode));
   }

   public static void sendBattleTab(ServerPlayer player, BattleTabDto tab) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncBattleTabPacket(true, tab));
   }

   public static void sendBattleResult(ServerPlayer player, BattleResultDto result) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncBattleResultPacket(result));
   }

   public static void sendRoomList(ServerPlayer player, List<BattlefieldRoomDto> rooms) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncBattlefieldRoomListPacket(rooms));
   }

   public static void sendOpenBrowser(ServerPlayer player) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenBattlefieldBrowserPacket());
   }
}

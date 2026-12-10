package org.shee33.act0.battlefield.match;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.shee33.act0.battlefield.BattlefieldConfig;
import org.shee33.act0.battlefield.bot.mc.BotSpawner;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.FactionNames;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.data.PlayerFormationStore;
import org.shee33.act0.battlefield.formation.ClassLimits;
import org.shee33.act0.battlefield.formation.FlowStep;
import org.shee33.act0.battlefield.formation.FormationClassDef;
import org.shee33.act0.battlefield.formation.FormationDef;
import org.shee33.act0.battlefield.formation.FormationFlow;
import org.shee33.act0.battlefield.formation.FormationPicks;
import org.shee33.act0.battlefield.formation.FormationPool;
import org.shee33.act0.battlefield.formation.FormationRegistry;
import org.shee33.act0.battlefield.formation.FormationVote;
import org.shee33.act0.battlefield.formation.SlotOption;
import org.shee33.act0.battlefield.formation.SlotPool;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.FormationCardDto;
import org.shee33.act0.battlefield.network.FormationFlowDto;
import org.shee33.act0.battlefield.network.FormationLoadoutDto;

/**
 * Formation state of one running match: the pre-match vote flow, the decided formations, which
 * class every member is in, and the BF4 per-slot picks. Shared by Conquest and Breakthrough.
 *
 * <p>Ownership: the match creates the session in its constructor (via {@link #open}), ticks it
 * from its own tick while {@link #isSelecting()}, reports later flow-line steps with
 * {@link #setStep}, and calls {@link #close()} when it ends. Loadout code looks the session up by
 * arena key ({@link #forArena}); packets by player ({@link #forPlayer}).
 *
 * <p>Thread model: server thread only.
 */
public final class MatchFormationSession {
   /** Arena key → session; a map hosts at most one match at a time. */
   private static final Map<String, MatchFormationSession> BY_ARENA = new LinkedHashMap<>();
   /** Remaining-time broadcasts happen once per second, other updates immediately. */
   private static final int TICKS_PER_SECOND = FormationFlow.TICKS_PER_SECOND;

   private final MinecraftServer server;
   private final String arenaKey;
   private final String modeLabel;
   private final Map<UUID, Faction> factionOf;
   private final ToIntFunction<UUID> squadIdOf;
   private final Supplier<FactionNames> mapNames;
   private final Consumer<ServerPlayer> loadoutChanged;
   private final FormationFlow flow;
   private final long seed;
   private final Map<UUID, String> classOf = new LinkedHashMap<>();
   private FlowStep step;
   private int lastBroadcastSecond = -1;
   private boolean decisionHandled;
   private boolean closed;

   private MatchFormationSession(
      MinecraftServer server,
      String arenaKey,
      String modeLabel,
      Map<UUID, Faction> factionOf,
      ToIntFunction<UUID> squadIdOf,
      Supplier<FactionNames> mapNames,
      Consumer<ServerPlayer> loadoutChanged,
      FormationFlow flow,
      long seed
   ) {
      this.server = server;
      this.arenaKey = arenaKey;
      this.modeLabel = modeLabel;
      this.factionOf = factionOf;
      this.squadIdOf = squadIdOf;
      this.mapNames = mapNames;
      this.loadoutChanged = loadoutChanged;
      this.flow = flow;
      this.seed = seed;
      this.step = FlowStep.of(flow.stage());
   }

   /**
    * Starts formation selection for a match, or returns null when the match should run on the
    * map's legacy presets: formations disabled, none loaded, or none allowed on this map.
    *
    * @param factionOf      the match's live member → side map (read, never written)
    * @param squadIdOf      squad of a member, 0 when none
    * @param loadoutChanged called when a member's effective loadout changed (refresh deploy screen)
    * @param firstSide      side that votes first
    */
   @Nullable
   public static MatchFormationSession open(
      MinecraftServer server,
      @Nullable String arenaKey,
      String modeLabel,
      Map<UUID, Faction> factionOf,
      ToIntFunction<UUID> squadIdOf,
      Supplier<FactionNames> mapNames,
      Consumer<ServerPlayer> loadoutChanged,
      Faction firstSide
   ) {
      FormationRegistry registry = FormationRegistry.get();
      if (arenaKey == null || registry == null || !BattlefieldConfig.FORMATIONS_ENABLED.get()) {
         return null;
      }

      long seed = ThreadLocalRandom.current().nextLong();
      FormationPool pool = FormationPool.create(registry.all(), arenaKey, BattlefieldConfig.FORMATION_POOL_SIZE.get(), seed);
      if (pool.isEmpty()) {
         return null;
      }

      FormationFlow.Timing timing = new FormationFlow.Timing(
         BattlefieldConfig.FORMATION_VOTE_SECONDS.get() * TICKS_PER_SECOND,
         BattlefieldConfig.FORMATION_REVEAL_SECONDS.get() * TICKS_PER_SECOND,
         BattlefieldConfig.FORMATION_EARLY_FINISH_SECONDS.get() * TICKS_PER_SECOND
      );
      // Separate stream for tie-breaks so the pool stays reproducible from the seed alone.
      FormationFlow flow = new FormationFlow(pool, firstSide, timing, new Random(seed * 31L + 17L));
      MatchFormationSession session = new MatchFormationSession(server, arenaKey, modeLabel, factionOf, squadIdOf, mapNames, loadoutChanged, flow, seed);
      MatchFormationSession previous = BY_ARENA.put(arenaKey, session);
      if (previous != null) {
         previous.closed = true;
      }

      return session;
   }

   /** Conquest's configured first side (RANDOM / ALPHA / BRAVO). */
   public static Faction conquestFirstSide() {
      String configured = BattlefieldConfig.FORMATION_FIRST_SIDE.get();
      if ("ALPHA".equals(configured)) {
         return Faction.ALPHA;
      }

      if ("BRAVO".equals(configured)) {
         return Faction.BRAVO;
      }

      return ThreadLocalRandom.current().nextBoolean() ? Faction.ALPHA : Faction.BRAVO;
   }

   /** Server stopped: drop every session without messaging (players are gone). */
   public static void forgetAll() {
      for (MatchFormationSession session : BY_ARENA.values()) {
         session.closed = true;
      }

      BY_ARENA.clear();
   }

   /** Sessions of running matches, for admin commands. */
   public static List<MatchFormationSession> all() {
      return List.copyOf(BY_ARENA.values());
   }

   public String arenaKey() {
      return this.arenaKey;
   }

   @Nullable
   public static MatchFormationSession forArena(@Nullable String arenaKey) {
      return arenaKey == null ? null : BY_ARENA.get(arenaKey);
   }

   @Nullable
   public static MatchFormationSession forPlayer(UUID playerId) {
      for (MatchFormationSession session : BY_ARENA.values()) {
         if (session.factionOf.containsKey(playerId)) {
            return session;
         }
      }

      return null;
   }

   public long seed() {
      return this.seed;
   }

   public boolean isSelecting() {
      return !this.flow.isDone();
   }

   public FormationFlow flow() {
      return this.flow;
   }

   @Nullable
   public FormationDef formationOf(@Nullable Faction side) {
      return side == null ? null : this.flow.decision(side);
   }

   /** Name a side is shown under: its formation's short name once decided, else the map's name. */
   public String sideName(Faction side) {
      FormationDef def = this.formationOf(side);
      return def != null ? def.shortName() : this.mapNames.get().name(side);
   }

   // ---- flow ----------------------------------------------------------------------------

   /**
    * Advances the vote flow by one tick and keeps clients in sync.
    *
    * @return true exactly once: on the tick the flow finished (deploy countdown should start)
    */
   public boolean tick() {
      if (this.closed || this.decisionHandled) {
         return false;
      }

      this.checkEveryoneVoted();
      boolean stageChanged = this.flow.tick();
      if (stageChanged) {
         this.step = FlowStep.of(this.flow.stage());
         this.announceStage();
      }

      int second = this.flow.remainingSeconds();
      if (stageChanged || second != this.lastBroadcastSecond) {
         this.lastBroadcastSecond = second;
         this.broadcastFlow();
      }

      if (this.flow.isDone()) {
         this.decisionHandled = true;
         this.onDecided();
         return true;
      }

      return false;
   }

   /** Admin skip: end the current stage now. */
   public void skipStage() {
      if (!this.flow.isDone()) {
         this.flow.skipStage();
         this.step = FlowStep.of(this.flow.stage());
         this.announceStage();
         this.broadcastFlow();
      }
   }

   /** The match reports later steps (deploy countdown, battle, result) for the flow line. */
   public void setStep(FlowStep next) {
      if (this.step != next && this.flow.isDone()) {
         this.step = next;
         this.broadcastFlow();
      }
   }

   public void handleVote(ServerPlayer player, String formationId) {
      Faction side = this.factionOf.get(player.getUUID());
      if (side == null) {
         return;
      }

      String refusal = this.flow.vote(player.getUUID(), side, formationId);
      if (refusal != null) {
         player.sendSystemMessage(Component.literal("§c" + refusal));
         return;
      }

      this.broadcastFlow();
   }

   private void checkEveryoneVoted() {
      Faction voting = this.flow.votingSide();
      if (voting == null) {
         return;
      }

      FormationVote ballots = this.flow.votesOf(voting);
      for (UUID id : this.factionOf.keySet()) {
         if (this.factionOf.get(id) != voting) {
            continue;
         }

         ServerPlayer player = this.player(id);
         boolean eligible = player != null && !BotSpawner.isBot(player);
         if (eligible && !ballots.hasVoted(id)) {
            return;
         }
      }

      // Every human of the side voted (or the side is bots only): no reason to wait.
      this.flow.everyoneVoted();
   }

   private void announceStage() {
      Faction voting = this.flow.votingSide();
      if (voting != null) {
         for (ServerPlayer player : this.members()) {
            boolean mine = this.factionOf.get(player.getUUID()) == voting;
            String text = mine ? "§6轮到本方选择编制！在卡片上投票。" : "§7等待对方选择编制…";
            player.sendSystemMessage(Component.literal(text));
         }
      }
   }

   private void onDecided() {
      this.step = FlowStep.DEPLOY;
      for (UUID id : new ArrayList<>(this.factionOf.keySet())) {
         this.classDefOf(id);
      }

      for (ServerPlayer player : this.members()) {
         Faction side = this.factionOf.get(player.getUUID());
         FormationDef mine = this.formationOf(side);
         if (mine != null) {
            player.sendSystemMessage(Component.literal("§6本方编制：§f" + mine.name() + " §7（部署界面左侧选择兵种，按 C 自定义配装）"));
         } else {
            player.sendSystemMessage(Component.literal("§7本方没有可用编制，沿用地图默认配装。"));
         }
      }

      this.broadcastFlow();
      this.broadcastLoadouts(null);
   }

   // ---- membership ----------------------------------------------------------------------

   /** A member joined after the session started (latecomer or reconnect). */
   public void onMemberJoined(ServerPlayer player) {
      if (this.closed) {
         return;
      }

      BattlefieldNetwork.sendFormationFlow(player, this.flowDtoFor(player));
      if (this.flow.isDone()) {
         this.classDefOf(player.getUUID());
         this.pushLoadout(player);
         this.broadcastLoadouts(player.getUUID());
      }
   }

   public void onMemberLeft(UUID playerId) {
      this.flow.retract(playerId);
      if (this.classOf.remove(playerId) != null) {
         this.broadcastLoadouts(playerId);
      }
   }

   /** Ends the session: clients drop formation screens; loadout lookups fall back to legacy. */
   public void close() {
      if (this.closed) {
         return;
      }

      this.closed = true;
      BY_ARENA.remove(this.arenaKey, this);
      for (ServerPlayer player : this.members()) {
         BattlefieldNetwork.sendFormationFlow(player, FormationFlowDto.inactive());
         BattlefieldNetwork.sendFormationLoadout(player, FormationLoadoutDto.inactive());
      }
   }

   /** Closes and also tells an ex-member who already left the member map. */
   public void clearClient(ServerPlayer player) {
      BattlefieldNetwork.sendFormationFlow(player, FormationFlowDto.inactive());
      BattlefieldNetwork.sendFormationLoadout(player, FormationLoadoutDto.inactive());
   }

   // ---- classes and picks ---------------------------------------------------------------

   /**
    * The member's class, assigning one when missing or no longer valid: the saved preference
    * (bots: a seeded random class) if it has room, else the first class with room.
    */
   @Nullable
   public FormationClassDef classDefOf(UUID playerId) {
      Faction side = this.factionOf.get(playerId);
      FormationDef formation = this.formationOf(side);
      if (formation == null) {
         return null;
      }

      FormationClassDef current = formation.classDef(this.classOf.get(playerId));
      if (current != null) {
         return current;
      }

      String preferred = this.preferredClass(playerId, formation);
      FormationClassDef assigned = ClassLimits.assign(formation, preferred, def -> this.availability(playerId, side, def));
      if (assigned != null) {
         this.classOf.put(playerId, assigned.id());
      }

      return assigned;
   }

   private String preferredClass(UUID playerId, FormationDef formation) {
      ServerPlayer player = this.player(playerId);
      if (player != null && BotSpawner.isBot(player)) {
         Random random = new Random(playerId.getMostSignificantBits() ^ this.seed);
         return formation.classes().get(random.nextInt(formation.classes().size())).id();
      }

      return PlayerFormationStore.get(this.server).picks(playerId, formation.id()).selectedClassId();
   }

   /** Caps for one class from the viewpoint of one member (the member is not counted). */
   public ClassLimits.Availability availability(UUID playerId, Faction side, FormationClassDef def) {
      int squadId = this.squadIdOf.applyAsInt(playerId);
      int sideCount = 0;
      int squadCount = 0;
      for (Map.Entry<UUID, String> entry : this.classOf.entrySet()) {
         UUID other = entry.getKey();
         if (other.equals(playerId) || !def.id().equals(entry.getValue()) || this.factionOf.get(other) != side) {
            continue;
         }

         sideCount++;
         if (squadId > 0 && this.squadIdOf.applyAsInt(other) == squadId) {
            squadCount++;
         }
      }

      return ClassLimits.check(def, sideCount, squadCount, squadId > 0);
   }

   /**
    * Switches a member's class (deploy screen only; the match checks that).
    *
    * @return false when the class does not exist in the member's formation or is full
    */
   public boolean selectClass(ServerPlayer player, String classId) {
      UUID id = player.getUUID();
      Faction side = this.factionOf.get(id);
      FormationDef formation = this.formationOf(side);
      FormationClassDef def = formation == null ? null : formation.classDef(classId);
      if (def == null) {
         return false;
      }

      ClassLimits.Availability availability = this.availability(id, side, def);
      if (!availability.selectable()) {
         player.sendSystemMessage(Component.literal("§c无法选择 " + def.name() + "：" + availability.reason()));
         this.pushLoadout(player);
         return false;
      }

      this.classOf.put(id, def.id());
      PlayerFormationStore store = PlayerFormationStore.get(this.server);
      store.put(id, formation.id(), store.picks(id, formation.id()).withSelectedClass(def.id()));
      this.pushLoadout(player);
      this.broadcastLoadouts(id);
      return true;
   }

   public void handlePick(ServerPlayer player, String classId, String slotId, String optionId) {
      UUID id = player.getUUID();
      FormationDef formation = this.formationOf(this.factionOf.get(id));
      FormationClassDef def = formation == null ? null : formation.classDef(classId);
      LoadoutSlot slot = LoadoutSlot.byId(slotId);
      if (def == null || slot == null || !FormationPicks.isValidPick(def, slot, optionId)) {
         this.pushLoadout(player);
         return;
      }

      PlayerFormationStore store = PlayerFormationStore.get(this.server);
      store.put(id, formation.id(), store.picks(id, formation.id()).withPick(def.id(), slot, optionId));
      this.pushLoadout(player);
      this.loadoutChanged.accept(player);
   }

   public void handleReset(ServerPlayer player, String classId) {
      UUID id = player.getUUID();
      FormationDef formation = this.formationOf(this.factionOf.get(id));
      if (formation == null || formation.classDef(classId) == null) {
         return;
      }

      PlayerFormationStore store = PlayerFormationStore.get(this.server);
      store.put(id, formation.id(), store.picks(id, formation.id()).withoutClassPicks(classId));
      this.pushLoadout(player);
      this.loadoutChanged.accept(player);
   }

   /** A member's deployable loadout, or null when their side has no formation. */
   @Nullable
   public Resolved resolvedFor(ServerPlayer player) {
      UUID id = player.getUUID();
      FormationDef formation = this.formationOf(this.factionOf.get(id));
      FormationClassDef def = this.classDefOf(id);
      if (formation == null || def == null) {
         return null;
      }

      Map<LoadoutSlot, String> picks;
      if (BotSpawner.isBot(player)) {
         picks = this.botPicks(id, def);
      } else {
         picks = PlayerFormationStore.get(this.server).picks(id, formation.id()).picksOf(def.id());
      }

      return new Resolved(formation, def, FormationPicks.resolve(def, picks));
   }

   /** Bots carry a seeded random option per slot, so a bot squad is not a row of clones. */
   private Map<LoadoutSlot, String> botPicks(UUID botId, FormationClassDef def) {
      Map<LoadoutSlot, String> picks = new EnumMap<>(LoadoutSlot.class);
      Random random = new Random(botId.getLeastSignificantBits() ^ this.seed);
      for (Map.Entry<LoadoutSlot, SlotPool> entry : def.slots().entrySet()) {
         List<SlotOption> options = entry.getValue().options();
         if (!options.isEmpty()) {
            picks.put(entry.getKey(), options.get(random.nextInt(options.size())).id());
         }
      }

      return picks;
   }

   /**
    * @param slots slot → option the member receives (absent = empty slot)
    */
   public record Resolved(FormationDef formation, FormationClassDef classDef, Map<LoadoutSlot, SlotOption> slots) {
   }

   // ---- client sync ---------------------------------------------------------------------

   public void broadcastFlow() {
      for (ServerPlayer player : this.members()) {
         BattlefieldNetwork.sendFormationFlow(player, this.flowDtoFor(player));
      }
   }

   /** Sends refreshed head-counts to everyone except {@code skip} (who already got theirs). */
   private void broadcastLoadouts(@Nullable UUID skip) {
      if (!this.flow.isDone()) {
         return;
      }

      for (ServerPlayer player : this.members()) {
         if (!player.getUUID().equals(skip) && !BotSpawner.isBot(player)) {
            this.pushLoadout(player);
         }
      }
   }

   public void pushLoadout(ServerPlayer player) {
      BattlefieldNetwork.sendFormationLoadout(player, this.loadoutDtoFor(player));
   }

   FormationFlowDto flowDtoFor(ServerPlayer viewer) {
      Faction mySide = this.factionOf.get(viewer.getUUID());
      Faction voting = this.flow.votingSide();
      List<FormationCardDto> cards = new ArrayList<>();
      List<Integer> counts = new ArrayList<>();
      String myVote = "";
      int voted = 0;
      int total = 0;
      if (voting != null && voting == mySide) {
         List<FormationDef> candidates = this.flow.candidatesFor(voting);
         List<String> ids = new ArrayList<>();
         for (FormationDef def : candidates) {
            cards.add(FormationCardDto.of(def));
            ids.add(def.id());
         }

         FormationVote ballots = this.flow.votesOf(voting);
         counts.addAll(ballots.counts(ids).values());
         String vote = ballots.voteOf(viewer.getUUID());
         myVote = vote == null ? "" : vote;
         for (UUID id : this.factionOf.keySet()) {
            ServerPlayer member = this.player(id);
            if (this.factionOf.get(id) == voting && member != null && !BotSpawner.isBot(member)) {
               total++;
               if (ballots.hasVoted(id)) {
                  voted++;
               }
            }
         }
      }

      boolean revealAll = this.flow.stage() == FormationFlow.Stage.REVEAL || this.flow.isDone();
      FormationCardDto alpha = this.visibleDecision(Faction.ALPHA, mySide, revealAll);
      FormationCardDto bravo = this.visibleDecision(Faction.BRAVO, mySide, revealAll);
      return new FormationFlowDto(
         !this.closed,
         this.flow.stage().ordinal(),
         this.step.ordinal(),
         this.modeLabel,
         mySide == null ? "" : mySide.name(),
         this.flow.firstSide().name(),
         voting == null ? "" : voting.name(),
         this.flow.remainingTicks(),
         this.flow.stageDurationTicks(),
         revealAll ? this.sideName(Faction.ALPHA) : this.mapNames.get().name(Faction.ALPHA),
         revealAll ? this.sideName(Faction.BRAVO) : this.mapNames.get().name(Faction.BRAVO),
         cards,
         counts,
         myVote,
         voted,
         total,
         alpha,
         bravo
      );
   }

   @Nullable
   private FormationCardDto visibleDecision(Faction side, @Nullable Faction viewerSide, boolean revealAll) {
      FormationDef def = this.flow.decision(side);
      if (def == null || !revealAll && side != viewerSide) {
         return null;
      }

      return FormationCardDto.of(def);
   }

   FormationLoadoutDto loadoutDtoFor(ServerPlayer viewer) {
      UUID id = viewer.getUUID();
      Faction side = this.factionOf.get(id);
      FormationDef formation = this.formationOf(side);
      FormationClassDef current = this.classDefOf(id);
      if (formation == null || current == null) {
         return FormationLoadoutDto.inactive();
      }

      FormationPicks picks = PlayerFormationStore.get(this.server).picks(id, formation.id());
      List<FormationLoadoutDto.ClassView> classes = new ArrayList<>();
      for (FormationClassDef def : formation.classes()) {
         ClassLimits.Availability availability = this.availability(id, side, def);
         boolean mine = def == current;
         // Counts shown include the viewer when they are in this class.
         int sideCount = availability.sideCount() + (mine ? 1 : 0);
         int squadCount = availability.squadCount() + (mine && this.squadIdOf.applyAsInt(id) > 0 ? 1 : 0);
         classes.add(new FormationLoadoutDto.ClassView(
            def.id(),
            def.name(),
            def.description(),
            def.role().id(),
            def.effectiveIcon(),
            def.maxPlayers(),
            def.maxPerSquad(),
            sideCount,
            squadCount,
            mine || availability.selectable(),
            mine ? "" : availability.reason(),
            armorIds(def.armor()),
            this.slotViews(def, picks.picksOf(def.id()))
         ));
      }

      return new FormationLoadoutDto(true, formation.id(), formation.name(), formation.color(), current.id(), classes);
   }

   private List<FormationLoadoutDto.SlotView> slotViews(FormationClassDef def, Map<LoadoutSlot, String> picks) {
      Map<LoadoutSlot, SlotOption> resolved = FormationPicks.resolve(def, picks);
      List<FormationLoadoutDto.SlotView> slots = new ArrayList<>();
      for (LoadoutSlot slot : LoadoutPresetDef.PRESET_SLOTS) {
         SlotPool pool = def.pool(slot);
         if (pool.isEmpty()) {
            continue;
         }

         List<FormationLoadoutDto.OptionView> options = new ArrayList<>();
         for (SlotOption option : pool.options()) {
            String nbt = option.nbt() == null ? "" : option.nbt();
            options.add(new FormationLoadoutDto.OptionView(option.id(), option.itemId(), option.label(), option.ammo(), option.count(), nbt));
         }

         SlotOption picked = resolved.get(slot);
         slots.add(new FormationLoadoutDto.SlotView(slot.id(), pool.optional(), picked == null ? "" : picked.id(), options));
      }

      return slots;
   }

   private static List<String> armorIds(LoadoutPresetDef.ArmorSet armor) {
      return List.of(nz(armor.helmet()), nz(armor.chest()), nz(armor.legs()), nz(armor.boots()));
   }

   private static String nz(@Nullable String value) {
      return value == null ? "" : value;
   }

   private List<ServerPlayer> members() {
      List<ServerPlayer> out = new ArrayList<>();
      for (UUID id : this.factionOf.keySet()) {
         ServerPlayer player = this.player(id);
         if (player != null) {
            out.add(player);
         }
      }

      return out;
   }

   @Nullable
   private ServerPlayer player(UUID id) {
      return this.server.getPlayerList().getPlayer(id);
   }
}

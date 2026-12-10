package org.shee33.act0.battlefield.data;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.formation.FormationPicks;

/**
 * Persists every player's formation choices (preferred class and per-slot picks), keyed
 * player → formation id. Lives in the overworld data storage next to {@link PlayerLoadoutStore},
 * so picks survive restarts and apply on every map that fields the same formation.
 *
 * <p>Option ids are stored as-is; {@link FormationPicks#resolve} discards those a later
 * formation edit removed, so stale entries are harmless.
 */
public final class PlayerFormationStore extends SavedData {
   public static final String NAME = "act0_battlefield_formation_picks";
   private static final String KEY_PLAYERS = "players";
   private static final String KEY_UUID = "uuid";
   private static final String KEY_FORMATIONS = "formations";
   private static final String KEY_CLASS = "class";
   private static final String KEY_PICKS = "picks";

   private final Map<UUID, Map<String, FormationPicks>> byPlayer = new LinkedHashMap<>();

   public static PlayerFormationStore get(MinecraftServer server) {
      return server.overworld().getDataStorage().computeIfAbsent(PlayerFormationStore::load, PlayerFormationStore::new, NAME);
   }

   public FormationPicks picks(@Nullable UUID playerId, @Nullable String formationId) {
      if (playerId == null || formationId == null) {
         return FormationPicks.NONE;
      }

      Map<String, FormationPicks> formations = this.byPlayer.get(playerId);
      if (formations == null) {
         return FormationPicks.NONE;
      }

      FormationPicks picks = formations.get(formationId);
      return picks == null ? FormationPicks.NONE : picks;
   }

   public void put(UUID playerId, String formationId, FormationPicks picks) {
      if (playerId == null || formationId == null || picks == null) {
         return;
      }

      if (picks.isEmpty()) {
         Map<String, FormationPicks> formations = this.byPlayer.get(playerId);
         if (formations != null && formations.remove(formationId) != null) {
            if (formations.isEmpty()) {
               this.byPlayer.remove(playerId);
            }

            this.setDirty();
         }

         return;
      }

      this.byPlayer.computeIfAbsent(playerId, ignored -> new LinkedHashMap<>()).put(formationId, picks);
      this.setDirty();
   }

   @Override
   public CompoundTag save(CompoundTag tag) {
      ListTag players = new ListTag();
      for (Map.Entry<UUID, Map<String, FormationPicks>> player : this.byPlayer.entrySet()) {
         CompoundTag formations = new CompoundTag();
         for (Map.Entry<String, FormationPicks> formation : player.getValue().entrySet()) {
            formations.put(formation.getKey(), savePicks(formation.getValue()));
         }

         CompoundTag entry = new CompoundTag();
         entry.putUUID(KEY_UUID, player.getKey());
         entry.put(KEY_FORMATIONS, formations);
         players.add(entry);
      }

      tag.put(KEY_PLAYERS, players);
      return tag;
   }

   public static PlayerFormationStore load(CompoundTag tag) {
      PlayerFormationStore store = new PlayerFormationStore();
      ListTag players = tag.getList(KEY_PLAYERS, Tag.TAG_COMPOUND);
      for (int i = 0; i < players.size(); i++) {
         CompoundTag entry = players.getCompound(i);
         if (!entry.hasUUID(KEY_UUID)) {
            continue;
         }

         CompoundTag formations = entry.getCompound(KEY_FORMATIONS);
         Map<String, FormationPicks> byFormation = new LinkedHashMap<>();
         for (String formationId : formations.getAllKeys()) {
            FormationPicks picks = loadPicks(formations.getCompound(formationId));
            if (!picks.isEmpty()) {
               byFormation.put(formationId, picks);
            }
         }

         if (!byFormation.isEmpty()) {
            store.byPlayer.put(entry.getUUID(KEY_UUID), byFormation);
         }
      }

      return store;
   }

   private static CompoundTag savePicks(FormationPicks picks) {
      CompoundTag classes = new CompoundTag();
      for (Map.Entry<String, Map<LoadoutSlot, String>> classEntry : picks.slotPicks().entrySet()) {
         CompoundTag slots = new CompoundTag();
         for (Map.Entry<LoadoutSlot, String> slotEntry : classEntry.getValue().entrySet()) {
            slots.putString(slotEntry.getKey().id(), slotEntry.getValue());
         }

         classes.put(classEntry.getKey(), slots);
      }

      CompoundTag tag = new CompoundTag();
      tag.putString(KEY_CLASS, picks.selectedClassId());
      tag.put(KEY_PICKS, classes);
      return tag;
   }

   private static FormationPicks loadPicks(CompoundTag tag) {
      Map<String, Map<LoadoutSlot, String>> byClass = new LinkedHashMap<>();
      CompoundTag classes = tag.getCompound(KEY_PICKS);
      for (String classId : classes.getAllKeys()) {
         CompoundTag slots = classes.getCompound(classId);
         Map<LoadoutSlot, String> picks = new EnumMap<>(LoadoutSlot.class);
         for (String slotId : slots.getAllKeys()) {
            LoadoutSlot slot = LoadoutSlot.byId(slotId);
            String optionId = slots.getString(slotId);
            if (slot != null && !optionId.isBlank()) {
               picks.put(slot, optionId);
            }
         }

         byClass.put(classId, picks);
      }

      return new FormationPicks(tag.getString(KEY_CLASS), byClass);
   }
}

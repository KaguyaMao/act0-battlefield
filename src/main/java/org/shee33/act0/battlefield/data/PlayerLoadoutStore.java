package org.shee33.act0.battlefield.data;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.SoldierClass;

public final class PlayerLoadoutStore extends SavedData {
   public static final String NAME = "act0_aew1_player_loadouts";
   private static final String KEY_PLAYERS = "players";
   private static final String KEY_UUID = "uuid";
   private static final String KEY_MAPS = "maps";
   private static final String KEY_CLASS = "class";
   private static final String KEY_PICKS = "picks";
   private final Map<UUID, Map<String, PlayerLoadoutStore.PlayerMapSelection>> byPlayer = new LinkedHashMap<>();

   public static PlayerLoadoutStore get(MinecraftServer server) {
      return (PlayerLoadoutStore)server.m_129783_().m_8895_().m_164861_(PlayerLoadoutStore::load, PlayerLoadoutStore::new, "act0_aew1_player_loadouts");
   }

   public PlayerLoadoutStore.PlayerMapSelection selection(UUID playerId, @Nullable String mapName) {
      String key = normalize(mapName);
      if (playerId != null && key != null) {
         Map<String, PlayerLoadoutStore.PlayerMapSelection> maps = this.byPlayer.get(playerId);
         if (maps == null) {
            return PlayerLoadoutStore.PlayerMapSelection.EMPTY;
         }

         PlayerLoadoutStore.PlayerMapSelection s = maps.get(key);
         return s != null ? s : PlayerLoadoutStore.PlayerMapSelection.EMPTY;
      } else {
         return PlayerLoadoutStore.PlayerMapSelection.EMPTY;
      }
   }

   public SoldierClass selectedClass(UUID playerId, @Nullable String mapName) {
      return this.selection(playerId, mapName).selected();
   }

   @Nullable
   public String selectedPresetId(UUID playerId, @Nullable String mapName, Faction faction, SoldierClass soldierClass) {
      return faction != null && soldierClass != null ? this.selection(playerId, mapName).presetId(faction, soldierClass) : null;
   }

   public PlayerLoadoutStore.PlayerMapSelection setSelectedClass(UUID playerId, String mapName, SoldierClass soldierClass) {
      String key = normalize(mapName);
      if (playerId != null && key != null && soldierClass != null) {
         PlayerLoadoutStore.PlayerMapSelection next = this.selection(playerId, key).withSelected(soldierClass);
         this.put(playerId, key, next);
         return next;
      } else {
         return PlayerLoadoutStore.PlayerMapSelection.EMPTY;
      }
   }

   public PlayerLoadoutStore.PlayerMapSelection setPresetSelection(
      UUID playerId, String mapName, Faction faction, SoldierClass soldierClass, @Nullable String presetId
   ) {
      String key = normalize(mapName);
      if (playerId != null && key != null && faction != null && soldierClass != null) {
         PlayerLoadoutStore.PlayerMapSelection next = this.selection(playerId, key).withPreset(faction, soldierClass, presetId);
         this.put(playerId, key, next);
         return next;
      } else {
         return PlayerLoadoutStore.PlayerMapSelection.EMPTY;
      }
   }

   public void put(UUID playerId, String mapName, PlayerLoadoutStore.PlayerMapSelection selection) {
      String key = normalize(mapName);
      if (playerId != null && key != null && selection != null) {
         if (selection.isEmpty()) {
            Map<String, PlayerLoadoutStore.PlayerMapSelection> maps = this.byPlayer.get(playerId);
            if (maps != null && maps.remove(key) != null) {
               if (maps.isEmpty()) {
                  this.byPlayer.remove(playerId);
               }

               this.m_77762_();
            }
         } else {
            this.byPlayer.computeIfAbsent(playerId, k -> new LinkedHashMap<>()).put(key, selection);
            this.m_77762_();
         }
      }
   }

   @Nullable
   private static String normalize(@Nullable String mapName) {
      if (mapName == null) {
         return null;
      }

      String trimmed = mapName.trim();
      return trimmed.isEmpty() ? null : trimmed;
   }

   public CompoundTag m_7176_(CompoundTag tag) {
      ListTag players = new ListTag();

      for (Entry<UUID, Map<String, PlayerLoadoutStore.PlayerMapSelection>> e : this.byPlayer.entrySet()) {
         CompoundTag entry = new CompoundTag();
         entry.m_128362_("uuid", e.getKey());
         CompoundTag maps = new CompoundTag();

         for (Entry<String, PlayerLoadoutStore.PlayerMapSelection> m : e.getValue().entrySet()) {
            if (!m.getValue().isEmpty()) {
               maps.m_128365_(m.getKey(), saveSelection(m.getValue()));
            }
         }

         if (!maps.m_128456_()) {
            entry.m_128365_("maps", maps);
            players.add(entry);
         }
      }

      tag.m_128365_("players", players);
      return tag;
   }

   public static PlayerLoadoutStore load(CompoundTag tag) {
      PlayerLoadoutStore store = new PlayerLoadoutStore();
      ListTag players = tag.m_128437_("players", 10);

      for (int i = 0; i < players.size(); i++) {
         CompoundTag entry = players.m_128728_(i);
         if (entry.m_128403_("uuid")) {
            UUID id = entry.m_128342_("uuid");
            CompoundTag maps = entry.m_128469_("maps");
            Map<String, PlayerLoadoutStore.PlayerMapSelection> byName = new LinkedHashMap<>();

            for (String name : maps.m_128431_()) {
               PlayerLoadoutStore.PlayerMapSelection s = loadSelection(maps.m_128469_(name));
               if (!s.isEmpty()) {
                  byName.put(name, s);
               }
            }

            if (!byName.isEmpty()) {
               store.byPlayer.put(id, byName);
            }
         }
      }

      return store;
   }

   private static CompoundTag saveSelection(PlayerLoadoutStore.PlayerMapSelection s) {
      CompoundTag t = new CompoundTag();
      t.m_128359_("class", s.selected().id());
      CompoundTag picks = new CompoundTag();

      for (Entry<String, String> e : s.presets().entrySet()) {
         if (e.getValue() != null) {
            picks.m_128359_(e.getKey(), e.getValue());
         }
      }

      t.m_128365_("picks", picks);
      return t;
   }

   private static PlayerLoadoutStore.PlayerMapSelection loadSelection(CompoundTag t) {
      SoldierClass selected = SoldierClass.byIdOrDefault(t.m_128461_("class"));
      Map<String, String> picks = new LinkedHashMap<>();
      CompoundTag picksTag = t.m_128469_("picks");

      for (String key : picksTag.m_128431_()) {
         String presetId = picksTag.m_128461_(key);
         if (validPickKey(key) && !presetId.isBlank()) {
            picks.put(key, presetId);
         }
      }

      return new PlayerLoadoutStore.PlayerMapSelection(selected, picks);
   }

   private static boolean validPickKey(String key) {
      int i = key.indexOf(35);
      if (i > 0 && i != key.length() - 1) {
         try {
            Faction.valueOf(key.substring(0, i).toUpperCase(Locale.ROOT));
         } catch (IllegalArgumentException e) {
            return false;
         }

         return SoldierClass.byId(key.substring(i + 1)) != null;
      } else {
         return false;
      }
   }

   public record PlayerMapSelection(SoldierClass selected, Map<String, String> presets) {
      public static final PlayerLoadoutStore.PlayerMapSelection EMPTY = new PlayerLoadoutStore.PlayerMapSelection(SoldierClass.DEFAULT, Map.of());

      public PlayerMapSelection(SoldierClass selected, Map<String, String> presets) {
         Map<String, String> copy = new LinkedHashMap<>();
         if (presets != null) {
            for (Entry<String, String> e : presets.entrySet()) {
               if (e.getKey() != null && e.getValue() != null && !e.getValue().isBlank()) {
                  copy.put(e.getKey(), e.getValue());
               }
            }
         }

         presets = Collections.unmodifiableMap(copy);
         this.selected = selected;
         this.presets = presets;
      }

      private static String pickKey(Faction faction, SoldierClass soldierClass) {
         return faction.name() + "#" + soldierClass.id();
      }

      @Nullable
      public String presetId(Faction faction, SoldierClass soldierClass) {
         return faction != null && soldierClass != null ? this.presets.get(pickKey(faction, soldierClass)) : null;
      }

      public PlayerLoadoutStore.PlayerMapSelection withSelected(SoldierClass soldierClass) {
         return soldierClass == this.selected ? this : new PlayerLoadoutStore.PlayerMapSelection(soldierClass, this.presets);
      }

      public PlayerLoadoutStore.PlayerMapSelection withPreset(Faction faction, SoldierClass soldierClass, @Nullable String presetId) {
         Map<String, String> next = new LinkedHashMap<>(this.presets);
         String key = pickKey(faction, soldierClass);
         if (presetId != null && !presetId.isBlank()) {
            next.put(key, presetId);
         } else {
            next.remove(key);
         }

         return new PlayerLoadoutStore.PlayerMapSelection(this.selected, next);
      }

      public boolean isEmpty() {
         return this.selected == SoldierClass.DEFAULT && this.presets.isEmpty();
      }
   }
}

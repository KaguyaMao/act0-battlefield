package org.shee33.act0.battlefield.formation;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.annotation.Nullable;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;

/**
 * Turns one map side's legacy presets (地图×阵营×兵种 whole loadouts made with {@code /aew1 loadout})
 * into a formation, so existing servers keep their weapons after switching to formations.
 *
 * <p>Mapping: each of the four legacy classes with at least one preset becomes a formation class
 * with the same role. For every slot, the distinct items across that class's presets become the
 * slot pool (first preset's item = default). A slot some preset leaves empty becomes optional.
 * Armour comes from the first preset that has any. This loses the "whole preset" grouping on
 * purpose: per-slot choice is the BF4 model the user chose.
 */
public final class LegacyPresetMigration {
   private LegacyPresetMigration() {
   }

   /**
    * @param formationId id for the new formation file
    * @param sideName    the map's faction name for this side (becomes the formation name)
    * @param side        the side the presets belong to (recorded as the formation's only side)
    * @param arenaKey    map the presets came from (the formation is limited to it); null = any map
    * @param presets     legacy presets of this side per class, in list order
    * @return the formation, or null when the side has no presets at all
    */
   @Nullable
   public static FormationDef migrate(
      String formationId, String sideName, Faction side, @Nullable String arenaKey, Map<SoldierClass, List<LoadoutPresetDef>> presets
   ) {
      List<FormationClassDef> classes = new ArrayList<>();
      for (SoldierClass soldierClass : SoldierClass.values()) {
         List<LoadoutPresetDef> list = presets.getOrDefault(soldierClass, List.of());
         if (list.isEmpty()) {
            continue;
         }

         classes.add(migrateClass(soldierClass, list));
      }

      if (classes.isEmpty()) {
         return null;
      }

      String name = FormationDef.cut(sideName, FormationDef.MAX_NAME_LENGTH);
      int color = side == Faction.ALPHA ? 0x5B8BD9 : 0xD94A4A;
      String factionId = "LEGACY_" + formationId.toUpperCase(Locale.ROOT);
      String description = "由地图旧配装预设迁移生成";
      Set<String> maps = arenaKey == null || arenaKey.isBlank() ? Set.of() : Set.of(arenaKey);
      return new FormationDef(formationId, name, "", description, factionId, color, "", "", maps, Set.of(side), classes);
   }

   private static FormationClassDef migrateClass(SoldierClass soldierClass, List<LoadoutPresetDef> presets) {
      Map<LoadoutSlot, SlotPool> slots = new EnumMap<>(LoadoutSlot.class);
      for (LoadoutSlot slot : LoadoutPresetDef.PRESET_SLOTS) {
         List<SlotOption> options = new ArrayList<>();
         boolean someoneEmpty = false;
         for (LoadoutPresetDef preset : presets) {
            String itemId = preset.slot(slot);
            if (itemId == null || itemId.isBlank()) {
               someoneEmpty = true;
               continue;
            }

            if (containsSame(options, itemId, preset.gunNbtOf(slot))) {
               continue;
            }

            String id = FormationJson.deriveOptionId(itemId, options);
            String label = preset.slotNameOf(slot);
            int ammo = LoadoutPresetDef.isWeaponSlot(slot) ? preset.ammoOf(slot) : 0;
            options.add(new SlotOption(id, itemId, label == null ? "" : label, ammo, 1, preset.gunNbtOf(slot)));
         }

         if (!options.isEmpty()) {
            slots.put(slot, new SlotPool(options, options.get(0).id(), someoneEmpty));
         }
      }

      LoadoutPresetDef.ArmorSet armor = LoadoutPresetDef.ArmorSet.EMPTY;
      for (LoadoutPresetDef preset : presets) {
         if (!preset.armor().isEmpty()) {
            armor = preset.armor();
            break;
         }
      }

      String description = "迁移自旧预设：" + presets.get(0).displayName();
      return new FormationClassDef(soldierClass.id(), soldierClass.displayName(), description, "", soldierClass, 0, 0, slots, armor);
   }

   private static boolean containsSame(List<SlotOption> options, String itemId, @Nullable String nbt) {
      for (SlotOption option : options) {
         if (option.itemId().equals(itemId) && Objects.equals(option.nbt(), nbt)) {
            return true;
         }
      }

      return false;
   }
}

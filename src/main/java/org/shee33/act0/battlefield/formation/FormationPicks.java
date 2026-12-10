package org.shee33.act0.battlefield.formation;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;

/**
 * One player's saved choices inside one formation: the preferred class and, per class,
 * the option picked for each slot (BF4 keeps a loadout per kit; so do we).
 *
 * <p>Picks are stored by option id and resolved against the current formation every time, so
 * editing a pool never leaves a player with an item that is no longer offered.
 *
 * @param selectedClassId preferred class; blank = none yet
 * @param slotPicks       class id → slot → option id ({@link #EMPTY_PICK} = deliberately empty)
 */
public record FormationPicks(String selectedClassId, Map<String, Map<LoadoutSlot, String>> slotPicks) {
   /** Marker for "player chose to leave this optional slot empty". */
   public static final String EMPTY_PICK = "-";
   public static final FormationPicks NONE = new FormationPicks("", Map.of());

   public FormationPicks {
      selectedClassId = selectedClassId == null ? "" : selectedClassId;
      Map<String, Map<LoadoutSlot, String>> copy = new LinkedHashMap<>();
      if (slotPicks != null) {
         for (Map.Entry<String, Map<LoadoutSlot, String>> entry : slotPicks.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null && !entry.getValue().isEmpty()) {
               copy.put(entry.getKey(), Collections.unmodifiableMap(new EnumMap<>(entry.getValue())));
            }
         }
      }

      slotPicks = Collections.unmodifiableMap(copy);
   }

   public Map<LoadoutSlot, String> picksOf(String classId) {
      Map<LoadoutSlot, String> picks = this.slotPicks.get(classId);
      return picks == null ? Map.of() : picks;
   }

   public FormationPicks withSelectedClass(String classId) {
      return new FormationPicks(classId, this.slotPicks);
   }

   public FormationPicks withPick(String classId, LoadoutSlot slot, @Nullable String optionId) {
      Map<String, Map<LoadoutSlot, String>> next = new LinkedHashMap<>(this.slotPicks);
      Map<LoadoutSlot, String> classPicks = new EnumMap<>(LoadoutSlot.class);
      classPicks.putAll(this.picksOf(classId));
      if (optionId == null || optionId.isBlank()) {
         classPicks.remove(slot);
      } else {
         classPicks.put(slot, optionId);
      }

      next.put(classId, classPicks);
      return new FormationPicks(this.selectedClassId, next);
   }

   /** Forgets every pick for a class ("恢复默认"). */
   public FormationPicks withoutClassPicks(String classId) {
      Map<String, Map<LoadoutSlot, String>> next = new LinkedHashMap<>(this.slotPicks);
      next.remove(classId);
      return new FormationPicks(this.selectedClassId, next);
   }

   public boolean isEmpty() {
      return this.selectedClassId.isEmpty() && this.slotPicks.isEmpty();
   }

   /**
    * What a class actually carries for the given picks: the picked option when it still exists,
    * nothing when the player emptied an optional slot, otherwise the pool's default.
    *
    * @return slot → option, only for slots that end up holding an item
    */
   public static Map<LoadoutSlot, SlotOption> resolve(FormationClassDef classDef, Map<LoadoutSlot, String> picks) {
      Map<LoadoutSlot, SlotOption> out = new EnumMap<>(LoadoutSlot.class);
      for (LoadoutSlot slot : LoadoutPresetDef.PRESET_SLOTS) {
         SlotPool pool = classDef.pool(slot);
         String pick = picks.get(slot);
         if (EMPTY_PICK.equals(pick) && pool.optional()) {
            continue;
         }

         SlotOption option = pool.option(pick);
         if (option == null) {
            option = pool.defaultOption();
         }

         if (option != null) {
            out.put(slot, option);
         }
      }

      return out;
   }

   /** Whether a pick is acceptable for the slot (an existing option, or empty on an optional slot). */
   public static boolean isValidPick(FormationClassDef classDef, LoadoutSlot slot, String optionId) {
      SlotPool pool = classDef.pool(slot);
      if (EMPTY_PICK.equals(optionId)) {
         return pool.optional();
      }

      return pool.option(optionId) != null;
   }
}

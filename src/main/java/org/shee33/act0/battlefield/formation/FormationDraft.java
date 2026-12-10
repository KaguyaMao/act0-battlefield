package org.shee33.act0.battlefield.formation;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;

/**
 * Mutable working copy of a {@link FormationDef} for the graphical editor. Fields mirror the
 * record one to one; {@link #from} then {@link #toDef} returns an equal formation, so opening and
 * saving without edits changes nothing. Validation stays in {@link FormationJson#validate}: the
 * draft accepts any value so the editor can show every problem at once.
 *
 * <p>Fields are public on purpose: this is an editing buffer bound to text fields, not a domain
 * object. Structural edits (add, copy, move, remove) go through the helper methods so ids stay
 * unique.
 */
public final class FormationDraft {
   public String id = "";
   public String name = "";
   public String shortName = "";
   public String description = "";
   public String factionId = "";
   public int color = FormationDef.DEFAULT_COLOR;
   public String icon = "";
   public String image = "";
   /** Arena keys; empty = every map. Insertion order is kept for stable JSON. */
   public final Set<String> maps = new LinkedHashSet<>();
   /** Sides; empty = both. */
   public final Set<Faction> sides = EnumSet.noneOf(Faction.class);
   public final List<ClassDraft> classes = new ArrayList<>();

   /** A new formation with one unlimited rifleman class, the smallest shape the editor starts from. */
   public static FormationDraft blank(String id) {
      FormationDraft draft = new FormationDraft();
      draft.id = id;
      draft.name = "新编制";
      draft.factionId = id.toUpperCase(Locale.ROOT);
      draft.addClass();
      return draft;
   }

   public static FormationDraft from(FormationDef def) {
      FormationDraft draft = new FormationDraft();
      draft.id = def.id();
      draft.name = def.name();
      draft.shortName = def.shortName();
      draft.description = def.description();
      draft.factionId = def.factionId();
      draft.color = def.color();
      draft.icon = def.icon();
      draft.image = def.image();
      draft.maps.addAll(def.maps());
      draft.sides.addAll(def.sides());
      for (FormationClassDef classDef : def.classes()) {
         draft.classes.add(ClassDraft.from(classDef));
      }

      return draft;
   }

   public FormationDef toDef() {
      List<FormationClassDef> classDefs = new ArrayList<>();
      for (ClassDraft classDraft : this.classes) {
         classDefs.add(classDraft.toDef());
      }

      return new FormationDef(this.id, this.name, this.shortName, this.description, this.factionId, this.color, this.icon, this.image, this.maps, this.sides, classDefs);
   }

   // ---- class list edits ----------------------------------------------------------------

   /** Appends an uncapped assault class with a free id; returns its index. */
   public int addClass() {
      ClassDraft classDraft = new ClassDraft();
      classDraft.id = this.freeClassId("class");
      classDraft.name = "新兵种";
      this.classes.add(classDraft);
      return this.classes.size() - 1;
   }

   /** Inserts a copy after {@code index} with a free id; returns the copy's index. */
   public int duplicateClass(int index) {
      ClassDraft copy = ClassDraft.from(this.classes.get(index).toDef());
      copy.id = this.freeClassId(copy.id);
      this.classes.add(index + 1, copy);
      return index + 1;
   }

   public void removeClass(int index) {
      this.classes.remove(index);
   }

   /** Moves a class by {@code delta} places, clamped to the list; returns the new index. */
   public int moveClass(int index, int delta) {
      return move(this.classes, index, delta);
   }

   private String freeClassId(String base) {
      String root = base.replaceAll("_\\d+$", "");
      String candidate = root;
      int suffix = 2;
      while (this.hasClassId(candidate)) {
         candidate = root + "_" + suffix;
         suffix++;
      }

      return candidate;
   }

   private boolean hasClassId(String id) {
      for (ClassDraft classDraft : this.classes) {
         if (classDraft.id.equals(id)) {
            return true;
         }
      }

      return false;
   }

   static <T> int move(List<T> list, int index, int delta) {
      int target = Math.max(0, Math.min(list.size() - 1, index + delta));
      if (target != index) {
         T item = list.remove(index);
         list.add(target, item);
      }

      return target;
   }

   /** Editable class. */
   public static final class ClassDraft {
      public String id = "";
      public String name = "";
      public String description = "";
      public String icon = "";
      public SoldierClass role = SoldierClass.DEFAULT;
      public int maxPlayers;
      public int maxPerSquad;
      /** Helmet, chest, legs, boots; blank = none. */
      public final String[] armor = {"", "", "", ""};
      public final Map<LoadoutSlot, PoolDraft> slots = new EnumMap<>(LoadoutSlot.class);

      public static ClassDraft from(FormationClassDef def) {
         ClassDraft draft = new ClassDraft();
         draft.id = def.id();
         draft.name = def.name();
         draft.description = def.description();
         draft.icon = def.icon();
         draft.role = def.role();
         draft.maxPlayers = def.maxPlayers();
         draft.maxPerSquad = def.maxPerSquad();
         LoadoutPresetDef.ArmorSet armor = def.armor();
         draft.armor[0] = orEmpty(armor.helmet());
         draft.armor[1] = orEmpty(armor.chest());
         draft.armor[2] = orEmpty(armor.legs());
         draft.armor[3] = orEmpty(armor.boots());
         for (Map.Entry<LoadoutSlot, SlotPool> entry : def.slots().entrySet()) {
            draft.slots.put(entry.getKey(), PoolDraft.from(entry.getValue()));
         }

         return draft;
      }

      public FormationClassDef toDef() {
         Map<LoadoutSlot, SlotPool> pools = new EnumMap<>(LoadoutSlot.class);
         for (Map.Entry<LoadoutSlot, PoolDraft> entry : this.slots.entrySet()) {
            PoolDraft pool = entry.getValue();
            // An untouched optional empty pool is the same as no pool; keep JSON free of it.
            if (!pool.options.isEmpty() || !pool.optional || !pool.defaultId.isEmpty()) {
               pools.put(entry.getKey(), pool.toPool());
            }
         }

         LoadoutPresetDef.ArmorSet armorSet = new LoadoutPresetDef.ArmorSet(orNull(this.armor[0]), orNull(this.armor[1]), orNull(this.armor[2]), orNull(this.armor[3]));
         return new FormationClassDef(this.id, this.name, this.description, this.icon, this.role, this.maxPlayers, this.maxPerSquad, pools, armorSet);
      }

      /** The slot's pool, created (optional, empty) on first access. */
      public PoolDraft pool(LoadoutSlot slot) {
         return this.slots.computeIfAbsent(slot, key -> new PoolDraft());
      }
   }

   /** Editable slot pool. */
   public static final class PoolDraft {
      public final List<SlotOption> options = new ArrayList<>();
      public String defaultId = "";
      public boolean optional = true;

      public static PoolDraft from(SlotPool pool) {
         PoolDraft draft = new PoolDraft();
         draft.options.addAll(pool.options());
         draft.defaultId = pool.defaultOptionId();
         draft.optional = pool.optional();
         return draft;
      }

      public SlotPool toPool() {
         return new SlotPool(this.options, this.defaultId, this.optional);
      }

      /**
       * Appends an item with an id derived from it (unique in this pool); returns its index.
       * A pool that gains its first item stops being optional, matching what admins expect when
       * they put a gun in the primary slot.
       */
      public int add(String itemId, String label, int ammo, int count, String nbt) {
         if (this.options.isEmpty()) {
            this.optional = false;
         }

         this.options.add(new SlotOption(FormationJson.deriveOptionId(itemId, this.options), itemId, label, ammo, count, nbt));
         return this.options.size() - 1;
      }

      /** Removes an option; a default pointing at it is cleared (falls back to the first option). */
      public void remove(int index) {
         SlotOption removed = this.options.remove(index);
         if (removed.id().equals(this.defaultId)) {
            this.defaultId = "";
         }
      }

      public int move(int index, int delta) {
         return FormationDraft.move(this.options, index, delta);
      }

      public void replace(int index, SlotOption option) {
         SlotOption previous = this.options.set(index, option);
         if (previous.id().equals(this.defaultId)) {
            this.defaultId = option.id();
         }
      }
   }

   private static String orEmpty(String value) {
      return value == null ? "" : value;
   }

   private static String orNull(String value) {
      return value == null || value.isBlank() ? null : value.trim();
   }
}

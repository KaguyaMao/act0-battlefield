package org.shee33.act0.battlefield.formation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;

class ClassAndPicksTest {
   private static FormationClassDef customizable() {
      Map<LoadoutSlot, SlotPool> slots = new EnumMap<>(LoadoutSlot.class);
      slots.put(LoadoutSlot.PRIMARY, new SlotPool(List.of(FormationTestData.option("m4", "tacz:m4a1"), FormationTestData.option("ak", "tacz:ak47")), "ak", false));
      slots.put(LoadoutSlot.SECONDARY, new SlotPool(List.of(FormationTestData.option("glock", "tacz:glock_17")), "", true));
      return new FormationClassDef("rifleman", "步枪兵", "", "", SoldierClass.ASSAULT, 0, 0, slots, LoadoutPresetDef.ArmorSet.EMPTY);
   }

   @Test
   void sideAndSquadCapsApply() {
      FormationClassDef capped = FormationTestData.limitedClass("mg", 4, 1);

      assertTrue(ClassLimits.check(capped, 3, 0, true).selectable());
      assertFalse(ClassLimits.check(capped, 4, 0, true).selectable());
      assertFalse(ClassLimits.check(capped, 1, 1, true).selectable());
      assertTrue(ClassLimits.check(capped, 1, 1, false).selectable(), "squad cap only applies inside a squad");
      assertEquals("本方已满 4 人", ClassLimits.check(capped, 4, 0, false).reason());
   }

   @Test
   void assignPrefersChoiceThenFallsBackInOrder() {
      FormationClassDef mg = FormationTestData.limitedClass("mg", 1, 0);
      FormationClassDef rifle = FormationTestData.simpleClass("rifleman");
      FormationDef formation = new FormationDef("f", "F", "", "", "X", 0, "", "", Set.of(), Set.of(), List.of(mg, rifle));

      assertEquals("mg", ClassLimits.assign(formation, "mg", def -> ClassLimits.check(def, 0, 0, false)).id());
      assertEquals("rifleman", ClassLimits.assign(formation, "mg", def -> ClassLimits.check(def, def == mg ? 1 : 0, 0, false)).id());
      assertEquals("mg", ClassLimits.assign(formation, "unknown", def -> ClassLimits.check(def, 0, 0, false)).id());
   }

   @Test
   void resolveUsesPickThenDefault() {
      FormationClassDef def = customizable();

      Map<LoadoutSlot, SlotOption> none = FormationPicks.resolve(def, Map.of());
      assertEquals("ak", none.get(LoadoutSlot.PRIMARY).id());
      assertEquals("glock", none.get(LoadoutSlot.SECONDARY).id(), "optional pools still default to an item");

      Map<LoadoutSlot, SlotOption> picked = FormationPicks.resolve(def, Map.of(LoadoutSlot.PRIMARY, "m4", LoadoutSlot.SECONDARY, FormationPicks.EMPTY_PICK));
      assertEquals("m4", picked.get(LoadoutSlot.PRIMARY).id());
      assertNull(picked.get(LoadoutSlot.SECONDARY), "player emptied an optional slot");
   }

   @Test
   void removedOptionsAndIllegalEmptiesFallBackToDefault() {
      FormationClassDef def = customizable();

      Map<LoadoutSlot, SlotOption> resolved = FormationPicks.resolve(def, Map.of(LoadoutSlot.PRIMARY, FormationPicks.EMPTY_PICK, LoadoutSlot.SECONDARY, "removed_pistol"));

      assertEquals("ak", resolved.get(LoadoutSlot.PRIMARY).id(), "mandatory slot cannot be emptied");
      assertEquals("glock", resolved.get(LoadoutSlot.SECONDARY).id());
      assertFalse(FormationPicks.isValidPick(def, LoadoutSlot.PRIMARY, FormationPicks.EMPTY_PICK));
      assertTrue(FormationPicks.isValidPick(def, LoadoutSlot.SECONDARY, FormationPicks.EMPTY_PICK));
      assertFalse(FormationPicks.isValidPick(def, LoadoutSlot.PRIMARY, "removed"));
   }

   @Test
   void picksAreKeptPerClass() {
      FormationPicks picks = FormationPicks.NONE
         .withSelectedClass("rifleman")
         .withPick("rifleman", LoadoutSlot.PRIMARY, "m4")
         .withPick("mg", LoadoutSlot.PRIMARY, "m249");

      assertEquals("m4", picks.picksOf("rifleman").get(LoadoutSlot.PRIMARY));
      assertEquals("m249", picks.picksOf("mg").get(LoadoutSlot.PRIMARY));
      assertTrue(picks.withoutClassPicks("mg").picksOf("mg").isEmpty());
      assertTrue(picks.withPick("mg", LoadoutSlot.PRIMARY, null).picksOf("mg").isEmpty());
   }

   @Test
   void legacyPresetsBecomeSlotPools() {
      LoadoutPresetDef a = new LoadoutPresetDef("p1", "突击A", Map.of(LoadoutSlot.PRIMARY, "tacz:ak47", LoadoutSlot.SECONDARY, "tacz:glock_17"),
         Map.of(LoadoutSlot.PRIMARY, 180), Map.of(), Map.of(), LoadoutPresetDef.ArmorSet.of("minecraft:iron_helmet", null, null, null));
      LoadoutPresetDef b = new LoadoutPresetDef("p2", "突击B", Map.of(LoadoutSlot.PRIMARY, "tacz:m4a1"), Map.of(), Map.of(), Map.of(), null);
      LoadoutPresetDef dup = new LoadoutPresetDef("p3", "突击C", Map.of(LoadoutSlot.PRIMARY, "tacz:ak47"), Map.of(), Map.of(), Map.of(), null);

      FormationDef def = LegacyPresetMigration.migrate("legacy_map_alpha", "北大西洋公约", Faction.ALPHA, "map", Map.of(SoldierClass.ASSAULT, List.of(a, b, dup)));

      assertNotNull(def);
      assertTrue(FormationJson.validate(def).isEmpty(), FormationJson.validate(def).toString());
      FormationClassDef assault = def.classDef("assault");
      assertEquals(List.of("ak47", "m4a1"), assault.pool(LoadoutSlot.PRIMARY).options().stream().map(SlotOption::id).toList());
      assertEquals(180, assault.pool(LoadoutSlot.PRIMARY).option("ak47").ammo());
      assertTrue(assault.pool(LoadoutSlot.SECONDARY).optional(), "a preset without a pistol makes the slot optional");
      assertFalse(assault.pool(LoadoutSlot.PRIMARY).optional());
      assertEquals("minecraft:iron_helmet", assault.armor().helmet());
      assertEquals(Set.of("map"), def.maps());
      assertEquals(Set.of(Faction.ALPHA), def.sides());
      assertNull(LegacyPresetMigration.migrate("x", "x", Faction.BRAVO, null, Map.of()));
   }
}

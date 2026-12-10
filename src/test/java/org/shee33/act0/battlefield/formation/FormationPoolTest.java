package org.shee33.act0.battlefield.formation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.shee33.act0.battlefield.core.Faction;

class FormationPoolTest {
   private static List<String> ids(List<FormationDef> defs) {
      return defs.stream().map(FormationDef::id).toList();
   }

   @Test
   void sameSeedGivesSamePoolRegardlessOfInputOrder() {
      List<FormationDef> all = FormationTestData.formations(10);
      List<FormationDef> reversed = new ArrayList<>(all);
      Collections.reverse(reversed);

      FormationPool a = FormationPool.create(all, "map", 6, 42L);
      FormationPool b = FormationPool.create(reversed, "map", 6, 42L);

      assertEquals(ids(a.sharedPool()), ids(b.sharedPool()));
      assertEquals(6, a.sharedPool().size());
   }

   @Test
   void differentSeedsShuffleDifferently() {
      List<FormationDef> all = FormationTestData.formations(10);
      boolean anyDifferent = false;
      List<String> first = ids(FormationPool.create(all, "map", 6, 1L).sharedPool());
      for (long seed = 2; seed < 20; seed++) {
         if (!first.equals(ids(FormationPool.create(all, "map", 6, seed).sharedPool()))) {
            anyDifferent = true;
            break;
         }
      }

      assertTrue(anyDifferent);
   }

   @Test
   void poolNeverExceedsAvailableFormations() {
      FormationPool pool = FormationPool.create(FormationTestData.formations(3), "map", 6, 7L);

      assertEquals(3, pool.sharedPool().size());
      assertEquals(3, pool.candidatesFor(Faction.ALPHA, null).size());
   }

   @Test
   void mapFilterExcludesFormationsForOtherMaps() {
      List<FormationDef> all = List.of(
         FormationTestData.formation("desert_only", "A", Set.of("desert"), Set.of()),
         FormationTestData.formation("anywhere", "B")
      );

      FormationPool pool = FormationPool.create(all, "forest", 6, 1L);

      assertEquals(List.of("anywhere"), ids(pool.sharedPool()));
   }

   @Test
   void sideRestrictionIsRespected() {
      List<FormationDef> all = List.of(
         FormationTestData.formation("attackers", "A", Set.of(), Set.of(Faction.ALPHA)),
         FormationTestData.formation("defenders", "B", Set.of(), Set.of(Faction.BRAVO))
      );

      FormationPool pool = FormationPool.create(all, "map", 6, 1L);

      assertEquals(List.of("attackers"), ids(pool.candidatesFor(Faction.ALPHA, null)));
      assertEquals(List.of("defenders"), ids(pool.candidatesFor(Faction.BRAVO, null)));
   }

   @Test
   void secondSideExcludesFirstSidesFactionAndRefillsFromOutsideThePool() {
      // Three formations share faction PLA; with a pool of 3 the second side would otherwise
      // be left with fewer cards.
      List<FormationDef> all = new ArrayList<>(List.of(
         FormationTestData.formation("pla_heavy", "PLA"),
         FormationTestData.formation("pla_medium", "PLA"),
         FormationTestData.formation("pla_light", "PLA")
      ));
      all.addAll(FormationTestData.formations(4));

      for (long seed = 0; seed < 50; seed++) {
         FormationPool pool = FormationPool.create(all, "map", 3, seed);
         FormationDef firstChoice = pool.candidatesFor(Faction.ALPHA, null).get(0);

         List<FormationDef> second = pool.candidatesFor(Faction.BRAVO, firstChoice);

         assertEquals(3, second.size(), "refill keeps the grid full, seed " + seed);
         for (FormationDef def : second) {
            assertNotEquals(firstChoice.factionId(), def.factionId(), "seed " + seed);
         }
      }
   }

   @Test
   void isCandidateRejectsExcludedFormation() {
      FormationDef pla = FormationTestData.formation("pla", "PLA");
      FormationDef pla2 = FormationTestData.formation("pla2", "PLA");
      FormationPool pool = FormationPool.create(List.of(pla, pla2, FormationTestData.formation("us", "USA")), "map", 6, 3L);

      assertFalse(pool.isCandidate(Faction.BRAVO, pla, "pla2"));
      assertTrue(pool.isCandidate(Faction.BRAVO, pla, "us"));
   }

   @Test
   void formationsWithoutClassesNeverEnterThePool() {
      FormationDef empty = new FormationDef("empty", "空", "", "", "X", 0, "", "", Set.of(), Set.of(), List.of());

      assertTrue(FormationPool.create(List.of(empty), "map", 6, 1L).isEmpty());
   }
}

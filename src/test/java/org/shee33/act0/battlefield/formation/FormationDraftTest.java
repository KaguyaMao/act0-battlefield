package org.shee33.act0.battlefield.formation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;

/** The editor's working copy: no-op edits preserve the formation; structural edits keep ids unique. */
class FormationDraftTest {
   private static FormationDef example() throws Exception {
      return FormationJson.parse("example_mech_infantry", FormationTestData.resource("/formations/example_mech_infantry.json"));
   }

   @Test
   void openingAndSavingWithoutEditsChangesNothing() throws Exception {
      FormationDef def = example();

      FormationDef roundTrip = FormationDraft.from(def).toDef();

      assertEquals(def, roundTrip);
      assertEquals(FormationJson.write(def), FormationJson.write(roundTrip));
   }

   @Test
   void duplicatedClassGetsFreeIdAndIsIndependent() throws Exception {
      FormationDraft draft = FormationDraft.from(example());
      String originalId = draft.classes.get(0).id;

      int copyIndex = draft.duplicateClass(0);
      draft.classes.get(copyIndex).name = "改名";
      draft.classes.get(copyIndex).pool(LoadoutSlot.PRIMARY).remove(0);

      assertEquals(1, copyIndex);
      assertEquals(originalId + "_2", draft.classes.get(copyIndex).id);
      assertNotEquals("改名", draft.classes.get(0).name);
      assertEquals(example().classes().get(0).pool(LoadoutSlot.PRIMARY), draft.classes.get(0).toDef().pool(LoadoutSlot.PRIMARY));
      assertTrue(FormationJson.validate(draft.toDef()).stream().noneMatch(p -> p.contains("重复")), FormationJson.validate(draft.toDef()).toString());
   }

   @Test
   void addedOptionsGetUniqueIdsAndFirstItemMakesPoolRequired() {
      FormationDraft.PoolDraft pool = new FormationDraft.PoolDraft();
      assertTrue(pool.optional);

      pool.add("tacz:ak47", "", 30, 1, "");
      pool.add("tacz:ak47", "带瞄具", 30, 1, "{x:1}");

      assertFalse(pool.optional, "a slot that received its first item is required by default");
      assertEquals(List.of("ak47", "ak47_2"), pool.options.stream().map(SlotOption::id).toList());
   }

   @Test
   void defaultFollowsReplacementAndClearsOnRemoval() {
      FormationDraft.PoolDraft pool = new FormationDraft.PoolDraft();
      pool.add("tacz:ak47", "", 0, 1, "");
      pool.add("tacz:m4a1", "", 0, 1, "");
      pool.defaultId = "m4a1";

      pool.replace(1, pool.options.get(1).withId("m4"));
      assertEquals("m4", pool.defaultId);

      pool.remove(1);
      assertEquals("", pool.defaultId);
      assertEquals("ak47", pool.toPool().defaultOption().id(), "falls back to the first option");
   }

   /** Untouched empty optional pools are not written back; resolution is identical without them. */
   @Test
   void emptyOptionalPoolIsDroppedWithoutChangingResolution() throws Exception {
      FormationDraft draft = FormationDraft.from(example());
      FormationDraft.ClassDraft classDraft = draft.classes.get(0);
      classDraft.pool(LoadoutSlot.GADGET_3);

      FormationClassDef saved = classDraft.toDef();

      assertFalse(saved.slots().containsKey(LoadoutSlot.GADGET_3));
      assertEquals(SlotPool.EMPTY, saved.pool(LoadoutSlot.GADGET_3));
      assertEquals(example().classes().get(0), saved);
   }

   @Test
   void movesAreClampedToTheList() throws Exception {
      FormationDraft draft = FormationDraft.from(example());
      int last = draft.classes.size() - 1;
      String firstId = draft.classes.get(0).id;

      assertEquals(0, draft.moveClass(0, -1));
      assertEquals(last, draft.moveClass(0, 99));
      assertEquals(firstId, draft.classes.get(last).id);
   }

   @Test
   void blankDraftIsAValidFormationOnceItHasAnItem() {
      FormationDraft draft = FormationDraft.blank("new_formation");
      assertFalse(FormationJson.validate(draft.toDef()).isEmpty(), "a class without items is refused");

      draft.classes.get(0).pool(LoadoutSlot.PRIMARY).add("tacz:ak47", "", 0, 1, "");

      assertEquals(List.of(), FormationJson.validate(draft.toDef()));
   }
}

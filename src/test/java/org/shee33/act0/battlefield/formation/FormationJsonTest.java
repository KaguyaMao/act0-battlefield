package org.shee33.act0.battlefield.formation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;

class FormationJsonTest {
   @Test
   void parsesTheDocumentedExample() throws Exception {
      FormationDef def = FormationJson.parse("example_mech_infantry", FormationTestData.resource("/formations/example_mech_infantry.json"));

      assertEquals("示例机械化步兵旅", def.name());
      assertEquals("机步旅", def.shortName());
      assertEquals("EXAMPLE_BLUE", def.factionId());
      assertEquals(0x3D7DD8, def.color());
      assertEquals(4, def.classes().size());
      FormationClassDef gunner = def.classDef("machine_gunner");
      assertEquals(SoldierClass.MEDIC, gunner.role());
      assertEquals(6, gunner.maxPlayers());
      assertEquals(1, gunner.maxPerSquad());
      SlotPool rifles = def.classDef("rifleman").pool(LoadoutSlot.PRIMARY);
      assertEquals(3, rifles.options().size());
      assertEquals("m4a1", rifles.defaultOption().id());
      assertEquals("HK416D 短管", rifles.option("hk416d").label());
      assertEquals(210, rifles.option("hk416d").ammo());
   }

   @Test
   void shorthandOptionsDeriveIdsFromItemPath() throws Exception {
      FormationDef def = FormationJson.parse("example_mech_infantry", FormationTestData.resource("/formations/example_mech_infantry.json"));
      SlotPool pistols = def.classDef("rifleman").pool(LoadoutSlot.SECONDARY);

      assertEquals("glock_17", pistols.options().get(0).id());
      assertEquals("tacz:glock_17", pistols.options().get(0).itemId());
      assertEquals("deagle", pistols.options().get(1).id());
      assertTrue(pistols.optional());
   }

   @Test
   void blankDefaultFallsBackToFirstOption() throws Exception {
      FormationDef def = FormationJson.parse("example_mech_infantry", FormationTestData.resource("/formations/example_mech_infantry.json"));

      assertEquals("m700", def.classDef("marksman").pool(LoadoutSlot.PRIMARY).defaultOption().id());
   }

   @Test
   void writeThenParseIsLossless() throws Exception {
      FormationDef original = FormationJson.parse("example_mech_infantry", FormationTestData.resource("/formations/example_mech_infantry.json"));

      String written = FormationJson.write(original);
      FormationDef reparsed = FormationJson.parse("example_mech_infantry", written);

      assertEquals(original, reparsed);
      // Writing twice gives the same bytes: files edited in-game do not churn.
      assertEquals(written, FormationJson.write(reparsed));
   }

   @Test
   void derivedIdsStayUniqueForRepeatedItems() {
      List<SlotOption> existing = List.of(FormationTestData.option("ak47", "tacz:ak47"), FormationTestData.option("ak47_2", "tacz:ak47"));

      assertEquals("ak47_3", FormationJson.deriveOptionId("tacz:ak47", existing));
   }

   @Test
   void acceptsCamelCaseAliases() throws Exception {
      String json = """
         {"name":"A","factionId":"X","classes":[{"id":"a","name":"甲","maxPlayers":3,"maxPerSquad":1,
           "slots":{"primary":{"options":["tacz:ak47"]}}},
           {"id":"b","name":"乙","slots":{"primary":{"options":["tacz:ak47"]}}}]}
         """;

      FormationDef def = FormationJson.parse("alias", json);

      assertEquals("X", def.factionId());
      assertEquals(3, def.classDef("a").maxPlayers());
      assertEquals(1, def.classDef("a").maxPerSquad());
   }

   @Test
   void factionIdIsKeptExactlyAsWritten() throws Exception {
      String json = """
         {"name":"A","faction_id":" Pla ","classes":[{"id":"a","name":"甲","slots":{"primary":{"options":["tacz:ak47"]}}}]}
         """;

      assertEquals(" Pla ", FormationJson.parse("exact", json).factionId());
   }

   @Test
   void rejectsEveryProblemAtOnce() {
      String json = """
         {"name":"","color":"zz","classes":[
           {"id":"a","name":"甲","max_players":2,"max_per_squad":3,"role":"pilot",
            "slots":{"primary":{"default":"nope","options":[{"item":"Bad Id"}]},"tertiary":{}}},
           {"id":"a","name":"","max_players":1,"slots":{}}]}
         """;

      FormationException error = assertThrows(FormationException.class, () -> FormationJson.parse("Bad.Name", json));
      String all = String.join("\n", error.problems());

      assertTrue(all.contains("文件名"), all);
      assertTrue(all.contains("name: 不能为空"), all);
      assertTrue(all.contains("faction_id"), all);
      assertTrue(all.contains("color"), all);
      assertTrue(all.contains("role: 未知角色"), all);
      assertTrue(all.contains("max_per_squad: 不能大于"), all);
      assertTrue(all.contains("default: 指向不存在"), all);
      assertTrue(all.contains("item: 不是合法"), all);
      assertTrue(all.contains("tertiary: 未知槽位"), all);
      assertTrue(all.contains("与前面的兵种重复"), all);
      assertTrue(all.contains("赤手空拳"), all);
      assertTrue(all.contains("不限人数"), all);
   }

   @Test
   void rejectsMandatoryEmptySlot() {
      String json = """
         {"name":"A","faction_id":"X","classes":[{"id":"a","name":"甲",
           "slots":{"primary":{"options":["tacz:ak47"]},"secondary":{"optional":false,"options":[]}}}]}
         """;

      FormationException error = assertThrows(FormationException.class, () -> FormationJson.parse("a", json));

      assertTrue(error.problems().get(0).contains("secondary"), error.problems().toString());
   }

   @Test
   void rejectsSyntaxErrors() {
      FormationException error = assertThrows(FormationException.class, () -> FormationJson.parse("a", "{ not json"));

      assertTrue(error.problems().get(0).startsWith("JSON 语法错误"));
   }

   @Test
   void validateAcceptsMinimalFormation() {
      assertTrue(FormationJson.validate(FormationTestData.formation("min", "X")).isEmpty());
   }

   @Test
   void shortNameDefaultsToCutName() {
      FormationDef def = new FormationDef("x", "一二三四五六七八九十一二三四五六七八", "", "", "X", 0, "", "", null, null, List.of());

      assertEquals(16, def.shortName().length());
      assertNull(def.classDef("missing"));
      assertFalse(def.allowsMap(null) && !def.maps().isEmpty());
   }
   @Test
   void rejectsOverlongOptionLabelAndNbt() {
      SlotOption longLabel = new SlotOption("long_label", "tacz:ak47", "x".repeat(FormationJson.MAX_OPTION_LABEL_LENGTH + 1), 0, 1, null);
      SlotOption longNbt = new SlotOption("long_nbt", "tacz:ak47", "", 0, 1, "{d:\"" + "x".repeat(FormationJson.MAX_OPTION_NBT_CHARS) + "\"}");
      Map<LoadoutSlot, SlotPool> slots = new EnumMap<>(LoadoutSlot.class);
      slots.put(LoadoutSlot.PRIMARY, new SlotPool(List.of(longLabel, longNbt), "", false));
      FormationClassDef classDef = new FormationClassDef("rifleman", "步枪兵", "", "", SoldierClass.ASSAULT, 0, 0, slots, LoadoutPresetDef.ArmorSet.EMPTY);
      FormationDef def = FormationTestData.formation("limits", "LIMITS").withClasses(List.of(classDef));

      List<String> problems = FormationJson.validate(def);

      assertTrue(problems.stream().anyMatch(p -> p.contains("(long_label).label")), problems.toString());
      assertTrue(problems.stream().anyMatch(p -> p.contains("(long_nbt).nbt")), problems.toString());
      assertEquals(2, problems.size(), problems.toString());
   }

   /** Largest shape the per-field limits allow, with plain options: must stay accepted. */
   @Test
   void acceptsMaximalFormationWithPlainOptions() {
      FormationDef def = FormationTestData.largeFormation(FormationJson.MAX_CLASSES, FormationJson.MAX_OPTIONS_PER_SLOT, "九五式自动步枪", 0);

      assertEquals(List.of(), FormationJson.validate(def));
   }

   /** Each option is within its own limits, but together they cannot be synced to clients. */
   @Test
   void rejectsFormationOverSyncBudget() {
      FormationDef def = FormationTestData.largeFormation(FormationJson.MAX_CLASSES, FormationJson.MAX_OPTIONS_PER_SLOT, "步枪", 2_000);

      List<String> problems = FormationJson.validate(def);

      assertEquals(1, problems.size(), problems.toString());
      assertTrue(problems.get(0).contains("同步上限"), problems.toString());
   }
}

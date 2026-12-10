package org.shee33.act0.battlefield.formation;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;

/** Small builders shared by the formation tests. */
public final class FormationTestData {
   private FormationTestData() {
   }

   public static String resource(String path) throws IOException {
      try (InputStream in = FormationTestData.class.getResourceAsStream(path)) {
         if (in == null) {
            throw new IOException("missing test resource " + path);
         }

         return new String(in.readAllBytes(), StandardCharsets.UTF_8);
      }
   }

   public static SlotOption option(String id, String itemId) {
      return new SlotOption(id, itemId, "", 0, 1, null);
   }

   /** One unlimited class with a single primary option: the smallest valid formation. */
   public static FormationClassDef simpleClass(String id) {
      return limitedClass(id, 0, 0);
   }

   public static FormationClassDef limitedClass(String id, int maxPlayers, int maxPerSquad) {
      Map<LoadoutSlot, SlotPool> slots = new EnumMap<>(LoadoutSlot.class);
      slots.put(LoadoutSlot.PRIMARY, new SlotPool(List.of(option("gun", "tacz:ak47")), "", false));
      return new FormationClassDef(id, id, "", "", SoldierClass.ASSAULT, maxPlayers, maxPerSquad, slots, LoadoutPresetDef.ArmorSet.EMPTY);
   }

   public static FormationDef formation(String id, String factionId) {
      return formation(id, factionId, Set.of(), Set.of());
   }

   public static FormationDef formation(String id, String factionId, Set<String> maps, Set<Faction> sides) {
      return new FormationDef(id, "编制" + id, "", "", factionId, 0x123456, "", "", maps, sides, List.of(simpleClass("rifleman")));
   }

   /**
    * A formation filling every slot of every class with options, for size and limit tests.
    *
    * @param classCount     number of classes (all uncapped)
    * @param optionsPerSlot options in each of the six slot pools
    * @param label          label of every option (may be multi-byte)
    * @param nbtChars       SNBT length per option; 0 = no SNBT
    */
   public static FormationDef largeFormation(int classCount, int optionsPerSlot, String label, int nbtChars) {
      String nbt = nbtChars <= 0 ? null : "{d:\"" + "x".repeat(Math.max(0, nbtChars - 6)) + "\"}";
      List<FormationClassDef> classes = new ArrayList<>();
      for (int c = 0; c < classCount; c++) {
         Map<LoadoutSlot, SlotPool> slots = new EnumMap<>(LoadoutSlot.class);
         for (LoadoutSlot slot : LoadoutPresetDef.PRESET_SLOTS) {
            List<SlotOption> options = new ArrayList<>();
            for (int o = 0; o < optionsPerSlot; o++) {
               options.add(new SlotOption("option_" + o, "tacz:gun_" + o, label, 30, 1, nbt));
            }

            slots.put(slot, new SlotPool(options, "", false));
         }

         LoadoutPresetDef.ArmorSet armor = new LoadoutPresetDef.ArmorSet("minecraft:iron_helmet", "minecraft:iron_chestplate", "minecraft:iron_leggings", "minecraft:iron_boots");
         classes.add(new FormationClassDef("class_" + c, "兵种" + c, "兵种说明" + c, "", SoldierClass.ASSAULT, 0, 0, slots, armor));
      }

      return new FormationDef("large", "大型编制", "", "说明", "LARGE", 0x123456, "", "", Set.of(), Set.of(), classes);
   }

   /** {@code count} formations f0..f(n-1), each with its own faction id unless shared is given. */
   public static List<FormationDef> formations(int count) {
      List<FormationDef> out = new ArrayList<>();
      for (int i = 0; i < count; i++) {
         out.add(formation("f" + i, "FACTION_" + i));
      }

      return out;
   }
}

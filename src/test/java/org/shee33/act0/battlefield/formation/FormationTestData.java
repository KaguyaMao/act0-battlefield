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
final class FormationTestData {
   private FormationTestData() {
   }

   static String resource(String path) throws IOException {
      try (InputStream in = FormationTestData.class.getResourceAsStream(path)) {
         if (in == null) {
            throw new IOException("missing test resource " + path);
         }

         return new String(in.readAllBytes(), StandardCharsets.UTF_8);
      }
   }

   static SlotOption option(String id, String itemId) {
      return new SlotOption(id, itemId, "", 0, 1, null);
   }

   /** One unlimited class with a single primary option: the smallest valid formation. */
   static FormationClassDef simpleClass(String id) {
      return limitedClass(id, 0, 0);
   }

   static FormationClassDef limitedClass(String id, int maxPlayers, int maxPerSquad) {
      Map<LoadoutSlot, SlotPool> slots = new EnumMap<>(LoadoutSlot.class);
      slots.put(LoadoutSlot.PRIMARY, new SlotPool(List.of(option("gun", "tacz:ak47")), "", false));
      return new FormationClassDef(id, id, "", "", SoldierClass.ASSAULT, maxPlayers, maxPerSquad, slots, LoadoutPresetDef.ArmorSet.EMPTY);
   }

   static FormationDef formation(String id, String factionId) {
      return formation(id, factionId, Set.of(), Set.of());
   }

   static FormationDef formation(String id, String factionId, Set<String> maps, Set<Faction> sides) {
      return new FormationDef(id, "编制" + id, "", "", factionId, 0x123456, "", "", maps, sides, List.of(simpleClass("rifleman")));
   }

   /** {@code count} formations f0..f(n-1), each with its own faction id unless shared is given. */
   static List<FormationDef> formations(int count) {
      List<FormationDef> out = new ArrayList<>();
      for (int i = 0; i < count; i++) {
         out.add(formation("f" + i, "FACTION_" + i));
      }

      return out;
   }
}

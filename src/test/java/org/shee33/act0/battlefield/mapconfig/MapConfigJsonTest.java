package org.shee33.act0.battlefield.mapconfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import org.shee33.act0.battlefield.core.BattleArea;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.FactionNames;
import org.shee33.act0.battlefield.core.Sector;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.data.ControlPointDef;

class MapConfigJsonTest {
   @Test
   void roundTripsFullBattlefieldDataWithoutLoss() {
      BattlefieldData original = new BattlefieldData();
      original.setMapName("白杨镇攻防");
      original.setFactionNames(new FactionNames("蓝军", "红军"));
      original.setTickets(450);
      original.setMinPlayersToStart(4);
      original.setMaxPlayers(32);
      original.setVanillaHudMode(true);
      original.setPointZoneHud(false);
      original.setBase(Faction.ALPHA, new BattlefieldData.BaseSpawn(-100.5, 64.0, 20.5, 90.0F, 5.0F));
      original.setBase(Faction.BRAVO, new BattlefieldData.BaseSpawn(120.5, 66.0, -40.5, -90.0F, 0.0F));
      original.setReturnPoint(new BattlefieldData.ReturnPoint("minecraft:overworld", 0.5, 70.0, 0.5, 180.0F, 0.0F));
      original.setArea(new BattleArea(-200, 40, -200, 200, 140, 200));
      original.setAreaBoundary(List.of(new BlockPos(-150, 64, -150), new BlockPos(150, 64, -150), new BlockPos(150, 64, 150), new BlockPos(-150, 64, 150)));

      ControlPointDef p0 = new ControlPointDef(0, new BlockPos(0, 64, 0), 12, 6, "广场 A");
      p0.setMarkerScale(1.8);
      p0.setMarkerDistance(400);
      p0.setMarkerOffset(0.0, 4.5, 0.0);
      p0.setBoundary(List.of(new BlockPos(-10, 64, -10), new BlockPos(10, 64, -10), new BlockPos(10, 64, 10), new BlockPos(-10, 64, 10)));
      original.importPoint(p0);

      ControlPointDef p1 = new ControlPointDef(1, new BlockPos(60, 65, -20), 10, 5, "教堂 B");
      original.importPoint(p1);

      original.addSector(new Sector(0, List.of(0), "外围防线"));
      original.addSector(new Sector(1, List.of(1), "核心教堂"));

      Map<LoadoutSlot, String> slots = new EnumMap<>(LoadoutSlot.class);
      slots.put(LoadoutSlot.PRIMARY, "tacz:ak47");
      Map<LoadoutSlot, Integer> ammo = new EnumMap<>(LoadoutSlot.class);
      ammo.put(LoadoutSlot.PRIMARY, 4);
      LoadoutPresetDef preset = new LoadoutPresetDef(
         "lp_assault_1",
         "突击步枪组",
         slots,
         ammo,
         Map.of(),
         Map.of(LoadoutSlot.PRIMARY, "AK-47"),
         LoadoutPresetDef.ArmorSet.of("minecraft:iron_helmet", "", "", "")
      );
      original.putLoadoutPresets(Faction.ALPHA, SoldierClass.ASSAULT, List.of(preset));

      String json = MapConfigJson.write(original);
      MapConfigJson.ParseResult parsed = MapConfigJson.parse(json, "fallback");

      assertTrue(parsed.ok(), () -> "意外校验失败: " + parsed.errors());
      BattlefieldData loaded = parsed.data();
      assertEquals("白杨镇攻防", loaded.mapName());
      assertEquals("蓝军", loaded.factionNames().alpha());
      assertEquals("红军", loaded.factionNames().bravo());
      assertEquals(450, loaded.ticketsRaw());
      assertEquals(4, loaded.minPlayersToStartRaw());
      assertEquals(32, loaded.maxPlayersRaw());
      assertTrue(loaded.vanillaHudMode());
      assertFalse(loaded.pointZoneHud());
      assertNotNull(loaded.base(Faction.ALPHA));
      assertEquals(-100.5, loaded.base(Faction.ALPHA).x(), 1e-6);
      assertNotNull(loaded.returnPoint());
      assertEquals("minecraft:overworld", loaded.returnPoint().dimension());
      assertEquals(4, loaded.areaBoundary().size());
      assertEquals(2, loaded.points().size());
      assertEquals(4, loaded.pointById(0).boundary().size());
      assertEquals(1.8, loaded.pointById(0).markerScale(), 1e-6);
      assertEquals(2, loaded.sectors().size());
      assertTrue(loaded.isConquestReady());
      assertTrue(loaded.isBreakthroughReady());
      assertEquals(1, loaded.presetsFor(Faction.ALPHA, SoldierClass.ASSAULT).size());
      assertEquals("tacz:ak47", loaded.presetsFor(Faction.ALPHA, SoldierClass.ASSAULT).get(0).slots().get(LoadoutSlot.PRIMARY));
   }

   @Test
   void rejectsInvalidJsonAndIllegalFieldValues() {
      MapConfigJson.ParseResult badSyntax = MapConfigJson.parse("{not json", "demo");
      assertFalse(badSyntax.ok());

      String invalidFields = """
         {
           "map_name": "BadMap",
           "factions": { "alpha": "同阵营", "bravo": "同阵营" },
           "tickets": -10,
           "min_players": 20,
           "max_players": 4,
           "points": [
             { "id": 0, "name": "A", "x": 0, "y": 64, "z": 0, "radius": 0 }
           ]
         }
         """;
      MapConfigJson.ParseResult result = MapConfigJson.parse(invalidFields, "BadMap");
      assertFalse(result.ok());
      assertTrue(result.errors().size() >= 3);
   }

   @Test
   void defaultTemplateJsonParsesCleanly() {
      MapConfigJson.ParseResult parsed = MapConfigJson.parse(MapConfigJson.defaultTemplateJson(), "示例");
      assertTrue(parsed.ok(), () -> "默认模板解析失败: " + parsed.errors());
      assertTrue(parsed.data().isConquestReady());
      assertTrue(parsed.data().isBreakthroughReady());
   }
}

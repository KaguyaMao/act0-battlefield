package org.shee33.act0.battlefield.mapconfig;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import org.shee33.act0.battlefield.core.BattleArea;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.FactionNames;
import org.shee33.act0.battlefield.core.MatchCapacity;
import org.shee33.act0.battlefield.core.Sector;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.data.ControlPointDef;

/**
 * {@code Act0World/<map>/Act0Config/map.json} 的 JSON 编解码与校验器。
 * 与 {@link BattlefieldData} 无损双向互转，纯 Gson + Minecraft 核心数据结构，便于离线与单测验证。
 */
public final class MapConfigJson {
   public static final String CONFIG_DIR = "Act0Config";
   public static final String MAP_FILE = "map.json";
   private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

   private MapConfigJson() {
   }

   public record ParseResult(BattlefieldData data, List<String> errors) {
      public boolean ok() {
         return this.errors.isEmpty();
      }
   }

   public static ParseResult parse(String json, @Nullable String defaultMapName) {
      List<String> errors = new ArrayList<>();
      BattlefieldData data = new BattlefieldData();
      if (defaultMapName != null && !defaultMapName.isBlank()) {
         data.setMapName(defaultMapName.trim());
      }

      JsonObject root;
      try {
         JsonElement parsed = JsonParser.parseString(json);
         if (!parsed.isJsonObject()) {
            return new ParseResult(data, List.of("map.json 根节点必须是 JSON 对象"));
         }
         root = parsed.getAsJsonObject();
      } catch (JsonParseException | IllegalStateException e) {
         return new ParseResult(data, List.of("map.json 语法错误: " + e.getMessage()));
      }

      String mapName = optString(root, "map_name", "mapName");
      if (mapName != null && !mapName.isBlank()) {
         data.setMapName(mapName.trim());
      }

      if (root.has("factions") && !root.get("factions").isJsonNull()) {
         if (!root.get("factions").isJsonObject()) {
            errors.add("factions 必须是对象 {alpha, bravo}");
         } else {
            JsonObject fObj = root.getAsJsonObject("factions");
            String alpha = optString(fObj, "alpha", "ALPHA");
            String bravo = optString(fObj, "bravo", "BRAVO");
            if (alpha != null || bravo != null) {
               String a = alpha == null ? FactionNames.LEGACY.alpha() : alpha;
               String b = bravo == null ? FactionNames.LEGACY.bravo() : bravo;
               FactionNames.Problem problem = FactionNames.check(a, b);
               if (problem != FactionNames.Problem.OK) {
                  errors.add("factions 非法 (" + problem + "): " + a + " / " + b);
               } else {
                  data.setFactionNames(new FactionNames(a, b));
               }
            }
         }
      }

      Integer tickets = optInt(root, "tickets", errors);
      if (tickets != null) {
         if (tickets < 0 || tickets > 100000) {
            errors.add("tickets 需在 0..100000 之间");
         } else {
            data.setTickets(tickets);
         }
      }

      Integer minPlayers = optInt(root, "min_players", errors, "minPlayers", "min_players_to_start");
      if (minPlayers != null) {
         if (minPlayers < 0 || minPlayers > 128) {
            errors.add("min_players 需在 0..128 之间");
         } else {
            data.setMinPlayersToStart(minPlayers);
         }
      }

      Integer maxPlayers = optInt(root, "max_players", errors, "maxPlayers");
      if (maxPlayers != null) {
         if (maxPlayers < 0 || maxPlayers > 128) {
            errors.add("max_players 需在 0..128 之间");
         } else {
            data.setMaxPlayers(maxPlayers);
         }
      }

      if (data.minPlayersToStartRaw() > 0 && data.maxPlayersRaw() > 0) {
         String capErr = MatchCapacity.validate(data.minPlayersToStartRaw(), data.maxPlayersRaw());
         if (capErr != null) {
            errors.add(capErr);
         }
      }

      Boolean vanillaHud = optBool(root, "vanilla_hud_mode", "vanillaHudMode");
      if (vanillaHud != null) {
         data.setVanillaHudMode(vanillaHud);
      }

      Boolean pointZoneHud = optBool(root, "point_zone_hud", "pointZoneHud");
      if (pointZoneHud != null) {
         data.setPointZoneHud(pointZoneHud);
      }

      if (root.has("bases") && !root.get("bases").isJsonNull()) {
         if (!root.get("bases").isJsonObject()) {
            errors.add("bases 必须是对象 {alpha, bravo}");
         } else {
            JsonObject bases = root.getAsJsonObject("bases");
            readBase(bases, "alpha", Faction.ALPHA, data, errors);
            readBase(bases, "bravo", Faction.BRAVO, data, errors);
         }
      }

      if (root.has("return_point") && !root.get("return_point").isJsonNull()) {
         if (!root.get("return_point").isJsonObject()) {
            errors.add("return_point 必须是对象");
         } else {
            JsonObject rp = root.getAsJsonObject("return_point");
            String dim = optString(rp, "dimension");
            Double x = reqDouble(rp, "x", "return_point", errors);
            Double y = reqDouble(rp, "y", "return_point", errors);
            Double z = reqDouble(rp, "z", "return_point", errors);
            float yaw = (float) optDouble(rp, "yaw", 0.0);
            float pitch = (float) optDouble(rp, "pitch", 0.0);
            if (dim == null || dim.isBlank()) {
               errors.add("return_point.dimension 不能为空");
            } else if (x != null && y != null && z != null) {
               data.setReturnPoint(new BattlefieldData.ReturnPoint(dim.trim(), x, y, z, yaw, pitch));
            }
         }
      }

      if (root.has("area") && !root.get("area").isJsonNull()) {
         if (!root.get("area").isJsonObject()) {
            errors.add("area 必须是对象 {minX, minY, minZ, maxX, maxY, maxZ}");
         } else {
            JsonObject a = root.getAsJsonObject("area");
            Double minX = reqDouble(a, "minX", "area", errors);
            Double minY = reqDouble(a, "minY", "area", errors);
            Double minZ = reqDouble(a, "minZ", "area", errors);
            Double maxX = reqDouble(a, "maxX", "area", errors);
            Double maxY = reqDouble(a, "maxY", "area", errors);
            Double maxZ = reqDouble(a, "maxZ", "area", errors);
            if (minX != null && minY != null && minZ != null && maxX != null && maxY != null && maxZ != null) {
               if (maxX <= minX || maxY <= minY || maxZ <= minZ) {
                  errors.add("area 最大值必须大于最小值");
               } else {
                  data.setArea(new BattleArea(minX, minY, minZ, maxX, maxY, maxZ));
               }
            }
         }
      }

      if (root.has("area_boundary") && !root.get("area_boundary").isJsonNull()) {
         List<BlockPos> boundary = readPosList(root.get("area_boundary"), "area_boundary", errors);
         if (!boundary.isEmpty()) {
            data.setAreaBoundary(boundary);
         }
      }

      if (root.has("points") && !root.get("points").isJsonNull()) {
         if (!root.get("points").isJsonArray()) {
            errors.add("points 必须是数组");
         } else {
            JsonArray arr = root.getAsJsonArray("points");
            for (int i = 0; i < arr.size(); i++) {
               String path = "points[" + i + "]";
               if (!arr.get(i).isJsonObject()) {
                  errors.add(path + " 必须是对象");
                  continue;
               }
               ControlPointDef def = readPoint(arr.get(i).getAsJsonObject(), i, path, errors);
               if (def != null) {
                  data.importPoint(def);
               }
            }
         }
      }

      if (root.has("sectors") && !root.get("sectors").isJsonNull()) {
         if (!root.get("sectors").isJsonArray()) {
            errors.add("sectors 必须是数组");
         } else {
            JsonArray arr = root.getAsJsonArray("sectors");
            for (int i = 0; i < arr.size(); i++) {
               String path = "sectors[" + i + "]";
               if (!arr.get(i).isJsonObject()) {
                  errors.add(path + " 必须是对象");
                  continue;
               }
               JsonObject sObj = arr.get(i).getAsJsonObject();
               Integer id = optInt(sObj, "id", errors);
               String name = optString(sObj, "name");
               if (id == null || id < 0) {
                  errors.add(path + ".id 必须是非负整数");
                  continue;
               }
               List<Integer> pointIds = new ArrayList<>();
               JsonElement pidsEl = sObj.has("point_ids") ? sObj.get("point_ids") : sObj.get("pointIds");
               if (pidsEl != null && pidsEl.isJsonArray()) {
                  for (JsonElement pe : pidsEl.getAsJsonArray()) {
                     if (pe.isJsonPrimitive() && ((JsonPrimitive) pe).isNumber()) {
                        pointIds.add(pe.getAsInt());
                     } else {
                        errors.add(path + ".point_ids 元素必须是整数");
                     }
                  }
               } else {
                  errors.add(path + ".point_ids 必须是整数数组");
               }
               data.addSector(new Sector(id, pointIds, name == null || name.isBlank() ? "区域 #" + id : name.trim()));
            }
         }
      }

      if (root.has("loadout_presets") && !root.get("loadout_presets").isJsonNull()) {
         if (!root.get("loadout_presets").isJsonObject()) {
            errors.add("loadout_presets 必须是对象");
         } else {
            readLoadoutPresets(root.getAsJsonObject("loadout_presets"), data, errors);
         }
      }

      return new ParseResult(data, List.copyOf(errors));
   }

   public static String write(BattlefieldData data) {
      JsonObject root = new JsonObject();
      root.addProperty("map_name", data.mapName());

      JsonObject factions = new JsonObject();
      factions.addProperty("alpha", data.factionNames().alpha());
      factions.addProperty("bravo", data.factionNames().bravo());
      root.add("factions", factions);

      root.addProperty("tickets", data.ticketsRaw());
      root.addProperty("min_players", data.minPlayersToStartRaw());
      root.addProperty("max_players", data.maxPlayersRaw());
      root.addProperty("vanilla_hud_mode", data.vanillaHudMode());
      root.addProperty("point_zone_hud", data.pointZoneHud());

      JsonObject bases = new JsonObject();
      if (data.base(Faction.ALPHA) != null) {
         bases.add("alpha", writeBase(data.base(Faction.ALPHA)));
      }
      if (data.base(Faction.BRAVO) != null) {
         bases.add("bravo", writeBase(data.base(Faction.BRAVO)));
      }
      root.add("bases", bases);

      BattlefieldData.ReturnPoint rp = data.returnPoint();
      if (rp != null) {
         JsonObject rpObj = new JsonObject();
         rpObj.addProperty("dimension", rp.dimension());
         rpObj.addProperty("x", rp.x());
         rpObj.addProperty("y", rp.y());
         rpObj.addProperty("z", rp.z());
         rpObj.addProperty("yaw", rp.yaw());
         rpObj.addProperty("pitch", rp.pitch());
         root.add("return_point", rpObj);
      }

      BattleArea area = data.areaOverride();
      if (area.isSet()) {
         JsonObject aObj = new JsonObject();
         aObj.addProperty("minX", area.minX());
         aObj.addProperty("minY", area.minY());
         aObj.addProperty("minZ", area.minZ());
         aObj.addProperty("maxX", area.maxX());
         aObj.addProperty("maxY", area.maxY());
         aObj.addProperty("maxZ", area.maxZ());
         root.add("area", aObj);
      }

      if (!data.areaBoundary().isEmpty()) {
         root.add("area_boundary", writePosList(data.areaBoundary()));
      }

      JsonArray pointsArr = new JsonArray();
      for (ControlPointDef def : data.points()) {
         pointsArr.add(writePoint(def));
      }
      root.add("points", pointsArr);

      JsonArray sectorsArr = new JsonArray();
      for (Sector sector : data.sectors()) {
         JsonObject sObj = new JsonObject();
         sObj.addProperty("id", sector.id());
         sObj.addProperty("name", sector.displayName());
         JsonArray pids = new JsonArray();
         for (int pid : sector.pointIds()) {
            pids.add(pid);
         }
         sObj.add("point_ids", pids);
         sectorsArr.add(sObj);
      }
      root.add("sectors", sectorsArr);

      Map<String, List<LoadoutPresetDef>> presets = data.allLoadoutPresets();
      if (!presets.isEmpty()) {
         JsonObject lpObj = new JsonObject();
         for (Map.Entry<String, List<LoadoutPresetDef>> e : presets.entrySet()) {
            JsonArray arr = new JsonArray();
            for (LoadoutPresetDef def : e.getValue()) {
               arr.add(writeLoadoutPreset(def));
            }
            lpObj.add(e.getKey(), arr);
         }
         root.add("loadout_presets", lpObj);
      }

      return PRETTY.toJson(root) + "\n";
   }

   public static String defaultTemplateJson() {
      BattlefieldData sample = new BattlefieldData();
      sample.setMapName("示例战场地图");
      sample.setFactionNames(new FactionNames("蓝方联军", "红方纵队"));
      sample.setTickets(300);
      sample.setBase(Faction.ALPHA, new BattlefieldData.BaseSpawn(0.5, 65.0, -80.5, 0.0F, 0.0F));
      sample.setBase(Faction.BRAVO, new BattlefieldData.BaseSpawn(0.5, 65.0, 80.5, 180.0F, 0.0F));
      ControlPointDef a = new ControlPointDef(0, new BlockPos(0, 64, 0), 10, 5, "A");
      sample.importPoint(a);
      sample.addSector(new Sector(0, List.of(0), "中央阵地"));
      return write(sample);
   }

   private static void readBase(JsonObject bases, String key, Faction faction, BattlefieldData data, List<String> errors) {
      JsonElement el = bases.has(key) ? bases.get(key) : bases.get(key.toUpperCase(Locale.ROOT));
      if (el == null || el.isJsonNull()) {
         return;
      }
      String path = "bases." + key;
      if (!el.isJsonObject()) {
         errors.add(path + " 必须是对象 {x, y, z, yaw, pitch}");
         return;
      }
      JsonObject obj = el.getAsJsonObject();
      Double x = reqDouble(obj, "x", path, errors);
      Double y = reqDouble(obj, "y", path, errors);
      Double z = reqDouble(obj, "z", path, errors);
      float yaw = (float) optDouble(obj, "yaw", 0.0);
      float pitch = (float) optDouble(obj, "pitch", 0.0);
      if (x != null && y != null && z != null) {
         data.setBase(faction, new BattlefieldData.BaseSpawn(x, y, z, yaw, pitch));
      }
   }

   private static JsonObject writeBase(BattlefieldData.BaseSpawn base) {
      JsonObject obj = new JsonObject();
      obj.addProperty("x", base.x());
      obj.addProperty("y", base.y());
      obj.addProperty("z", base.z());
      obj.addProperty("yaw", base.yaw());
      obj.addProperty("pitch", base.pitch());
      return obj;
   }

   @Nullable
   private static ControlPointDef readPoint(JsonObject obj, int fallbackId, String path, List<String> errors) {
      Integer id = optInt(obj, "id", errors);
      int pointId = id != null && id >= 0 ? id : fallbackId;
      BlockPos pos = readPos(obj.get("pos"), path + ".pos", errors);
      if (pos == null) {
         return null;
      }

      Integer radiusObj = optInt(obj, "radius", errors);
      int radius = radiusObj == null ? 8 : Math.max(1, Math.min(64, radiusObj));
      Integer heightObj = optInt(obj, "height", errors);
      int height = heightObj == null ? 4 : Math.max(1, Math.min(64, heightObj));
      String name = optString(obj, "name");
      ControlPointDef def = new ControlPointDef(pointId, pos, radius, height, name);

      if (obj.has("marker_scale") && obj.get("marker_scale").isJsonPrimitive()) {
         def.setMarkerScale(obj.get("marker_scale").getAsDouble());
      }
      if (obj.has("marker_distance") && obj.get("marker_distance").isJsonPrimitive()) {
         def.setMarkerDistance(obj.get("marker_distance").getAsInt());
      }
      if (obj.has("marker_offset") && obj.get("marker_offset").isJsonArray()) {
         JsonArray off = obj.getAsJsonArray("marker_offset");
         if (off.size() == 3) {
            def.setMarkerOffset(off.get(0).getAsDouble(), off.get(1).getAsDouble(), off.get(2).getAsDouble());
         }
      }
      if (obj.has("boundary") && !obj.get("boundary").isJsonNull()) {
         List<BlockPos> boundary = readPosList(obj.get("boundary"), path + ".boundary", errors);
         if (!boundary.isEmpty()) {
            def.setBoundary(boundary);
         }
      }

      return def;
   }

   private static JsonObject writePoint(ControlPointDef def) {
      JsonObject obj = new JsonObject();
      obj.addProperty("id", def.pointId());
      obj.addProperty("name", def.name());
      obj.add("pos", writePos(def.pos()));
      obj.addProperty("radius", def.radius());
      obj.addProperty("height", def.height());
      obj.addProperty("marker_scale", def.markerScale());
      obj.addProperty("marker_distance", def.markerDistance());
      JsonArray off = new JsonArray();
      off.add(def.markerOffsetX());
      off.add(def.markerOffsetY());
      off.add(def.markerOffsetZ());
      obj.add("marker_offset", off);
      if (!def.boundary().isEmpty()) {
         obj.add("boundary", writePosList(def.boundary()));
      }
      return obj;
   }

   private static void readLoadoutPresets(JsonObject lpObj, BattlefieldData data, List<String> errors) {
      for (Map.Entry<String, JsonElement> entry : lpObj.entrySet()) {
         String key = entry.getKey();
         int sep = key.indexOf('#');
         if (sep <= 0 || sep >= key.length() - 1) {
            errors.add("loadout_presets 键格式非法（应为 FACTION#class）: " + key);
            continue;
         }
         Faction faction;
         try {
            faction = Faction.valueOf(key.substring(0, sep).toUpperCase(Locale.ROOT));
         } catch (IllegalArgumentException e) {
            errors.add("loadout_presets 未知阵营: " + key);
            continue;
         }
         SoldierClass soldierClass = SoldierClass.byId(key.substring(sep + 1));
         if (soldierClass == null) {
            errors.add("loadout_presets 未知兵种: " + key);
            continue;
         }
         if (!entry.getValue().isJsonArray()) {
            errors.add("loadout_presets." + key + " 必须是数组");
            continue;
         }
         List<LoadoutPresetDef> defs = new ArrayList<>();
         for (JsonElement el : entry.getValue().getAsJsonArray()) {
            if (!el.isJsonObject()) {
               continue;
            }
            defs.add(readLoadoutPreset(el.getAsJsonObject()));
         }
         data.putLoadoutPresets(faction, soldierClass, defs);
      }
   }

   private static LoadoutPresetDef readLoadoutPreset(JsonObject obj) {
      String id = optString(obj, "id");
      String name = optString(obj, "name");
      Map<LoadoutSlot, String> slots = new EnumMap<>(LoadoutSlot.class);
      if (obj.has("slots") && obj.get("slots").isJsonObject()) {
         for (Map.Entry<String, JsonElement> e : obj.getAsJsonObject("slots").entrySet()) {
            LoadoutSlot slot = LoadoutSlot.byId(e.getKey());
            if (slot != null && e.getValue().isJsonPrimitive() && !e.getValue().getAsString().isBlank()) {
               slots.put(slot, e.getValue().getAsString());
            }
         }
      }
      Map<LoadoutSlot, Integer> ammo = new EnumMap<>(LoadoutSlot.class);
      if (obj.has("ammo") && obj.get("ammo").isJsonObject()) {
         for (Map.Entry<String, JsonElement> e : obj.getAsJsonObject("ammo").entrySet()) {
            LoadoutSlot slot = LoadoutSlot.byId(e.getKey());
            if (slot != null && e.getValue().isJsonPrimitive() && ((JsonPrimitive) e.getValue()).isNumber()) {
               int v = e.getValue().getAsInt();
               if (v > 0) {
                  ammo.put(slot, v);
               }
            }
         }
      }
      Map<LoadoutSlot, String> gunNbt = new EnumMap<>(LoadoutSlot.class);
      if (obj.has("gun_nbt") && obj.get("gun_nbt").isJsonObject()) {
         for (Map.Entry<String, JsonElement> e : obj.getAsJsonObject("gun_nbt").entrySet()) {
            LoadoutSlot slot = LoadoutSlot.byId(e.getKey());
            if (slot != null && e.getValue().isJsonPrimitive() && !e.getValue().getAsString().isBlank()) {
               gunNbt.put(slot, e.getValue().getAsString());
            }
         }
      }
      Map<LoadoutSlot, String> slotNames = new EnumMap<>(LoadoutSlot.class);
      if (obj.has("slot_names") && obj.get("slot_names").isJsonObject()) {
         for (Map.Entry<String, JsonElement> e : obj.getAsJsonObject("slot_names").entrySet()) {
            LoadoutSlot slot = LoadoutSlot.byId(e.getKey());
            if (slot != null && e.getValue().isJsonPrimitive() && !e.getValue().getAsString().isBlank()) {
               slotNames.put(slot, e.getValue().getAsString());
            }
         }
      }
      LoadoutPresetDef.ArmorSet armor = LoadoutPresetDef.ArmorSet.EMPTY;
      if (obj.has("armor") && obj.get("armor").isJsonObject()) {
         JsonObject a = obj.getAsJsonObject("armor");
         armor = LoadoutPresetDef.ArmorSet.of(optString(a, "helmet"), optString(a, "chest"), optString(a, "legs"), optString(a, "boots"));
      }
      return new LoadoutPresetDef(id == null ? "lp_default" : id, name == null ? "默认配装" : name, slots, ammo, gunNbt, slotNames, armor);
   }

   private static JsonObject writeLoadoutPreset(LoadoutPresetDef def) {
      JsonObject obj = new JsonObject();
      obj.addProperty("id", def.id());
      obj.addProperty("name", def.displayName());
      JsonObject slots = new JsonObject();
      for (Map.Entry<LoadoutSlot, String> e : def.slots().entrySet()) {
         slots.addProperty(e.getKey().id(), e.getValue());
      }
      obj.add("slots", slots);
      if (!def.ammo().isEmpty()) {
         JsonObject ammo = new JsonObject();
         for (Map.Entry<LoadoutSlot, Integer> e : def.ammo().entrySet()) {
            ammo.addProperty(e.getKey().id(), e.getValue());
         }
         obj.add("ammo", ammo);
      }
      if (!def.gunNbt().isEmpty()) {
         JsonObject nbt = new JsonObject();
         for (Map.Entry<LoadoutSlot, String> e : def.gunNbt().entrySet()) {
            nbt.addProperty(e.getKey().id(), e.getValue());
         }
         obj.add("gun_nbt", nbt);
      }
      if (!def.slotNames().isEmpty()) {
         JsonObject names = new JsonObject();
         for (Map.Entry<LoadoutSlot, String> e : def.slotNames().entrySet()) {
            names.addProperty(e.getKey().id(), e.getValue());
         }
         obj.add("slot_names", names);
      }
      if (!def.armor().isEmpty()) {
         JsonObject armor = new JsonObject();
         if (def.armor().helmet() != null) armor.addProperty("helmet", def.armor().helmet());
         if (def.armor().chest() != null) armor.addProperty("chest", def.armor().chest());
         if (def.armor().legs() != null) armor.addProperty("legs", def.armor().legs());
         if (def.armor().boots() != null) armor.addProperty("boots", def.armor().boots());
         obj.add("armor", armor);
      }
      return obj;
   }

   @Nullable
   private static BlockPos readPos(@Nullable JsonElement el, String path, List<String> errors) {
      if (el == null || el.isJsonNull()) {
         errors.add(path + " 不能为空");
         return null;
      }
      if (el.isJsonArray()) {
         JsonArray arr = el.getAsJsonArray();
         if (arr.size() == 3 && arr.get(0).isJsonPrimitive() && arr.get(1).isJsonPrimitive() && arr.get(2).isJsonPrimitive()) {
            return new BlockPos(arr.get(0).getAsInt(), arr.get(1).getAsInt(), arr.get(2).getAsInt());
         }
      } else if (el.isJsonObject()) {
         JsonObject o = el.getAsJsonObject();
         if (o.has("x") && o.has("y") && o.has("z")) {
            return new BlockPos(o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt());
         }
      }
      errors.add(path + " 必须是 [x, y, z] 或 {x, y, z}");
      return null;
   }

   private static JsonArray writePos(BlockPos pos) {
      JsonArray arr = new JsonArray();
      arr.add(pos.getX());
      arr.add(pos.getY());
      arr.add(pos.getZ());
      return arr;
   }

   private static List<BlockPos> readPosList(JsonElement el, String path, List<String> errors) {
      List<BlockPos> out = new ArrayList<>();
      if (!el.isJsonArray()) {
         errors.add(path + " 必须是坐标数组");
         return out;
      }
      JsonArray arr = el.getAsJsonArray();
      for (int i = 0; i < arr.size(); i++) {
         BlockPos pos = readPos(arr.get(i), path + "[" + i + "]", errors);
         if (pos != null) {
            out.add(pos);
         }
      }
      return out;
   }

   private static JsonArray writePosList(List<BlockPos> list) {
      JsonArray arr = new JsonArray();
      for (BlockPos pos : list) {
         arr.add(writePos(pos));
      }
      return arr;
   }

   @Nullable
   private static String optString(JsonObject obj, String... keys) {
      for (String k : keys) {
         JsonElement el = obj.get(k);
         if (el != null && el.isJsonPrimitive()) {
            return el.getAsString();
         }
      }
      return null;
   }

   @Nullable
   private static Integer optInt(JsonObject obj, String key, List<String> errors, String... aliases) {
      List<String> keys = new ArrayList<>(1 + aliases.length);
      keys.add(key);
      for (String a : aliases) {
         keys.add(a);
      }
      for (String k : keys) {
         JsonElement el = obj.get(k);
         if (el == null || el.isJsonNull()) {
            continue;
         }
         if (el.isJsonPrimitive() && ((JsonPrimitive) el).isNumber()) {
            double v = el.getAsDouble();
            if (v == Math.rint(v)) {
               return (int) v;
            }
         }
         errors.add(k + " 必须是整数");
         return null;
      }
      return null;
   }

   @Nullable
   private static Boolean optBool(JsonObject obj, String... keys) {
      for (String k : keys) {
         JsonElement el = obj.get(k);
         if (el != null && el.isJsonPrimitive() && ((JsonPrimitive) el).isBoolean()) {
            return el.getAsBoolean();
         }
      }
      return null;
   }

   @Nullable
   private static Double reqDouble(JsonObject obj, String key, String path, List<String> errors) {
      JsonElement el = obj.get(key);
      if (el != null && el.isJsonPrimitive() && ((JsonPrimitive) el).isNumber()) {
         return el.getAsDouble();
      }
      errors.add(path + "." + key + " 必须是数值");
      return null;
   }

   private static double optDouble(JsonObject obj, String key, double fallback) {
      JsonElement el = obj.get(key);
      return el != null && el.isJsonPrimitive() && ((JsonPrimitive) el).isNumber() ? el.getAsDouble() : fallback;
   }
}

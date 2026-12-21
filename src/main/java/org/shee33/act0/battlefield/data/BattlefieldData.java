package org.shee33.act0.battlefield.data;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.shee33.act0.battlefield.core.BattleArea;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.FactionNames;
import org.shee33.act0.battlefield.core.MatchCapacity;
import org.shee33.act0.battlefield.core.Polygon2D;
import org.shee33.act0.battlefield.core.Sector;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;

public final class BattlefieldData extends SavedData {
   public static final String NAME = "act0_battlefield";
   private final Map<Long, ControlPointDef> points = new LinkedHashMap<>();
   private final Map<Integer, Sector> sectors = new LinkedHashMap<>();
   @Nullable
   private BattlefieldData.BaseSpawn alphaBase;
   @Nullable
   private BattlefieldData.BaseSpawn bravoBase;
   private BattleArea area = BattleArea.EMPTY;
   private List<BlockPos> areaBoundary = List.of();
   @Nullable
   private Polygon2D areaPolygonCache;
   private final Map<String, CompoundTag> presets = new LinkedHashMap<>();
   private String mapName = "";
   private final Map<String, List<LoadoutPresetDef>> loadoutPresets = new LinkedHashMap<>();
   private int tickets;
   @Nullable
   private BattlefieldData.ReturnPoint returnPoint;
   private FactionNames factionNames = FactionNames.LEGACY;
   private int minPlayersToStart;
   private int maxPlayers;
   private boolean vanillaHudMode;
   private boolean pointZoneHud = true;
   private static final String KEY_LOADOUT_PRESETS = "loadoutPresets";
   private static final String KEY_PRESET_ID = "id";
   private static final String KEY_PRESET_NAME = "name";
   private static final String KEY_PRESET_SLOTS = "slots";
   private static final String KEY_PRESET_AMMO = "ammo";
   private static final String KEY_PRESET_GUN_NBT = "gunNbt";
   private static final String KEY_PRESET_SLOT_NAMES = "slotNames";
   private static final String KEY_PRESET_ARMOR = "armor";

   public static BattlefieldData get(ServerLevel level) {
      return (BattlefieldData)level.getDataStorage().computeIfAbsent(BattlefieldData::load, BattlefieldData::new, "act0_battlefield");
   }

   public ControlPointDef addPoint(BlockPos pos) {
      long key = pos.asLong();
      ControlPointDef existing = this.points.get(key);
      if (existing != null) {
         return existing;
      }

      int id = this.nextPointId();
      ControlPointDef def = ControlPointDef.placed(id, pos);
      this.points.put(key, def);
      this.setDirty();
      return def;
   }

   public void removePoint(BlockPos pos) {
      if (this.points.remove(pos.asLong()) != null) {
         this.setDirty();
      }
   }

   @Nullable
   public ControlPointDef pointAt(BlockPos pos) {
      return this.points.get(pos.asLong());
   }

   @Nullable
   public ControlPointDef pointById(int id) {
      for (ControlPointDef def : this.points.values()) {
         if (def.pointId() == id) {
            return def;
         }
      }

      return null;
   }

   public List<ControlPointDef> points() {
      return new ArrayList<>(this.points.values());
   }

   private int nextPointId() {
      int id = 0;

      while (this.pointById(id) != null) {
         id++;
      }

      return id;
   }

   public void addSector(Sector sector) {
      this.sectors.put(sector.id(), sector);
      this.setDirty();
   }

   public void removeSector(int id) {
      if (this.sectors.remove(id) != null) {
         this.setDirty();
      }
   }

   public List<Sector> sectors() {
      return this.sectors.values().stream().sorted(Comparator.comparingInt(Sector::id)).toList();
   }

   @Nullable
   public Sector sectorById(int id) {
      return this.sectors.get(id);
   }

   public void setBase(Faction faction, BattlefieldData.BaseSpawn spawn) {
      if (faction == Faction.ALPHA) {
         this.alphaBase = spawn;
      } else {
         this.bravoBase = spawn;
      }

      this.setDirty();
   }

   @Nullable
   public BattlefieldData.BaseSpawn base(Faction faction) {
      return faction == Faction.ALPHA ? this.alphaBase : this.bravoBase;
   }

   public void setMapName(String name) {
      this.mapName = name != null ? name : "";
      this.setDirty();
   }

   public String mapName() {
      return this.mapName;
   }

   public void setFactionNames(FactionNames names) {
      this.factionNames = names != null ? names : FactionNames.LEGACY;
      this.setDirty();
   }

   public FactionNames factionNames() {
      return this.factionNames;
   }

   public void setMinPlayersToStart(int value) {
      this.minPlayersToStart = Math.max(0, value);
      this.setDirty();
   }

   public int minPlayersToStartRaw() {
      return this.minPlayersToStart;
   }

   public void setMaxPlayers(int value) {
      this.maxPlayers = Math.max(0, value);
      this.setDirty();
   }

   public int maxPlayersRaw() {
      return this.maxPlayers;
   }

   public boolean vanillaHudMode() {
      return this.vanillaHudMode;
   }

   public void setVanillaHudMode(boolean vanilla) {
      this.vanillaHudMode = vanilla;
      this.setDirty();
   }

   public boolean pointZoneHud() {
      return this.pointZoneHud;
   }

   public void setPointZoneHud(boolean enabled) {
      this.pointZoneHud = enabled;
      this.setDirty();
   }

   public int effectiveMinPlayers(int globalDefault) {
      return MatchCapacity.resolve(this.minPlayersToStart, globalDefault);
   }

   public int effectiveMaxPlayers(int globalDefault) {
      return MatchCapacity.resolve(this.maxPlayers, globalDefault);
   }

   public void setTickets(int value) {
      this.tickets = Math.max(0, value);
      this.setDirty();
   }

   public int ticketsRaw() {
      return this.tickets;
   }

   public boolean hasTickets() {
      return this.tickets > 0;
   }

   public void setReturnPoint(@Nullable BattlefieldData.ReturnPoint point) {
      this.returnPoint = point;
      this.setDirty();
   }

   @Nullable
   public BattlefieldData.ReturnPoint returnPoint() {
      return this.returnPoint;
   }

   public boolean isConquestReady() {
      return !this.points.isEmpty() && this.alphaBase != null && this.bravoBase != null && this.tickets > 0;
   }

   public boolean isBreakthroughReady() {
      return this.isConquestReady() && !this.sectors.isEmpty();
   }

   public void setArea(@Nullable BattleArea area) {
      this.area = area != null && !area.isEmpty() ? area : BattleArea.EMPTY;
      this.setDirty();
   }

   public BattleArea areaOverride() {
      return this.area;
   }

   public BattleArea mapViewArea() {
      return this.effectiveArea().union(this.derivedPointArea());
   }

   private BattleArea derivedPointArea() {
      List<double[]> pts = new ArrayList<>();
      if (this.alphaBase != null) {
         pts.add(new double[]{this.alphaBase.x(), this.alphaBase.y(), this.alphaBase.z()});
      }

      if (this.bravoBase != null) {
         pts.add(new double[]{this.bravoBase.x(), this.bravoBase.y(), this.bravoBase.z()});
      }

      for (ControlPointDef def : this.points.values()) {
         pts.add(new double[]{def.pos().getX() + 0.5, def.pos().getY() + 0.5, def.pos().getZ() + 0.5});
      }

      return BattleArea.derive(pts, 16.0);
   }

   public BattleArea effectiveArea() {
      return this.area.isSet() ? this.area : this.derivedPointArea();
   }

   public List<BlockPos> areaBoundary() {
      return List.copyOf(this.areaBoundary);
   }

   public boolean hasAreaBoundary() {
      return this.areaBoundary.size() >= 3;
   }

   public void setAreaBoundary(@Nullable List<BlockPos> vertices) {
      this.areaBoundary = vertices == null ? List.of() : List.copyOf(vertices);
      this.areaPolygonCache = null;
      this.setDirty();
   }

   public void clearAreaBoundary() {
      this.setAreaBoundary(null);
   }

   @Nullable
   public Polygon2D areaPolygon() {
      if (!this.hasAreaBoundary()) {
         return null;
      }

      if (this.areaPolygonCache == null) {
         List<double[]> verts = new ArrayList<>(this.areaBoundary.size());

         for (BlockPos p : this.areaBoundary) {
            verts.add(new double[]{p.getX() + 0.5, p.getZ() + 0.5});
         }

         this.areaPolygonCache = Polygon2D.of(verts);
      }

      return this.areaPolygonCache;
   }

   public boolean containsInArea(double x, double y, double z) {
      return this.effectiveArea().contains(x, y, z, this.areaPolygon());
   }

   public void savePreset(String name, CompoundTag tag) {
      if (name != null && !name.isBlank() && tag != null) {
         this.presets.put(name, tag.copy());
         this.setDirty();
      }
   }

   @Nullable
   public CompoundTag loadPreset(String name) {
      CompoundTag t = this.presets.get(name);
      return t == null ? null : t.copy();
   }

   public List<String> listPresets() {
      return new ArrayList<>(this.presets.keySet());
   }

   public void deletePreset(String name) {
      if (this.presets.remove(name) != null) {
         this.setDirty();
      }
   }

   public void clearAll() {
      this.points.clear();
      this.alphaBase = null;
      this.bravoBase = null;
      this.area = BattleArea.EMPTY;
      this.areaBoundary = List.of();
      this.areaPolygonCache = null;
      this.setDirty();
   }

   public void importPoint(ControlPointDef def) {
      this.points.put(def.pos().asLong(), def);
      this.setDirty();
   }

   /** 深拷贝当前地图配置快照，用于在冻结配置与动态挂载的战斗/编辑维度之间同步数据。 */
   public BattlefieldData copy() {
      return load(this.save(new CompoundTag()));
   }

   /** 用来源配置完整覆盖当前维度的 BattlefieldData 并标脏。 */
   public void copyFrom(BattlefieldData source) {
      BattlefieldData cloned = source.copy();
      this.points.clear();
      this.points.putAll(cloned.points);
      this.sectors.clear();
      this.sectors.putAll(cloned.sectors);
      this.alphaBase = cloned.alphaBase;
      this.bravoBase = cloned.bravoBase;
      this.area = cloned.area;
      this.areaBoundary = cloned.areaBoundary;
      this.areaPolygonCache = null;
      this.presets.clear();
      this.presets.putAll(cloned.presets);
      this.mapName = cloned.mapName;
      this.loadoutPresets.clear();
      this.loadoutPresets.putAll(cloned.loadoutPresets);
      this.tickets = cloned.tickets;
      this.returnPoint = cloned.returnPoint;
      this.factionNames = cloned.factionNames;
      this.minPlayersToStart = cloned.minPlayersToStart;
      this.maxPlayers = cloned.maxPlayers;
      this.vanillaHudMode = cloned.vanillaHudMode;
      this.pointZoneHud = cloned.pointZoneHud;
      this.setDirty();
   }

   public Map<String, List<LoadoutPresetDef>> allLoadoutPresets() {
      Map<String, List<LoadoutPresetDef>> copy = new LinkedHashMap<>();
      for (Entry<String, List<LoadoutPresetDef>> e : this.loadoutPresets.entrySet()) {
         copy.put(e.getKey(), List.copyOf(e.getValue()));
      }

      return copy;
   }

   public void putLoadoutPresets(Faction faction, SoldierClass soldierClass, List<LoadoutPresetDef> defs) {
      String key = presetKey(faction, soldierClass);
      if (defs == null || defs.isEmpty()) {
         this.loadoutPresets.remove(key);
      } else {
         this.loadoutPresets.put(key, new ArrayList<>(defs));
      }

      this.setDirty();
   }

   private static String presetKey(Faction faction, SoldierClass soldierClass) {
      return faction.name() + "#" + soldierClass.id();
   }

   public List<LoadoutPresetDef> presetsFor(Faction faction, SoldierClass soldierClass) {
      List<LoadoutPresetDef> list = this.loadoutPresets.get(presetKey(faction, soldierClass));
      return list == null ? List.of() : List.copyOf(list);
   }

   @Nullable
   public LoadoutPresetDef preset(Faction faction, SoldierClass soldierClass, String id) {
      for (LoadoutPresetDef p : this.presetsFor(faction, soldierClass)) {
         if (p.id().equals(id)) {
            return p;
         }
      }

      return null;
   }

   public LoadoutPresetDef createPreset(Faction faction, SoldierClass soldierClass, String displayName) {
      String id = "lp_" + UUID.randomUUID().toString().substring(0, 8);
      LoadoutPresetDef def = new LoadoutPresetDef(id, displayName, Map.of(), Map.of(), Map.of(), Map.of(), LoadoutPresetDef.ArmorSet.EMPTY);
      String key = presetKey(faction, soldierClass);
      this.loadoutPresets.computeIfAbsent(key, k -> new ArrayList<>()).add(def);
      this.setDirty();
      return def;
   }

   public void savePresetDef(Faction faction, SoldierClass soldierClass, LoadoutPresetDef def) {
      String key = presetKey(faction, soldierClass);
      List<LoadoutPresetDef> list = this.loadoutPresets.computeIfAbsent(key, k -> new ArrayList<>());

      for (int i = 0; i < list.size(); i++) {
         if (list.get(i).id().equals(def.id())) {
            list.set(i, def);
            this.setDirty();
            return;
         }
      }

      list.add(def);
      this.setDirty();
   }

   public boolean deletePresetDef(Faction faction, SoldierClass soldierClass, String id) {
      String key = presetKey(faction, soldierClass);
      List<LoadoutPresetDef> list = this.loadoutPresets.get(key);
      if (list == null) {
         return false;
      }

      boolean removed = list.removeIf(p -> p.id().equals(id));
      if (removed) {
         if (list.isEmpty()) {
            this.loadoutPresets.remove(key);
         }

         this.setDirty();
      }

      return removed;
   }

   private static CompoundTag savePresetDef(LoadoutPresetDef def) {
      CompoundTag t = new CompoundTag();
      t.putString("id", def.id());
      t.putString("name", def.displayName());
      CompoundTag slots = new CompoundTag();

      for (Entry<LoadoutSlot, String> e : def.slots().entrySet()) {
         slots.putString(e.getKey().id(), e.getValue());
      }

      t.put("slots", slots);
      CompoundTag ammo = new CompoundTag();

      for (Entry<LoadoutSlot, Integer> e : def.ammo().entrySet()) {
         ammo.putInt(e.getKey().id(), e.getValue());
      }

      t.put("ammo", ammo);
      CompoundTag gunNbt = new CompoundTag();

      for (Entry<LoadoutSlot, String> e : def.gunNbt().entrySet()) {
         gunNbt.putString(e.getKey().id(), e.getValue());
      }

      t.put("gunNbt", gunNbt);
      CompoundTag slotNames = new CompoundTag();

      for (Entry<LoadoutSlot, String> e : def.slotNames().entrySet()) {
         slotNames.putString(e.getKey().id(), e.getValue());
      }

      t.put("slotNames", slotNames);
      CompoundTag armor = new CompoundTag();
      LoadoutPresetDef.ArmorSet a = def.armor();
      if (a.helmet() != null) {
         armor.putString("helmet", a.helmet());
      }

      if (a.chest() != null) {
         armor.putString("chest", a.chest());
      }

      if (a.legs() != null) {
         armor.putString("legs", a.legs());
      }

      if (a.boots() != null) {
         armor.putString("boots", a.boots());
      }

      t.put("armor", armor);
      return t;
   }

   private static LoadoutPresetDef loadPresetDef(CompoundTag t) {
      Map<LoadoutSlot, String> slots = new EnumMap<>(LoadoutSlot.class);
      CompoundTag slotsTag = t.getCompound("slots");

      for (String key : slotsTag.getAllKeys()) {
         LoadoutSlot slot = LoadoutSlot.byId(key);
         if (slot != null && !slotsTag.getString(key).isBlank()) {
            slots.put(slot, slotsTag.getString(key));
         }
      }

      Map<LoadoutSlot, Integer> ammo = new EnumMap<>(LoadoutSlot.class);
      CompoundTag ammoTag = t.getCompound("ammo");

      for (String key : ammoTag.getAllKeys()) {
         LoadoutSlot slot = LoadoutSlot.byId(key);
         if (slot != null && ammoTag.getInt(key) > 0) {
            ammo.put(slot, ammoTag.getInt(key));
         }
      }

      CompoundTag gunNbtTag = t.getCompound("gunNbt");
      Map<LoadoutSlot, String> gunNbt = new EnumMap<>(LoadoutSlot.class);

      for (String key : gunNbtTag.getAllKeys()) {
         LoadoutSlot slot = LoadoutSlot.byId(key);
         if (slot != null && !gunNbtTag.getString(key).isBlank()) {
            gunNbt.put(slot, gunNbtTag.getString(key));
         }
      }

      CompoundTag slotNamesTag = t.getCompound("slotNames");
      Map<LoadoutSlot, String> slotNames = new EnumMap<>(LoadoutSlot.class);

      for (String key : slotNamesTag.getAllKeys()) {
         LoadoutSlot slot = LoadoutSlot.byId(key);
         if (slot != null && !slotNamesTag.getString(key).isBlank()) {
            slotNames.put(slot, slotNamesTag.getString(key));
         }
      }

      CompoundTag armorTag = t.getCompound("armor");
      LoadoutPresetDef.ArmorSet armor = LoadoutPresetDef.ArmorSet.of(
         armorTag.getString("helmet"), armorTag.getString("chest"), armorTag.getString("legs"), armorTag.getString("boots")
      );
      return new LoadoutPresetDef(t.getString("id"), t.getString("name"), slots, ammo, gunNbt, slotNames, armor);
   }

   public CompoundTag save(CompoundTag tag) {
      ListTag list = new ListTag();

      for (ControlPointDef def : this.points.values()) {
         list.add(def.save());
      }

      tag.put("points", list);
      ListTag sectorList = new ListTag();

      for (Sector s : this.sectors.values()) {
         CompoundTag st = new CompoundTag();
         st.putInt("id", s.id());
         st.putString("name", s.displayName());
         st.putIntArray("pointIds", s.pointIds().stream().mapToInt(Integer::intValue).toArray());
         sectorList.add(st);
      }

      tag.put("sectors", sectorList);
      if (this.alphaBase != null) {
         tag.put("alphaBase", this.alphaBase.save());
      }

      if (this.bravoBase != null) {
         tag.put("bravoBase", this.bravoBase.save());
      }

      if (this.area.isSet()) {
         CompoundTag a = new CompoundTag();
         a.putDouble("minX", this.area.minX());
         a.putDouble("minY", this.area.minY());
         a.putDouble("minZ", this.area.minZ());
         a.putDouble("maxX", this.area.maxX());
         a.putDouble("maxY", this.area.maxY());
         a.putDouble("maxZ", this.area.maxZ());
         tag.put("area", a);
      }

      if (!this.areaBoundary.isEmpty()) {
         long[] arr = new long[this.areaBoundary.size()];

         for (int i = 0; i < arr.length; i++) {
            arr[i] = this.areaBoundary.get(i).asLong();
         }

         tag.putLongArray("areaBoundary", arr);
      }

      if (!this.presets.isEmpty()) {
         CompoundTag pt = new CompoundTag();

         for (Entry<String, CompoundTag> e : this.presets.entrySet()) {
            pt.put(e.getKey(), e.getValue().copy());
         }

         tag.put("presets", pt);
      }

      if (!this.loadoutPresets.isEmpty()) {
         CompoundTag lp = new CompoundTag();

         for (Entry<String, List<LoadoutPresetDef>> e : this.loadoutPresets.entrySet()) {
            ListTag presetList = new ListTag();

            for (LoadoutPresetDef def : e.getValue()) {
               presetList.add(savePresetDef(def));
            }

            lp.put(e.getKey(), presetList);
         }

         tag.put("loadoutPresets", lp);
      }

      if (this.minPlayersToStart > 0) {
         tag.putInt("minPlayersToStart", this.minPlayersToStart);
      }

      if (this.maxPlayers > 0) {
         tag.putInt("maxPlayers", this.maxPlayers);
      }

      if (this.vanillaHudMode) {
         tag.putBoolean("vanillaHudMode", true);
      }

      if (!this.pointZoneHud) {
         tag.putBoolean("pointZoneHud", false);
      }

      if (this.tickets > 0) {
         tag.putInt("tickets", this.tickets);
      }

      if (this.returnPoint != null) {
         tag.put("returnPoint", this.returnPoint.save());
      }

      if (!this.mapName.isEmpty()) {
         tag.putString("mapName", this.mapName);
      }

      tag.putString("factionAlpha", this.factionNames.alpha());
      tag.putString("factionBravo", this.factionNames.bravo());
      return tag;
   }

   public static BattlefieldData load(CompoundTag tag) {
      BattlefieldData data = new BattlefieldData();
      ListTag list = tag.getList("points", 10);

      for (int i = 0; i < list.size(); i++) {
         ControlPointDef def = ControlPointDef.load(list.getCompound(i));
         data.points.put(def.pos().asLong(), def);
      }

      ListTag sectorList = tag.getList("sectors", 10);

      for (int i = 0; i < sectorList.size(); i++) {
         CompoundTag st = sectorList.getCompound(i);
         int[] arr = st.getIntArray("pointIds");
         Sector sector = new Sector(st.getInt("id"), Arrays.stream(arr).boxed().toList(), st.getString("name"));
         data.sectors.put(sector.id(), sector);
      }

      if (tag.contains("alphaBase")) {
         data.alphaBase = BattlefieldData.BaseSpawn.load(tag.getCompound("alphaBase"));
      }

      if (tag.contains("bravoBase")) {
         data.bravoBase = BattlefieldData.BaseSpawn.load(tag.getCompound("bravoBase"));
      }

      if (tag.contains("area")) {
         CompoundTag a = tag.getCompound("area");
         data.area = new BattleArea(
            a.getDouble("minX"), a.getDouble("minY"), a.getDouble("minZ"), a.getDouble("maxX"), a.getDouble("maxY"), a.getDouble("maxZ")
         );
      }

      if (tag.contains("areaBoundary")) {
         long[] arr = tag.getLongArray("areaBoundary");
         List<BlockPos> verts = new ArrayList<>(arr.length);

         for (long l : arr) {
            verts.add(BlockPos.of(l));
         }

         data.areaBoundary = List.copyOf(verts);
      }

      if (tag.contains("presets")) {
         CompoundTag pt = tag.getCompound("presets");

         for (String key : pt.getAllKeys()) {
            data.presets.put(key, pt.getCompound(key).copy());
         }
      }

      if (tag.contains("loadoutPresets")) {
         CompoundTag lp = tag.getCompound("loadoutPresets");

         for (String key : lp.getAllKeys()) {
            ListTag presetList = lp.getList(key, 10);
            List<LoadoutPresetDef> defs = new ArrayList<>();

            for (int i = 0; i < presetList.size(); i++) {
               defs.add(loadPresetDef(presetList.getCompound(i)));
            }

            data.loadoutPresets.put(key, defs);
         }
      }

      data.minPlayersToStart = Math.max(0, tag.getInt("minPlayersToStart"));
      data.maxPlayers = Math.max(0, tag.getInt("maxPlayers"));
      data.vanillaHudMode = tag.getBoolean("vanillaHudMode");
      data.pointZoneHud = !tag.contains("pointZoneHud") || tag.getBoolean("pointZoneHud");
      data.tickets = Math.max(0, tag.getInt("tickets"));
      if (tag.contains("returnPoint")) {
         data.returnPoint = BattlefieldData.ReturnPoint.load(tag.getCompound("returnPoint"));
      }

      if (tag.contains("mapName")) {
         data.mapName = tag.getString("mapName");
      }

      data.factionNames = FactionNames.sanitize(tag.getString("factionAlpha"), tag.getString("factionBravo"));
      return data;
   }

   public record BaseSpawn(double x, double y, double z, float yaw, float pitch) {
      public CompoundTag save() {
         CompoundTag t = new CompoundTag();
         t.putDouble("x", this.x);
         t.putDouble("y", this.y);
         t.putDouble("z", this.z);
         t.putFloat("yaw", this.yaw);
         t.putFloat("pitch", this.pitch);
         return t;
      }

      public static BattlefieldData.BaseSpawn load(CompoundTag t) {
         return new BattlefieldData.BaseSpawn(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getFloat("yaw"), t.getFloat("pitch"));
      }
   }

   public record ReturnPoint(String dimension, double x, double y, double z, float yaw, float pitch) {
      public CompoundTag save() {
         CompoundTag t = new CompoundTag();
         t.putString("dimension", this.dimension);
         t.putDouble("x", this.x);
         t.putDouble("y", this.y);
         t.putDouble("z", this.z);
         t.putFloat("yaw", this.yaw);
         t.putFloat("pitch", this.pitch);
         return t;
      }

      public static BattlefieldData.ReturnPoint load(CompoundTag t) {
         return new BattlefieldData.ReturnPoint(
            t.getString("dimension"), t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getFloat("yaw"), t.getFloat("pitch")
         );
      }
   }
}

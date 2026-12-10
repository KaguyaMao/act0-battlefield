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
      return (BattlefieldData)level.m_8895_().m_164861_(BattlefieldData::load, BattlefieldData::new, "act0_battlefield");
   }

   public ControlPointDef addPoint(BlockPos pos) {
      long key = pos.m_121878_();
      ControlPointDef existing = this.points.get(key);
      if (existing != null) {
         return existing;
      }

      int id = this.nextPointId();
      ControlPointDef def = ControlPointDef.placed(id, pos);
      this.points.put(key, def);
      this.m_77762_();
      return def;
   }

   public void removePoint(BlockPos pos) {
      if (this.points.remove(pos.m_121878_()) != null) {
         this.m_77762_();
      }
   }

   @Nullable
   public ControlPointDef pointAt(BlockPos pos) {
      return this.points.get(pos.m_121878_());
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
      this.m_77762_();
   }

   public void removeSector(int id) {
      if (this.sectors.remove(id) != null) {
         this.m_77762_();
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

      this.m_77762_();
   }

   @Nullable
   public BattlefieldData.BaseSpawn base(Faction faction) {
      return faction == Faction.ALPHA ? this.alphaBase : this.bravoBase;
   }

   public void setMapName(String name) {
      this.mapName = name != null ? name : "";
      this.m_77762_();
   }

   public String mapName() {
      return this.mapName;
   }

   public void setFactionNames(FactionNames names) {
      this.factionNames = names != null ? names : FactionNames.LEGACY;
      this.m_77762_();
   }

   public FactionNames factionNames() {
      return this.factionNames;
   }

   public void setMinPlayersToStart(int value) {
      this.minPlayersToStart = Math.max(0, value);
      this.m_77762_();
   }

   public int minPlayersToStartRaw() {
      return this.minPlayersToStart;
   }

   public void setMaxPlayers(int value) {
      this.maxPlayers = Math.max(0, value);
      this.m_77762_();
   }

   public int maxPlayersRaw() {
      return this.maxPlayers;
   }

   public boolean vanillaHudMode() {
      return this.vanillaHudMode;
   }

   public void setVanillaHudMode(boolean vanilla) {
      this.vanillaHudMode = vanilla;
      this.m_77762_();
   }

   public boolean pointZoneHud() {
      return this.pointZoneHud;
   }

   public void setPointZoneHud(boolean enabled) {
      this.pointZoneHud = enabled;
      this.m_77762_();
   }

   public int effectiveMinPlayers(int globalDefault) {
      return MatchCapacity.resolve(this.minPlayersToStart, globalDefault);
   }

   public int effectiveMaxPlayers(int globalDefault) {
      return MatchCapacity.resolve(this.maxPlayers, globalDefault);
   }

   public void setTickets(int value) {
      this.tickets = Math.max(0, value);
      this.m_77762_();
   }

   public int ticketsRaw() {
      return this.tickets;
   }

   public boolean hasTickets() {
      return this.tickets > 0;
   }

   public void setReturnPoint(@Nullable BattlefieldData.ReturnPoint point) {
      this.returnPoint = point;
      this.m_77762_();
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
      this.m_77762_();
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
         pts.add(new double[]{def.pos().m_123341_() + 0.5, def.pos().m_123342_() + 0.5, def.pos().m_123343_() + 0.5});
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
      this.m_77762_();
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
            verts.add(new double[]{p.m_123341_() + 0.5, p.m_123343_() + 0.5});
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
         this.presets.put(name, tag.m_6426_());
         this.m_77762_();
      }
   }

   @Nullable
   public CompoundTag loadPreset(String name) {
      CompoundTag t = this.presets.get(name);
      return t == null ? null : t.m_6426_();
   }

   public List<String> listPresets() {
      return new ArrayList<>(this.presets.keySet());
   }

   public void deletePreset(String name) {
      if (this.presets.remove(name) != null) {
         this.m_77762_();
      }
   }

   public void clearAll() {
      this.points.clear();
      this.alphaBase = null;
      this.bravoBase = null;
      this.area = BattleArea.EMPTY;
      this.areaBoundary = List.of();
      this.areaPolygonCache = null;
      this.m_77762_();
   }

   public void importPoint(ControlPointDef def) {
      this.points.put(def.pos().m_121878_(), def);
      this.m_77762_();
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
      this.m_77762_();
      return def;
   }

   public void savePresetDef(Faction faction, SoldierClass soldierClass, LoadoutPresetDef def) {
      String key = presetKey(faction, soldierClass);
      List<LoadoutPresetDef> list = this.loadoutPresets.computeIfAbsent(key, k -> new ArrayList<>());

      for (int i = 0; i < list.size(); i++) {
         if (list.get(i).id().equals(def.id())) {
            list.set(i, def);
            this.m_77762_();
            return;
         }
      }

      list.add(def);
      this.m_77762_();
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

         this.m_77762_();
      }

      return removed;
   }

   private static CompoundTag savePresetDef(LoadoutPresetDef def) {
      CompoundTag t = new CompoundTag();
      t.m_128359_("id", def.id());
      t.m_128359_("name", def.displayName());
      CompoundTag slots = new CompoundTag();

      for (Entry<LoadoutSlot, String> e : def.slots().entrySet()) {
         slots.m_128359_(e.getKey().id(), e.getValue());
      }

      t.m_128365_("slots", slots);
      CompoundTag ammo = new CompoundTag();

      for (Entry<LoadoutSlot, Integer> e : def.ammo().entrySet()) {
         ammo.m_128405_(e.getKey().id(), e.getValue());
      }

      t.m_128365_("ammo", ammo);
      CompoundTag gunNbt = new CompoundTag();

      for (Entry<LoadoutSlot, String> e : def.gunNbt().entrySet()) {
         gunNbt.m_128359_(e.getKey().id(), e.getValue());
      }

      t.m_128365_("gunNbt", gunNbt);
      CompoundTag slotNames = new CompoundTag();

      for (Entry<LoadoutSlot, String> e : def.slotNames().entrySet()) {
         slotNames.m_128359_(e.getKey().id(), e.getValue());
      }

      t.m_128365_("slotNames", slotNames);
      CompoundTag armor = new CompoundTag();
      LoadoutPresetDef.ArmorSet a = def.armor();
      if (a.helmet() != null) {
         armor.m_128359_("helmet", a.helmet());
      }

      if (a.chest() != null) {
         armor.m_128359_("chest", a.chest());
      }

      if (a.legs() != null) {
         armor.m_128359_("legs", a.legs());
      }

      if (a.boots() != null) {
         armor.m_128359_("boots", a.boots());
      }

      t.m_128365_("armor", armor);
      return t;
   }

   private static LoadoutPresetDef loadPresetDef(CompoundTag t) {
      Map<LoadoutSlot, String> slots = new EnumMap<>(LoadoutSlot.class);
      CompoundTag slotsTag = t.m_128469_("slots");

      for (String key : slotsTag.m_128431_()) {
         LoadoutSlot slot = LoadoutSlot.byId(key);
         if (slot != null && !slotsTag.m_128461_(key).isBlank()) {
            slots.put(slot, slotsTag.m_128461_(key));
         }
      }

      Map<LoadoutSlot, Integer> ammo = new EnumMap<>(LoadoutSlot.class);
      CompoundTag ammoTag = t.m_128469_("ammo");

      for (String key : ammoTag.m_128431_()) {
         LoadoutSlot slot = LoadoutSlot.byId(key);
         if (slot != null && ammoTag.m_128451_(key) > 0) {
            ammo.put(slot, ammoTag.m_128451_(key));
         }
      }

      CompoundTag gunNbtTag = t.m_128469_("gunNbt");
      Map<LoadoutSlot, String> gunNbt = new EnumMap<>(LoadoutSlot.class);

      for (String key : gunNbtTag.m_128431_()) {
         LoadoutSlot slot = LoadoutSlot.byId(key);
         if (slot != null && !gunNbtTag.m_128461_(key).isBlank()) {
            gunNbt.put(slot, gunNbtTag.m_128461_(key));
         }
      }

      CompoundTag slotNamesTag = t.m_128469_("slotNames");
      Map<LoadoutSlot, String> slotNames = new EnumMap<>(LoadoutSlot.class);

      for (String key : slotNamesTag.m_128431_()) {
         LoadoutSlot slot = LoadoutSlot.byId(key);
         if (slot != null && !slotNamesTag.m_128461_(key).isBlank()) {
            slotNames.put(slot, slotNamesTag.m_128461_(key));
         }
      }

      CompoundTag armorTag = t.m_128469_("armor");
      LoadoutPresetDef.ArmorSet armor = LoadoutPresetDef.ArmorSet.of(
         armorTag.m_128461_("helmet"), armorTag.m_128461_("chest"), armorTag.m_128461_("legs"), armorTag.m_128461_("boots")
      );
      return new LoadoutPresetDef(t.m_128461_("id"), t.m_128461_("name"), slots, ammo, gunNbt, slotNames, armor);
   }

   public CompoundTag m_7176_(CompoundTag tag) {
      ListTag list = new ListTag();

      for (ControlPointDef def : this.points.values()) {
         list.add(def.save());
      }

      tag.m_128365_("points", list);
      ListTag sectorList = new ListTag();

      for (Sector s : this.sectors.values()) {
         CompoundTag st = new CompoundTag();
         st.m_128405_("id", s.id());
         st.m_128359_("name", s.displayName());
         st.m_128385_("pointIds", s.pointIds().stream().mapToInt(Integer::intValue).toArray());
         sectorList.add(st);
      }

      tag.m_128365_("sectors", sectorList);
      if (this.alphaBase != null) {
         tag.m_128365_("alphaBase", this.alphaBase.save());
      }

      if (this.bravoBase != null) {
         tag.m_128365_("bravoBase", this.bravoBase.save());
      }

      if (this.area.isSet()) {
         CompoundTag a = new CompoundTag();
         a.m_128347_("minX", this.area.minX());
         a.m_128347_("minY", this.area.minY());
         a.m_128347_("minZ", this.area.minZ());
         a.m_128347_("maxX", this.area.maxX());
         a.m_128347_("maxY", this.area.maxY());
         a.m_128347_("maxZ", this.area.maxZ());
         tag.m_128365_("area", a);
      }

      if (!this.areaBoundary.isEmpty()) {
         long[] arr = new long[this.areaBoundary.size()];

         for (int i = 0; i < arr.length; i++) {
            arr[i] = this.areaBoundary.get(i).m_121878_();
         }

         tag.m_128388_("areaBoundary", arr);
      }

      if (!this.presets.isEmpty()) {
         CompoundTag pt = new CompoundTag();

         for (Entry<String, CompoundTag> e : this.presets.entrySet()) {
            pt.m_128365_(e.getKey(), e.getValue().m_6426_());
         }

         tag.m_128365_("presets", pt);
      }

      if (!this.loadoutPresets.isEmpty()) {
         CompoundTag lp = new CompoundTag();

         for (Entry<String, List<LoadoutPresetDef>> e : this.loadoutPresets.entrySet()) {
            ListTag presetList = new ListTag();

            for (LoadoutPresetDef def : e.getValue()) {
               presetList.add(savePresetDef(def));
            }

            lp.m_128365_(e.getKey(), presetList);
         }

         tag.m_128365_("loadoutPresets", lp);
      }

      if (this.minPlayersToStart > 0) {
         tag.m_128405_("minPlayersToStart", this.minPlayersToStart);
      }

      if (this.maxPlayers > 0) {
         tag.m_128405_("maxPlayers", this.maxPlayers);
      }

      if (this.vanillaHudMode) {
         tag.m_128379_("vanillaHudMode", true);
      }

      if (!this.pointZoneHud) {
         tag.m_128379_("pointZoneHud", false);
      }

      if (this.tickets > 0) {
         tag.m_128405_("tickets", this.tickets);
      }

      if (this.returnPoint != null) {
         tag.m_128365_("returnPoint", this.returnPoint.save());
      }

      if (!this.mapName.isEmpty()) {
         tag.m_128359_("mapName", this.mapName);
      }

      tag.m_128359_("factionAlpha", this.factionNames.alpha());
      tag.m_128359_("factionBravo", this.factionNames.bravo());
      return tag;
   }

   public static BattlefieldData load(CompoundTag tag) {
      BattlefieldData data = new BattlefieldData();
      ListTag list = tag.m_128437_("points", 10);

      for (int i = 0; i < list.size(); i++) {
         ControlPointDef def = ControlPointDef.load(list.m_128728_(i));
         data.points.put(def.pos().m_121878_(), def);
      }

      ListTag sectorList = tag.m_128437_("sectors", 10);

      for (int i = 0; i < sectorList.size(); i++) {
         CompoundTag st = sectorList.m_128728_(i);
         int[] arr = st.m_128465_("pointIds");
         Sector sector = new Sector(st.m_128451_("id"), Arrays.stream(arr).boxed().toList(), st.m_128461_("name"));
         data.sectors.put(sector.id(), sector);
      }

      if (tag.m_128441_("alphaBase")) {
         data.alphaBase = BattlefieldData.BaseSpawn.load(tag.m_128469_("alphaBase"));
      }

      if (tag.m_128441_("bravoBase")) {
         data.bravoBase = BattlefieldData.BaseSpawn.load(tag.m_128469_("bravoBase"));
      }

      if (tag.m_128441_("area")) {
         CompoundTag a = tag.m_128469_("area");
         data.area = new BattleArea(
            a.m_128459_("minX"), a.m_128459_("minY"), a.m_128459_("minZ"), a.m_128459_("maxX"), a.m_128459_("maxY"), a.m_128459_("maxZ")
         );
      }

      if (tag.m_128441_("areaBoundary")) {
         long[] arr = tag.m_128467_("areaBoundary");
         List<BlockPos> verts = new ArrayList<>(arr.length);

         for (long l : arr) {
            verts.add(BlockPos.m_122022_(l));
         }

         data.areaBoundary = List.copyOf(verts);
      }

      if (tag.m_128441_("presets")) {
         CompoundTag pt = tag.m_128469_("presets");

         for (String key : pt.m_128431_()) {
            data.presets.put(key, pt.m_128469_(key).m_6426_());
         }
      }

      if (tag.m_128441_("loadoutPresets")) {
         CompoundTag lp = tag.m_128469_("loadoutPresets");

         for (String key : lp.m_128431_()) {
            ListTag presetList = lp.m_128437_(key, 10);
            List<LoadoutPresetDef> defs = new ArrayList<>();

            for (int i = 0; i < presetList.size(); i++) {
               defs.add(loadPresetDef(presetList.m_128728_(i)));
            }

            data.loadoutPresets.put(key, defs);
         }
      }

      data.minPlayersToStart = Math.max(0, tag.m_128451_("minPlayersToStart"));
      data.maxPlayers = Math.max(0, tag.m_128451_("maxPlayers"));
      data.vanillaHudMode = tag.m_128471_("vanillaHudMode");
      data.pointZoneHud = !tag.m_128441_("pointZoneHud") || tag.m_128471_("pointZoneHud");
      data.tickets = Math.max(0, tag.m_128451_("tickets"));
      if (tag.m_128441_("returnPoint")) {
         data.returnPoint = BattlefieldData.ReturnPoint.load(tag.m_128469_("returnPoint"));
      }

      if (tag.m_128441_("mapName")) {
         data.mapName = tag.m_128461_("mapName");
      }

      data.factionNames = FactionNames.sanitize(tag.m_128461_("factionAlpha"), tag.m_128461_("factionBravo"));
      return data;
   }

   public record BaseSpawn(double x, double y, double z, float yaw, float pitch) {
      public CompoundTag save() {
         CompoundTag t = new CompoundTag();
         t.m_128347_("x", this.x);
         t.m_128347_("y", this.y);
         t.m_128347_("z", this.z);
         t.m_128350_("yaw", this.yaw);
         t.m_128350_("pitch", this.pitch);
         return t;
      }

      public static BattlefieldData.BaseSpawn load(CompoundTag t) {
         return new BattlefieldData.BaseSpawn(t.m_128459_("x"), t.m_128459_("y"), t.m_128459_("z"), t.m_128457_("yaw"), t.m_128457_("pitch"));
      }
   }

   public record ReturnPoint(String dimension, double x, double y, double z, float yaw, float pitch) {
      public CompoundTag save() {
         CompoundTag t = new CompoundTag();
         t.m_128359_("dimension", this.dimension);
         t.m_128347_("x", this.x);
         t.m_128347_("y", this.y);
         t.m_128347_("z", this.z);
         t.m_128350_("yaw", this.yaw);
         t.m_128350_("pitch", this.pitch);
         return t;
      }

      public static BattlefieldData.ReturnPoint load(CompoundTag t) {
         return new BattlefieldData.ReturnPoint(
            t.m_128461_("dimension"), t.m_128459_("x"), t.m_128459_("y"), t.m_128459_("z"), t.m_128457_("yaw"), t.m_128457_("pitch")
         );
      }
   }
}

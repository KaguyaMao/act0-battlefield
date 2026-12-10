package org.shee33.act0.battlefield.loadout;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.data.ArenaKey;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.data.PlayerLoadoutStore;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.ClassPresetsDto;
import org.shee33.act0.battlefield.network.DeployLoadoutDto;
import org.shee33.act0.battlefield.network.DeploySlotDto;
import org.shee33.act0.battlefield.network.FactionPresetsDto;
import org.shee33.act0.battlefield.network.LoadoutConfigDto;
import org.shee33.act0.battlefield.network.LoadoutPresetPreviewDto;

public final class LoadoutConfigService {
   private LoadoutConfigService() {
   }

   public static LoadoutConfigDto snapshot(ServerPlayer player, @Nullable String requestedMap) {
      if (player == null) {
         return LoadoutConfigDto.empty();
      }

      List<String> mapNames = ArenaKey.knownNames(player.f_8924_);
      if (mapNames.isEmpty()) {
         return LoadoutConfigDto.empty();
      }

      String mapName = ArenaKey.resolve(player.f_8924_, requestedMap);
      if (mapName == null) {
         mapName = mapNames.get(0);
      }

      ServerLevel level = ArenaKey.levelFor(player.f_8924_, mapName);
      if (level == null) {
         return LoadoutConfigDto.empty();
      }

      BattlefieldData data = BattlefieldData.get(level);
      PlayerLoadoutStore.PlayerMapSelection sel = PlayerLoadoutStore.get(player.f_8924_).selection(player.m_20148_(), mapName);
      List<FactionPresetsDto> factions = new ArrayList<>(Faction.values().length);

      for (Faction faction : Faction.values()) {
         List<ClassPresetsDto> classes = new ArrayList<>(SoldierClass.values().length);

         for (SoldierClass soldierClass : SoldierClass.values()) {
            classes.add(classPresets(data, sel, faction, soldierClass));
         }

         factions.add(new FactionPresetsDto(faction.name(), classes));
      }

      return new LoadoutConfigDto(mapNames, mapName, sel.selected().id(), Faction.ALPHA.name(), factions);
   }

   private static ClassPresetsDto classPresets(BattlefieldData data, PlayerLoadoutStore.PlayerMapSelection sel, Faction faction, SoldierClass soldierClass) {
      List<LoadoutPresetDef> defs = data.presetsFor(faction, soldierClass);
      List<LoadoutPresetPreviewDto> previews = new ArrayList<>(defs.size());

      for (LoadoutPresetDef def : defs) {
         previews.add(toPreview(def));
      }

      String selected = sel.presetId(faction, soldierClass);
      return new ClassPresetsDto(soldierClass.id(), selected != null ? selected : "", previews);
   }

   private static LoadoutPresetPreviewDto toPreview(LoadoutPresetDef def) {
      List<DeploySlotDto> slots = new ArrayList<>();

      for (LoadoutSlot slot : LoadoutPresetDef.PRESET_SLOTS) {
         String itemId = def.slot(slot);
         if (itemId != null && !itemId.isBlank()) {
            slots.add(new DeploySlotDto(slot.hotbarIndex(), itemId, def.ammoOf(slot), def.slotNameOf(slot)));
         }
      }

      LoadoutPresetDef.ArmorSet armor = def.armor();
      return new LoadoutPresetPreviewDto(
         def.id(), def.displayName(), slots, List.of(nz(armor.helmet()), nz(armor.chest()), nz(armor.legs()), nz(armor.boots()))
      );
   }

   private static String nz(@Nullable String s) {
      return s == null ? "" : s;
   }

   public static void selectPreset(
      ServerPlayer player, @Nullable String mapName, @Nullable String factionId, @Nullable String classId, @Nullable String presetId
   ) {
      if (player != null) {
         String resolvedMap = ArenaKey.resolve(player.f_8924_, mapName);
         if (resolvedMap == null) {
            resolvedMap = ArenaKey.of(player.m_284548_());
         }

         Faction faction = parseFaction(factionId);
         SoldierClass soldierClass = SoldierClass.byId(classId);
         if (resolvedMap != null
            && faction != null
            && soldierClass != null
            && BattlefieldLoadoutService.setPresetSelection(player, resolvedMap, faction, soldierClass, presetId)) {
            PlayerLoadoutStore.get(player.f_8924_).setSelectedClass(player.m_20148_(), resolvedMap, soldierClass);
         }

         BattlefieldNetwork.sendLoadoutConfig(player, snapshot(player, resolvedMap != null ? resolvedMap : mapName));
         DeployLoadoutDto deployLoadout = BattlefieldLoadoutService.readDeployLoadout(player, resolvedMap, faction);
         if (deployLoadout != null) {
            BattlefieldNetwork.sendDeployLoadout(player, deployLoadout);
         }
      }
   }

   public static void selectClass(ServerPlayer player, @Nullable String mapName, @Nullable String classId) {
      if (player != null) {
         String resolvedMap = ArenaKey.resolve(player.f_8924_, mapName);
         SoldierClass soldierClass = SoldierClass.byId(classId);
         if (resolvedMap != null && soldierClass != null) {
            PlayerLoadoutStore.get(player.f_8924_).setSelectedClass(player.m_20148_(), resolvedMap, soldierClass);
         }

         BattlefieldNetwork.sendLoadoutConfig(player, snapshot(player, resolvedMap != null ? resolvedMap : mapName));
      }
   }

   @Nullable
   private static Faction parseFaction(@Nullable String factionId) {
      if (factionId != null && !factionId.isBlank()) {
         try {
            return Faction.valueOf(factionId.trim().toUpperCase(Locale.ROOT));
         } catch (IllegalArgumentException e) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static void sendSnapshot(ServerPlayer player, @Nullable String mapName) {
      if (player != null) {
         BattlefieldNetwork.sendLoadoutConfig(player, snapshot(player, mapName));
      }
   }
}

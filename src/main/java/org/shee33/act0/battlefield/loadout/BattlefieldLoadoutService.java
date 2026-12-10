package org.shee33.act0.battlefield.loadout;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.shee33.act0.battlefield.bot.mc.BotSpawner;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.data.ArenaKey;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.data.PlayerLoadoutStore;
import org.shee33.act0.battlefield.formation.FormationClassDef;
import org.shee33.act0.battlefield.formation.SlotOption;
import org.shee33.act0.battlefield.integration.TaczGunBridge;
import org.shee33.act0.battlefield.match.MatchFormationSession;
import org.shee33.act0.battlefield.network.DeployLoadoutDto;
import org.shee33.act0.battlefield.network.DeploySlotDto;
import org.slf4j.Logger;

public final class BattlefieldLoadoutService {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final Set<String> REPORTED_BAD_ENTRIES = ConcurrentHashMap.newKeySet();
   private static final Set<String> REPORTED_NO_PRESET = ConcurrentHashMap.newKeySet();

   private BattlefieldLoadoutService() {
   }

   public static void resetDiagnostics() {
      REPORTED_BAD_ENTRIES.clear();
      REPORTED_NO_PRESET.clear();
   }

   @Nullable
   public static LoadoutPresetDef effectivePreset(ServerPlayer player, @Nullable String arenaKey, Faction faction, SoldierClass soldierClass) {
      if (player != null && faction != null && soldierClass != null) {
         List<LoadoutPresetDef> presets = presetData(player, arenaKey).presetsFor(faction, soldierClass);
         if (presets.isEmpty()) {
            return null;
         }

         String selected = PlayerLoadoutStore.get(player.server).selectedPresetId(player.getUUID(), arenaKey, faction, soldierClass);
         if (selected != null) {
            for (LoadoutPresetDef p : presets) {
               if (p.id().equals(selected)) {
                  return p;
               }
            }
         }

         return presets.get(0);
      } else {
         return null;
      }
   }

   public static DeployLoadoutDto readDeployLoadout(ServerPlayer player, @Nullable String arenaKey, Faction faction) {
      if (player == null) {
         return DeployLoadoutDto.empty();
      }

      MatchFormationSession.Resolved formation = formationLoadout(player, arenaKey);
      if (formation != null) {
         return formationDeployLoadout(formation);
      }

      SoldierClass soldierClass = classOf(player, arenaKey);
      LoadoutPresetDef preset = effectivePreset(player, arenaKey, faction, soldierClass);
      if (preset == null) {
         return new DeployLoadoutDto(soldierClass.id(), "", "", List.of());
      }

      List<DeploySlotDto> slots = new ArrayList<>();

      for (LoadoutSlot slot : LoadoutPresetDef.PRESET_SLOTS) {
         String itemId = preset.slot(slot);
         if (itemId != null && !itemId.isBlank()) {
            slots.add(new DeploySlotDto(slot.hotbarIndex(), itemId, preset.ammoOf(slot), preset.slotNameOf(slot)));
         }
      }

      return new DeployLoadoutDto(soldierClass.id(), preset.id(), preset.displayName(), slots);
   }

   public static boolean setPresetSelection(
      ServerPlayer player, @Nullable String arenaKey, Faction faction, SoldierClass soldierClass, @Nullable String presetId
   ) {
      if (player != null && faction != null && soldierClass != null && presetId != null) {
         if (presetData(player, arenaKey).preset(faction, soldierClass, presetId) == null) {
            return false;
         }

         PlayerLoadoutStore.get(player.server).setPresetSelection(player.getUUID(), arenaKey, faction, soldierClass, presetId);
         return true;
      } else {
         return false;
      }
   }

   public static boolean setSelectedClass(ServerPlayer player, @Nullable String arenaKey, @Nullable String classId) {
      MatchFormationSession session = MatchFormationSession.forArena(arenaKey);
      if (player != null && session != null && session.classDefOf(player.getUUID()) != null) {
         // The side fields a formation: class ids are the formation's own, with caps.
         return classId != null && session.selectClass(player, classId);
      }

      SoldierClass soldierClass = SoldierClass.byId(classId);
      if (player != null && arenaKey != null && soldierClass != null) {
         PlayerLoadoutStore.get(player.server).setSelectedClass(player.getUUID(), arenaKey, soldierClass);
         return true;
      } else {
         return false;
      }
   }

   public static SoldierClass classOf(ServerPlayer player, @Nullable String arenaKey) {
      if (player == null) {
         return SoldierClass.DEFAULT;
      } else {
         return BotSpawner.isBot(player) ? botClass(player.getUUID()) : PlayerLoadoutStore.get(player.server).selectedClass(player.getUUID(), arenaKey);
      }
   }

   private static SoldierClass botClass(UUID botId) {
      SoldierClass[] all = SoldierClass.values();
      return all[Math.floorMod(botId.hashCode(), all.length)];
   }

   public static void apply(ServerPlayer player, @Nullable String arenaKey, Faction faction) {
      MatchFormationSession.Resolved formation = player == null ? null : formationLoadout(player, arenaKey);
      if (formation != null) {
         applyFormation(player, formation);
         return;
      }

      if (player != null) {
         SoldierClass soldierClass = classOf(player, arenaKey);
         LoadoutPresetDef preset = effectivePreset(player, arenaKey, faction, soldierClass);
         player.getInventory().clearContent();
         player.getInventory().armor.clear();
         if (preset == null) {
            reportNoPreset(player, arenaKey, faction, soldierClass);
         } else {
            for (LoadoutSlot slot : LoadoutPresetDef.PRESET_SLOTS) {
               String itemId = preset.slot(slot);
               if (itemId != null && !itemId.isBlank()) {
                  ItemStack stack = stackFor(slot, itemId, preset.ammoOf(slot), preset.gunNbtOf(slot));
                  if (!stack.isEmpty()) {
                     player.getInventory().setItem(slot.hotbarIndex(), stack);
                  }
               }
            }

            applyArmor(player, preset.armor());
         }

         player.getInventory().setChanged();
      }
   }

   /** The member's formation loadout when their side fields a formation in this arena's match, else null. */
   @Nullable
   private static MatchFormationSession.Resolved formationLoadout(ServerPlayer player, @Nullable String arenaKey) {
      MatchFormationSession session = MatchFormationSession.forArena(arenaKey);
      return session == null ? null : session.resolvedFor(player);
   }

   private static DeployLoadoutDto formationDeployLoadout(MatchFormationSession.Resolved formation) {
      List<DeploySlotDto> slots = new ArrayList<>();
      for (LoadoutSlot slot : LoadoutPresetDef.PRESET_SLOTS) {
         SlotOption option = formation.slots().get(slot);
         if (option != null) {
            slots.add(new DeploySlotDto(slot.hotbarIndex(), option.itemId(), option.ammo(), option.label()));
         }
      }

      FormationClassDef classDef = formation.classDef();
      return new DeployLoadoutDto(classDef.id(), formation.formation().id(), classDef.name(), slots);
   }

   /**
    * Issues a formation loadout. Same item construction as legacy presets ({@link #stackFor});
    * non-weapon stack sizes come from the option's {@code count}.
    */
   private static void applyFormation(ServerPlayer player, MatchFormationSession.Resolved formation) {
      player.getInventory().clearContent();
      player.getInventory().armor.clear();
      for (LoadoutSlot slot : LoadoutPresetDef.PRESET_SLOTS) {
         SlotOption option = formation.slots().get(slot);
         if (option == null) {
            continue;
         }

         ItemStack stack = stackFor(slot, option.itemId(), option.ammo(), option.nbt());
         if (stack.isEmpty()) {
            continue;
         }

         if (!LoadoutPresetDef.isWeaponSlot(slot)) {
            stack.setCount(Math.max(1, Math.min(option.count(), stack.getMaxStackSize())));
         }

         player.getInventory().setItem(slot.hotbarIndex(), stack);
      }

      applyArmor(player, formation.classDef().armor());
      player.getInventory().setChanged();
   }

   private static void applyArmor(ServerPlayer player, LoadoutPresetDef.ArmorSet armor) {
      setArmor(player, EquipmentSlot.HEAD, armor.helmet());
      setArmor(player, EquipmentSlot.CHEST, armor.chest());
      setArmor(player, EquipmentSlot.LEGS, armor.legs());
      setArmor(player, EquipmentSlot.FEET, armor.boots());
   }

   private static void setArmor(ServerPlayer player, EquipmentSlot eq, @Nullable String itemId) {
      if (itemId != null) {
         ResourceLocation id = ResourceLocation.tryParse(itemId);
         Item item = id == null ? null : (Item)ForgeRegistries.ITEMS.getValue(id);
         if (item == null) {
            reportBadEntry(itemId, "物品注册表里没有这个 ID");
         } else {
            player.getInventory().armor.set(eq.getIndex(), new ItemStack(item));
         }
      }
   }

   private static ItemStack stackFor(LoadoutSlot slot, String itemId, int ammo, @Nullable String gunNbt) {
      if (LoadoutPresetDef.isWeaponSlot(slot)) {
         ItemStack gun = TaczGunBridge.createGun(itemId);
         if (gun.isEmpty()) {
            reportBadEntry(itemId, TaczGunBridge.isAvailable() ? "TaCZ 里没有这把枪，可能是资源包变更后配装未更新" : "服务器未安装 TaCZ，无法发放枪械");
            return ItemStack.EMPTY;
         }

         TaczGunBridge.applyGunSnapshot(gun, gunNbt);
         if (ammo > 0) {
            TaczGunBridge.setDummyAmmo(gun, ammo);
         }

         return gun;
      } else {
         ItemStack fromSnapshot = restoreFromSnapshot(gunNbt);
         if (!fromSnapshot.isEmpty()) {
            return fromSnapshot;
         } else {
            ResourceLocation id = ResourceLocation.tryParse(itemId);
            Item item = id == null ? null : (Item)ForgeRegistries.ITEMS.getValue(id);
            if (item == null) {
               reportBadEntry(itemId, "物品注册表里没有这个 ID");
               return ItemStack.EMPTY;
            } else {
               return new ItemStack(item);
            }
         }
      }
   }

   private static ItemStack restoreFromSnapshot(@Nullable String snbt) {
      if (snbt != null && !snbt.isBlank()) {
         try {
            CompoundTag tag = TagParser.parseTag(snbt);
            return ItemStack.of(tag);
         } catch (Throwable e) {
            return ItemStack.EMPTY;
         }
      } else {
         return ItemStack.EMPTY;
      }
   }

   private static void reportNoPreset(ServerPlayer player, @Nullable String arenaKey, Faction faction, SoldierClass soldierClass) {
      String key = (arenaKey == null ? "" : arenaKey) + "#" + faction.name() + "#" + soldierClass.id();
      if (REPORTED_NO_PRESET.add(key)) {
         LOGGER.warn("[ACT/0/Battlefield] 地图\"{}\"阵营{}兵种{}没有配置配装预设，出生未发任何装备", new Object[]{arenaKey, faction.name(), soldierClass.displayName()});
      }

      if (!BotSpawner.isBot(player)) {
         player.sendSystemMessage(Component.literal("§c本图当前阵营的 §f" + soldierClass.displayName() + "§c 尚未配置配装，未发放装备。请管理员用 §f/aew1 loadout §c配置。"));
      }
   }

   private static void reportBadEntry(String id, String reason) {
      if (REPORTED_BAD_ENTRIES.add(id)) {
         LOGGER.warn("[ACT/0/Battlefield] 配装条目发放失败：{} — {}（同一条目后续不再记录）", id, reason);
      }
   }

   private static BattlefieldData presetData(ServerPlayer player, @Nullable String arenaKey) {
      ServerLevel level = ArenaKey.levelFor(player.server, arenaKey);
      if (level == null) {
         level = player.serverLevel();
      }

      return BattlefieldData.get(level);
   }

   @Nullable
   public static LoadoutPresetDef botPreset(ServerPlayer bot, @Nullable String arenaKey, Faction faction) {
      if (bot != null && faction != null) {
         List<LoadoutPresetDef> presets = presetData(bot, arenaKey).presetsFor(faction, classOf(bot, arenaKey));
         return presets.isEmpty() ? null : presets.get(new Random(bot.getUUID().hashCode()).nextInt(presets.size()));
      } else {
         return null;
      }
   }
}

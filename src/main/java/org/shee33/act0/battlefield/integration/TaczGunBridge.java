package org.shee33.act0.battlefield.integration;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class TaczGunBridge {
   private static Class<?> iGunClass;
   private static Class<?> iAmmoClass;
   private static Class<?> iAmmoBoxClass;
   private static Method getIGunOrNull;
   private static Method gunGetCurrentAmmoCount;
   private static Method gunHasBulletInBarrel;
   private static Method gunUseDummyAmmo;
   private static Method gunGetDummyAmmoAmount;
   private static Method gunUseInventoryAmmo;
   private static Method ammoIsAmmoOfGun;
   private static Method boxIsAmmoBoxOfGun;
   private static Method boxGetAmmoCount;
   private static Method boxIsCreative;
   private static Method boxIsAllTypeCreative;
   private static Method gunGetGunId;
   private static Method gunSetDummyAmmoAmount;
   private static Method timelessGetClientGunIndex;
   private static Method timelessGetCommonGunIndex;
   private static Method timelessGetGunDisplay;
   private static Method clientIndexGetGunData;
   private static Method clientIndexGetName;
   private static Method gunDataGetBolt;
   private static Object openBoltConstant;
   private static Method builderCreate;
   private static Method builderSetId;
   private static Method builderSetFireMode;
   private static Method builderSetAmmoCount;
   private static Method builderSetAmmoInBarrel;
   private static Method builderSetHeatData;
   private static Method builderBuild;
   @Nullable
   private static Method commonIndexGetGunData;
   private static Method gunDataGetFireModeSet;
   private static Method gunDataGetAmmoAmount;
   private static Method gunDataHasHeatData;
   private static Method operatorFromLivingEntity;
   private static Method operatorGetSynReloadState;
   private static Method reloadStateGetStateType;
   private static Method reloadStateGetCountDown;
   private static Method stateTypeIsReloading;
   static final String CLASS_I_GUN = "com.tacz.guns.api.item.IGun";
   static final String CLASS_I_AMMO = "com.tacz.guns.api.item.IAmmo";
   static final String CLASS_I_AMMO_BOX = "com.tacz.guns.api.item.IAmmoBox";
   static final String CLASS_GUN_OPERATOR = "com.tacz.guns.api.entity.IGunOperator";
   static final String CLASS_RELOAD_STATE = "com.tacz.guns.api.entity.ReloadState";
   static final String CLASS_RELOAD_STATE_TYPE = "com.tacz.guns.api.entity.ReloadState$StateType";
   static final String M_GET_I_GUN_OR_NULL = "getIGunOrNull";
   static final String M_CURRENT_AMMO = "getCurrentAmmoCount";
   static final String M_HAS_BULLET_IN_BARREL = "hasBulletInBarrel";
   static final String M_USE_DUMMY_AMMO = "useDummyAmmo";
   static final String M_DUMMY_AMMO_AMOUNT = "getDummyAmmoAmount";
   static final String M_USE_INVENTORY_AMMO = "useInventoryAmmo";
   static final String M_IS_AMMO_OF_GUN = "isAmmoOfGun";
   static final String M_IS_AMMO_BOX_OF_GUN = "isAmmoBoxOfGun";
   static final String M_BOX_AMMO_COUNT = "getAmmoCount";
   static final String M_BOX_IS_CREATIVE = "isCreative";
   static final String M_BOX_IS_ALL_TYPE_CREATIVE = "isAllTypeCreative";
   static final String M_FROM_LIVING_ENTITY = "fromLivingEntity";
   static final String M_GET_SYN_RELOAD_STATE = "getSynReloadState";
   static final String M_GET_STATE_TYPE = "getStateType";
   static final String M_GET_COUNT_DOWN = "getCountDown";
   static final String M_IS_RELOADING = "isReloading";
   static final String CLASS_TIMELESS_API = "com.tacz.guns.api.TimelessAPI";
   static final String CLASS_CLIENT_GUN_INDEX = "com.tacz.guns.client.resource.index.ClientGunIndex";
   static final String CLASS_GUN_DATA = "com.tacz.guns.resource.pojo.data.gun.GunData";
   static final String CLASS_BOLT = "com.tacz.guns.resource.pojo.data.gun.Bolt";
   static final String M_GET_GUN_ID = "getGunId";
   static final String M_SET_DUMMY_AMMO_AMOUNT = "setDummyAmmoAmount";
   static final String M_GET_CLIENT_GUN_INDEX = "getClientGunIndex";
   static final String M_GET_COMMON_GUN_INDEX = "getCommonGunIndex";
   static final String M_GET_GUN_DISPLAY = "getGunDisplay";
   static final String M_GET_GUN_DATA = "getGunData";
   static final String M_GET_NAME = "getName";
   static final String M_GET_BOLT = "getBolt";
   static final String ENUM_OPEN_BOLT = "OPEN_BOLT";
   static final String CLASS_GUN_ITEM_BUILDER = "com.tacz.guns.api.item.builder.GunItemBuilder";
   static final String CLASS_COMMON_GUN_INDEX = "com.tacz.guns.resource.index.CommonGunIndex";
   static final String CLASS_FIRE_MODE = "com.tacz.guns.api.item.gun.FireMode";
   static final String M_BUILDER_CREATE = "create";
   static final String M_BUILDER_SET_ID = "setId";
   static final String M_BUILDER_SET_FIRE_MODE = "setFireMode";
   static final String M_BUILDER_SET_AMMO_COUNT = "setAmmoCount";
   static final String M_BUILDER_SET_AMMO_IN_BARREL = "setAmmoInBarrel";
   static final String M_BUILDER_SET_HEAT_DATA = "setHeatData";
   static final String M_BUILDER_BUILD = "build";
   static final String M_GET_FIRE_MODE_SET = "getFireModeSet";
   static final String M_GET_AMMO_AMOUNT = "getAmmoAmount";
   static final String M_HAS_HEAT_DATA = "hasHeatData";
   private static final boolean AVAILABLE;
   static final String[] GUN_DYNAMIC_NBT_KEYS;

   @Nullable
   private static Class<?> classOrNull(String name) {
      try {
         return Class.forName(name);
      } catch (Throwable ignored) {
         return null;
      }
   }

   private static Method optional(Class<?> owner, String name, Class<?>... params) {
      if (owner == null) {
         return null;
      }

      try {
         return owner.getMethod(name, params);
      } catch (Throwable ignored) {
         return null;
      }
   }

   private TaczGunBridge() {
   }

   public static boolean isAvailable() {
      return AVAILABLE;
   }

   public static boolean isGun(ItemStack stack) {
      return iGun(stack) != null;
   }

   private static Object iGun(ItemStack stack) {
      if (AVAILABLE && stack != null && !stack.m_41619_()) {
         try {
            return getIGunOrNull.invoke(null, stack);
         } catch (Throwable e) {
            return null;
         }
      } else {
         return null;
      }
   }

   @Nullable
   public static String gunId(ItemStack stack) {
      Object gun = iGun(stack);
      if (gun != null && gunGetGunId != null) {
         try {
            Object id = gunGetGunId.invoke(gun, stack);
            return id == null ? null : id.toString();
         } catch (Throwable e) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static ItemStack createGun(@Nullable String gunId) {
      if (AVAILABLE && builderCreate != null && gunId != null && !gunId.isBlank()) {
         ResourceLocation id = ResourceLocation.m_135820_(gunId);
         if (id == null) {
            return ItemStack.f_41583_;
         }

         try {
            Object builder = builderCreate.invoke(null);
            builderSetId.invoke(builder, id);
            applyGunDefaults(builder, id);
            return builderBuild.invoke(builder) instanceof ItemStack stack ? stack : ItemStack.f_41583_;
         } catch (Throwable e) {
            return ItemStack.f_41583_;
         }
      } else {
         return ItemStack.f_41583_;
      }
   }

   private static void applyGunDefaults(Object builder, ResourceLocation id) throws ReflectiveOperationException {
      Object gunData = gunData(id);
      if (gunData != null) {
         if (builderSetFireMode != null && gunDataGetFireModeSet != null && gunDataGetFireModeSet.invoke(gunData) instanceof List<?> modes && !modes.isEmpty()) {
            builderSetFireMode.invoke(builder, modes.get(0));
         }

         if (builderSetAmmoCount != null && gunDataGetAmmoAmount != null && gunDataGetAmmoAmount.invoke(gunData) instanceof Integer amount && amount > 0) {
            builderSetAmmoCount.invoke(builder, amount);
         }

         if (builderSetAmmoInBarrel != null) {
            builderSetAmmoInBarrel.invoke(builder, true);
         }

         if (builderSetHeatData != null && gunDataHasHeatData != null) {
            builderSetHeatData.invoke(builder, Boolean.TRUE.equals(gunDataHasHeatData.invoke(gunData)));
         }
      }
   }

   @Nullable
   public static String snapshotGunNbt(ItemStack stack) {
      if (isGun(stack) && stack.m_41783_() != null) {
         try {
            CompoundTag copy = stack.m_41783_().m_6426_();

            for (String key : GUN_DYNAMIC_NBT_KEYS) {
               copy.m_128473_(key);
            }

            return copy.m_128456_() ? null : copy.toString();
         } catch (Throwable e) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static void applyGunSnapshot(ItemStack gun, @Nullable String snbt) {
      if (gun != null && !gun.m_41619_() && snbt != null && !snbt.isBlank()) {
         try {
            CompoundTag parsed = TagParser.m_129359_(snbt);
            if (!parsed.m_128456_()) {
               gun.m_41784_().m_128391_(parsed);
            }
         } catch (Throwable var3) {
         }
      }
   }

   public static int magazineSize(@Nullable String gunId) {
      if (AVAILABLE && gunDataGetAmmoAmount != null && gunId != null) {
         ResourceLocation id = ResourceLocation.m_135820_(gunId);
         if (id == null) {
            return -1;
         }

         try {
            Object gunData = gunData(id);
            return gunData != null && gunDataGetAmmoAmount.invoke(gunData) instanceof Integer n ? n : -1;
         } catch (Throwable e) {
            return -1;
         }
      } else {
         return -1;
      }
   }

   @Nullable
   private static Object gunData(ResourceLocation id) throws ReflectiveOperationException {
      if (timelessGetCommonGunIndex == null) {
         return null;
      }

      if (timelessGetCommonGunIndex.invoke(null, id) instanceof Optional<?> opt && !opt.isEmpty()) {
         Object index = opt.get();
         if (commonIndexGetGunData == null) {
            commonIndexGetGunData = optional(index.getClass(), "getGunData");
            if (commonIndexGetGunData == null) {
               return null;
            }
         }

         return commonIndexGetGunData.invoke(index);
      } else {
         return null;
      }
   }

   public static boolean setDummyAmmo(ItemStack stack, int amount) {
      Object gun = iGun(stack);
      if (gun != null && gunSetDummyAmmoAmount != null && amount >= 0) {
         try {
            gunSetDummyAmmoAmount.invoke(gun, stack, amount);
            return true;
         } catch (Throwable e) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static int currentAmmo(ItemStack stack) {
      Object gun = iGun(stack);
      if (gun == null) {
         return -1;
      }

      try {
         return gunGetCurrentAmmoCount.invoke(gun, stack) instanceof Integer i ? i : -1;
      } catch (Throwable e) {
         return -1;
      }
   }

   public static boolean isOpenBolt(ItemStack stack) {
      Object gun = iGun(stack);
      if (gun != null
         && gunGetGunId != null
         && timelessGetClientGunIndex != null
         && clientIndexGetGunData != null
         && gunDataGetBolt != null
         && openBoltConstant != null) {
         try {
            Object gunId = gunGetGunId.invoke(gun, stack);
            if (gunId == null) {
               return false;
            } else if (timelessGetClientGunIndex.invoke(null, gunId) instanceof Optional<?> opt && !opt.isEmpty()) {
               Object gunData = clientIndexGetGunData.invoke(opt.get());
               return gunData != null && openBoltConstant.equals(gunDataGetBolt.invoke(gunData));
            } else {
               return false;
            }
         } catch (Throwable e) {
            return false;
         }
      } else {
         return false;
      }
   }

   @Nullable
   public static String clientGunDisplayName(@Nullable String gunId) {
      if (gunId != null && !gunId.isBlank() && timelessGetClientGunIndex != null && clientIndexGetName != null) {
         ResourceLocation id = ResourceLocation.m_135820_(gunId);
         if (id == null) {
            return null;
         }

         try {
            if (timelessGetClientGunIndex.invoke(null, id) instanceof Optional<?> opt && !opt.isEmpty()) {
               Object name = clientIndexGetName.invoke(opt.get());
               return name == null ? null : Component.m_237115_(name.toString()).getString();
            } else {
               return null;
            }
         } catch (Throwable e) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static boolean hasBulletInBarrel(ItemStack stack) {
      Object gun = iGun(stack);
      if (gun != null && gunHasBulletInBarrel != null) {
         try {
            return Boolean.TRUE.equals(gunHasBulletInBarrel.invoke(gun, stack));
         } catch (Throwable e) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean isClientRenderable(ItemStack stack) {
      if (AVAILABLE && timelessGetGunDisplay != null && stack != null && !stack.m_41619_()) {
         try {
            return timelessGetGunDisplay.invoke(null, stack) instanceof Optional<?> opt && opt.isPresent();
         } catch (Throwable e) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static int reserveAmmo(Player player, ItemStack gunStack) {
      Object gun = iGun(gunStack);
      if (gun != null && player != null) {
         try {
            if (gunUseDummyAmmo != null && Boolean.TRUE.equals(gunUseDummyAmmo.invoke(gun, gunStack))) {
               if (gunGetDummyAmmoAmount == null) {
                  return -1;
               }

               return gunGetDummyAmmoAmount.invoke(gun, gunStack) instanceof Integer i ? i : -1;
            }

            if (gunUseInventoryAmmo != null && Boolean.TRUE.equals(gunUseInventoryAmmo.invoke(gun, gunStack))) {
               return -1;
            }
         } catch (Throwable e) {
            return -1;
         }

         return countInventoryAmmo(player.m_150109_(), gunStack);
      } else {
         return -1;
      }
   }

   private static int countInventoryAmmo(Inventory inventory, ItemStack gunStack) {
      int total = 0;

      for (int i = 0; i < inventory.m_6643_(); i++) {
         ItemStack slot = inventory.m_8020_(i);
         if (!slot.m_41619_()) {
            Object item = slot.m_41720_();

            try {
               if (iAmmoClass != null && iAmmoClass.isInstance(item) && Boolean.TRUE.equals(ammoIsAmmoOfGun.invoke(item, gunStack, slot))) {
                  total += slot.m_41613_();
               } else if (iAmmoBoxClass != null && iAmmoBoxClass.isInstance(item) && Boolean.TRUE.equals(boxIsAmmoBoxOfGun.invoke(item, gunStack, slot))) {
                  if (isCreativeBox(item, slot)) {
                     return 9999;
                  }

                  if (boxGetAmmoCount.invoke(item, slot) instanceof Integer c) {
                     total += c;
                  }
               }
            } catch (Throwable var8) {
            }
         }
      }

      return total;
   }

   private static boolean isCreativeBox(Object item, ItemStack slot) throws Exception {
      return boxIsAllTypeCreative != null && Boolean.TRUE.equals(boxIsAllTypeCreative.invoke(item, slot))
         ? true
         : boxIsCreative != null && Boolean.TRUE.equals(boxIsCreative.invoke(item, slot));
   }

   public static boolean isReloading(LivingEntity entity) {
      Object stateType = reloadStateType(entity);
      if (stateType != null && stateTypeIsReloading != null) {
         try {
            return Boolean.TRUE.equals(stateTypeIsReloading.invoke(stateType));
         } catch (Throwable e) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static long reloadCountDownMs(LivingEntity entity) {
      Object state = reloadState(entity);
      if (state != null && reloadStateGetCountDown != null) {
         try {
            return reloadStateGetCountDown.invoke(state) instanceof Long l ? l : -1L;
         } catch (Throwable e) {
            return -1L;
         }
      } else {
         return -1L;
      }
   }

   private static Object reloadState(LivingEntity entity) {
      if (entity != null && operatorFromLivingEntity != null && operatorGetSynReloadState != null) {
         try {
            Object operator = operatorFromLivingEntity.invoke(null, entity);
            return operator == null ? null : operatorGetSynReloadState.invoke(operator);
         } catch (Throwable e) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static Object reloadStateType(LivingEntity entity) {
      Object state = reloadState(entity);
      if (state != null && reloadStateGetStateType != null) {
         try {
            return reloadStateGetStateType.invoke(state);
         } catch (Throwable e) {
            return null;
         }
      } else {
         return null;
      }
   }

   static {
      boolean gunOk = false;

      try {
         iGunClass = Class.forName("com.tacz.guns.api.item.IGun");
         getIGunOrNull = iGunClass.getMethod("getIGunOrNull", ItemStack.class);
         gunGetCurrentAmmoCount = iGunClass.getMethod("getCurrentAmmoCount", ItemStack.class);
         gunOk = true;
      } catch (Throwable ignored) {
         gunOk = false;
      }

      AVAILABLE = gunOk;
      gunHasBulletInBarrel = optional(iGunClass, "hasBulletInBarrel", ItemStack.class);
      gunUseDummyAmmo = optional(iGunClass, "useDummyAmmo", ItemStack.class);
      gunGetDummyAmmoAmount = optional(iGunClass, "getDummyAmmoAmount", ItemStack.class);
      gunUseInventoryAmmo = optional(iGunClass, "useInventoryAmmo", ItemStack.class);
      gunSetDummyAmmoAmount = optional(iGunClass, "setDummyAmmoAmount", ItemStack.class, int.class);
      Class<?> builderClass = classOrNull("com.tacz.guns.api.item.builder.GunItemBuilder");
      Class<?> fireModeClass = classOrNull("com.tacz.guns.api.item.gun.FireMode");
      Class<?> gunDataClass = classOrNull("com.tacz.guns.resource.pojo.data.gun.GunData");
      builderCreate = optional(builderClass, "create");
      builderSetId = optional(builderClass, "setId", ResourceLocation.class);
      builderSetFireMode = fireModeClass == null ? null : optional(builderClass, "setFireMode", fireModeClass);
      builderSetAmmoCount = optional(builderClass, "setAmmoCount", int.class);
      builderSetAmmoInBarrel = optional(builderClass, "setAmmoInBarrel", boolean.class);
      builderSetHeatData = optional(builderClass, "setHeatData", boolean.class);
      builderBuild = optional(builderClass, "build");
      gunDataGetFireModeSet = optional(gunDataClass, "getFireModeSet");
      gunDataGetAmmoAmount = optional(gunDataClass, "getAmmoAmount");
      gunDataHasHeatData = optional(gunDataClass, "hasHeatData");

      try {
         gunGetGunId = iGunClass == null ? null : iGunClass.getMethod("getGunId", ItemStack.class);
         Class<?> timelessApi = Class.forName("com.tacz.guns.api.TimelessAPI");
         timelessGetCommonGunIndex = optional(timelessApi, "getCommonGunIndex", ResourceLocation.class);
         timelessGetClientGunIndex = timelessApi.getMethod("getClientGunIndex", ResourceLocation.class);
         timelessGetGunDisplay = optional(timelessApi, "getGunDisplay", ItemStack.class);
         clientIndexGetGunData = Class.forName("com.tacz.guns.client.resource.index.ClientGunIndex").getMethod("getGunData");
         clientIndexGetName = Class.forName("com.tacz.guns.client.resource.index.ClientGunIndex").getMethod("getName");
         gunDataGetBolt = Class.forName("com.tacz.guns.resource.pojo.data.gun.GunData").getMethod("getBolt");

         for (Object constant : Class.forName("com.tacz.guns.resource.pojo.data.gun.Bolt").getEnumConstants()) {
            if ("OPEN_BOLT".equals(((Enum)constant).name())) {
               openBoltConstant = constant;
            }
         }
      } catch (Throwable ignored) {
         openBoltConstant = null;
      }

      try {
         iAmmoClass = Class.forName("com.tacz.guns.api.item.IAmmo");
         ammoIsAmmoOfGun = iAmmoClass.getMethod("isAmmoOfGun", ItemStack.class, ItemStack.class);
      } catch (Throwable ignored) {
         iAmmoClass = null;
      }

      try {
         iAmmoBoxClass = Class.forName("com.tacz.guns.api.item.IAmmoBox");
         boxIsAmmoBoxOfGun = iAmmoBoxClass.getMethod("isAmmoBoxOfGun", ItemStack.class, ItemStack.class);
         boxGetAmmoCount = iAmmoBoxClass.getMethod("getAmmoCount", ItemStack.class);
         boxIsCreative = optional(iAmmoBoxClass, "isCreative", ItemStack.class);
         boxIsAllTypeCreative = optional(iAmmoBoxClass, "isAllTypeCreative", ItemStack.class);
      } catch (Throwable ignored) {
         iAmmoBoxClass = null;
      }

      try {
         Class<?> operatorClass = Class.forName("com.tacz.guns.api.entity.IGunOperator");
         operatorFromLivingEntity = operatorClass.getMethod("fromLivingEntity", LivingEntity.class);
         operatorGetSynReloadState = operatorClass.getMethod("getSynReloadState");
         Class<?> reloadStateClass = Class.forName("com.tacz.guns.api.entity.ReloadState");
         reloadStateGetStateType = reloadStateClass.getMethod("getStateType");
         reloadStateGetCountDown = reloadStateClass.getMethod("getCountDown");
         Class<?> stateTypeClass = Class.forName("com.tacz.guns.api.entity.ReloadState$StateType");
         stateTypeIsReloading = stateTypeClass.getMethod("isReloading");
      } catch (Throwable ignored) {
         operatorFromLivingEntity = null;
      }

      GUN_DYNAMIC_NBT_KEYS = new String[]{"GunCurrentAmmoCount", "HasBulletInBarrel", "HeatAmount", "OverHeated", "DummyAmmo", "MaxDummyAmmo", "GunLevelExp"};
   }
}

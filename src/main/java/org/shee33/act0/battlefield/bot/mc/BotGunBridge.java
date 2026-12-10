package org.shee33.act0.battlefield.bot.mc;

import java.lang.reflect.Method;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class BotGunBridge {
   public static final String RESULT_UNAVAILABLE = "TACZ_UNAVAILABLE";
   public static final String RESULT_SUCCESS = "SUCCESS";
   private static final boolean AVAILABLE;
   private static Class<?> gunItemInterface;
   private static Method fromLivingEntity;
   private static Method initialData;
   private static Method draw;
   private static Method shoot;
   private static Method getSynShootCoolDown;
   private static Method getSynReloadState;
   private static Method getSynIsBolting;
   private static Method bolt;
   private static Method reload;
   private static Method aim;
   private static Method reloadStateGetStateType;
   private static Method stateTypeIsReloading;

   private BotGunBridge() {
   }

   public static boolean isAvailable() {
      return AVAILABLE;
   }

   public static boolean drawMainHand(ServerPlayer bot) {
      Object operator = operatorOf(bot);
      if (operator != null && isGunInMainHand(bot)) {
         try {
            initialData.invoke(operator);
            Supplier<ItemStack> mainHand = bot::getMainHandItem;
            draw.invoke(operator, mainHand);
            return true;
         } catch (Throwable e) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean isGunInMainHand(ServerPlayer bot) {
      if (AVAILABLE && bot != null) {
         ItemStack stack = bot.getMainHandItem();
         return !stack.isEmpty() && gunItemInterface.isInstance(stack.getItem());
      } else {
         return false;
      }
   }

   public static String shoot(ServerPlayer bot, float pitch, float yaw) {
      Object operator = operatorOf(bot);
      if (operator == null) {
         return "TACZ_UNAVAILABLE";
      }

      try {
         Supplier<Float> pitchSupplier = () -> pitch;
         Supplier<Float> yawSupplier = () -> yaw;
         Object result = shoot.invoke(operator, pitchSupplier, yawSupplier);
         return result instanceof Enum<?> e ? e.name() : String.valueOf(result);
      } catch (Throwable e) {
         return "TACZ_UNAVAILABLE";
      }
   }

   public static long shootCoolDownMillis(ServerPlayer bot) {
      return longOf(bot, getSynShootCoolDown);
   }

   public static boolean isReloading(ServerPlayer bot) {
      Object operator = operatorOf(bot);
      if (operator == null) {
         return false;
      }

      try {
         Object state = getSynReloadState.invoke(operator);
         if (state == null) {
            return false;
         }

         Object type = reloadStateGetStateType.invoke(state);
         return type != null && (Boolean)stateTypeIsReloading.invoke(type);
      } catch (Throwable e) {
         return false;
      }
   }

   public static boolean isBolting(ServerPlayer bot) {
      Object operator = operatorOf(bot);
      if (operator == null) {
         return false;
      }

      try {
         return (Boolean)getSynIsBolting.invoke(operator);
      } catch (Throwable e) {
         return false;
      }
   }

   public static void bolt(ServerPlayer bot) {
      invokeVoid(bot, bolt);
   }

   public static void reload(ServerPlayer bot) {
      invokeVoid(bot, reload);
   }

   public static void aim(ServerPlayer bot, boolean aiming) {
      Object operator = operatorOf(bot);
      if (operator != null) {
         try {
            aim.invoke(operator, aiming);
         } catch (Throwable var4) {
         }
      }
   }

   private static Object operatorOf(ServerPlayer bot) {
      if (AVAILABLE && bot != null) {
         try {
            return fromLivingEntity.invoke(null, bot);
         } catch (Throwable e) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static long longOf(ServerPlayer bot, Method method) {
      Object operator = operatorOf(bot);
      if (operator == null) {
         return 0L;
      }

      try {
         return (Long)method.invoke(operator);
      } catch (Throwable e) {
         return 0L;
      }
   }

   private static void invokeVoid(ServerPlayer bot, Method method) {
      Object operator = operatorOf(bot);
      if (operator != null) {
         try {
            method.invoke(operator);
         } catch (Throwable var4) {
         }
      }
   }

   static {
      boolean ok = false;

      try {
         Class<?> operator = Class.forName("com.tacz.guns.api.entity.IGunOperator");
         Class<?> reloadState = Class.forName("com.tacz.guns.api.entity.ReloadState");
         Class<?> stateType = Class.forName("com.tacz.guns.api.entity.ReloadState$StateType");
         gunItemInterface = Class.forName("com.tacz.guns.api.item.IGun");
         fromLivingEntity = operator.getMethod("fromLivingEntity", LivingEntity.class);
         initialData = operator.getMethod("initialData");
         draw = operator.getMethod("draw", Supplier.class);
         shoot = operator.getMethod("shoot", Supplier.class, Supplier.class);
         getSynShootCoolDown = operator.getMethod("getSynShootCoolDown");
         getSynReloadState = operator.getMethod("getSynReloadState");
         getSynIsBolting = operator.getMethod("getSynIsBolting");
         bolt = operator.getMethod("bolt");
         reload = operator.getMethod("reload");
         aim = operator.getMethod("aim", boolean.class);
         reloadStateGetStateType = reloadState.getMethod("getStateType");
         stateTypeIsReloading = stateType.getMethod("isReloading");
         ok = true;
      } catch (Throwable ignored) {
         ok = false;
      }

      AVAILABLE = ok;
   }
}

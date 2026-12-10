package org.shee33.act0.battlefield.client;

import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.shee33.act0.battlefield.network.DeploySquadMateDto;

public final class ClientSquadSpectate {
   private static int currentEntityId = -1;
   private static Entity previousCamera;
   private static CameraType previousCameraType;
   private static long transitionStartedMs = 0L;
   private static String locationFocusKey = "";

   private ClientSquadSpectate() {
   }

   public static void focus(int entityId) {
      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91073_ != null && mc.f_91074_ != null) {
         Entity target = mc.f_91073_.m_6815_(entityId);
         if (target == null) {
            clear();
         } else if (currentEntityId != entityId || mc.m_91288_() != target) {
            if (currentEntityId == -1) {
               previousCamera = mc.m_91288_();
               previousCameraType = mc.f_91066_.m_92176_();
            }

            currentEntityId = entityId;
            transitionStartedMs = System.currentTimeMillis();
            mc.m_91118_(target);
            mc.f_91066_.m_92157_(CameraType.THIRD_PERSON_BACK);
         }
      }
   }

   public static DeploySquadMateDto cycleNext(List<DeploySquadMateDto> mates, int hintEntityId) {
      if (mates.isEmpty()) {
         return null;
      }

      int index = -1;

      for (int i = 0; i < mates.size(); i++) {
         if (mates.get(i).entityId() == currentEntityId) {
            index = i;
            break;
         }
      }

      if (index == -1) {
         for (DeploySquadMateDto mate : mates) {
            if (mate.entityId() == hintEntityId) {
               focus(hintEntityId);
               return mate;
            }
         }

         DeploySquadMateDto first = mates.get(0);
         focus(first.entityId());
         return first;
      } else {
         DeploySquadMateDto next = mates.get((index + 1) % mates.size());
         focus(next.entityId());
         return next;
      }
   }

   public static void clear() {
      Minecraft mc = Minecraft.m_91087_();
      if (currentEntityId != -1) {
         if (previousCamera != null) {
            mc.m_91118_(previousCamera);
         } else if (mc.f_91074_ != null) {
            mc.m_91118_(mc.f_91074_);
         }

         if (previousCameraType != null) {
            mc.f_91066_.m_92157_(previousCameraType);
         }

         currentEntityId = -1;
         previousCamera = null;
         previousCameraType = null;
         transitionStartedMs = 0L;
      }
   }

   public static int fadeAlpha() {
      if (transitionStartedMs <= 0L) {
         return 0;
      } else {
         long dt = System.currentTimeMillis() - transitionStartedMs;
         if (dt >= 700L) {
            return 0;
         } else {
            return dt < 250L ? (int)(180.0 * (dt / 250.0)) : (int)(180.0 * (1.0 - (dt - 250L) / 450.0));
         }
      }
   }

   public static void focusLocation(String key, double x, double y, double z) {
      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91074_ != null && !key.equals(locationFocusKey)) {
         locationFocusKey = key;
         Vec3 from = mc.f_91074_.m_146892_();
         double dx = x - from.f_82479_;
         double dy = y - from.f_82480_;
         double dz = z - from.f_82481_;
         double horiz = Math.sqrt(dx * dx + dz * dz);
         float yaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
         float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
         mc.f_91074_.m_146922_(yaw);
         mc.f_91074_.m_146926_(Mth.m_14036_(pitch, -90.0F, 90.0F));
      }
   }

   public static void clearLocationFocus() {
      locationFocusKey = "";
   }
}

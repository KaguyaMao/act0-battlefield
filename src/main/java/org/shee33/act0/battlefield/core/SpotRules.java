package org.shee33.act0.battlefield.core;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Enemy spotting geometry shared by the client (choosing whom to spot) and the server (checking a
 * spot request). Distances are in blocks, angles in degrees.
 *
 * <p>The server cone is wider than the client's because it sees the spotter's rotation up to a
 * round trip late; it still stops a modified client from spotting players behind it or behind walls.
 */
public final class SpotRules {
   /** Farthest spot. About ten chunks, the usual server view distance in which players are rendered. */
   public static final double MAX_RANGE = 160.0;
   /** Half-angle of the client's cone around the crosshair. */
   public static final double CLIENT_CONE_DEGREES = 8.0;
   /** Half-angle the server accepts. */
   public static final double SERVER_CONE_DEGREES = 30.0;

   private SpotRules() {
   }

   /**
    * Angle between the look direction and the nearest part of a target of {@code halfHeight}, or 0
    * when the crosshair is on the target's vertical extent.
    *
    * @param look need not be normalised; a zero vector gives 180
    */
   public static double offsetDegrees(Vec3 eye, Vec3 look, Vec3 targetCenter, double halfHeight) {
      Vec3 toTarget = targetCenter.subtract(eye);
      double distance = toTarget.length();
      if (distance < 1.0E-4) {
         return 0.0;
      }

      double lookLength = look.length();
      if (lookLength < 1.0E-9) {
         return 180.0;
      }

      double cos = toTarget.dot(look) / (distance * lookLength);
      double angle = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, cos))));
      // The target is a body, not a point: subtract the angle its half-height covers at this distance.
      double radius = Math.toDegrees(Math.atan2(Math.max(0.0, halfHeight), distance));
      return Math.max(0.0, angle - radius);
   }

   /** True if blocks do not hide both the target's eyes and its centre from the viewer's eyes. */
   public static boolean hasLineOfSight(Level level, Entity viewer, Entity target) {
      Vec3 eye = viewer.getEyePosition();
      return clear(level, viewer, eye, target.getEyePosition()) || clear(level, viewer, eye, target.getBoundingBox().getCenter());
   }

   /** Range, cone and line of sight in one check. */
   public static boolean canSpot(Level level, Entity spotter, Entity target, double coneDegrees) {
      Vec3 eye = spotter.getEyePosition();
      Vec3 center = target.getBoundingBox().getCenter();
      if (eye.distanceToSqr(center) > MAX_RANGE * MAX_RANGE) {
         return false;
      }

      double halfHeight = target.getBbHeight() / 2.0;
      if (offsetDegrees(eye, spotter.getViewVector(1.0F), center, halfHeight) > coneDegrees) {
         return false;
      }

      return hasLineOfSight(level, spotter, target);
   }

   private static boolean clear(Level level, Entity viewer, Vec3 from, Vec3 to) {
      HitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, viewer));
      return hit.getType() == HitResult.Type.MISS;
   }
}

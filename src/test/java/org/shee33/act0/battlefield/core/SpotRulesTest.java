package org.shee33.act0.battlefield.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Cone geometry used by both the client's spot pick and the server's spot check. */
class SpotRulesTest {
   private static final Vec3 EYE = new Vec3(0.0, 0.0, 0.0);
   private static final Vec3 NORTH = new Vec3(0.0, 0.0, -1.0);
   /** Half the height of a standing player (1.8 blocks). */
   private static final double HALF_PLAYER = 0.9;

   @Test
   void targetOnTheCrosshairHasNoOffset() {
      assertEquals(0.0, SpotRules.offsetDegrees(EYE, NORTH, new Vec3(0.0, 0.0, -50.0), HALF_PLAYER), 1.0E-9);
   }

   @Test
   void offsetSubtractsTheAngleTheBodyCovers() {
      // Due east at 10 blocks: 90° minus atan(0.9 / 10) = 90 - 5.1428°.
      double expected = 90.0 - Math.toDegrees(Math.atan2(HALF_PLAYER, 10.0));
      assertEquals(expected, SpotRules.offsetDegrees(EYE, NORTH, new Vec3(10.0, 0.0, 0.0), HALF_PLAYER), 1.0E-9);
   }

   @Test
   void aimingAtTheHeadOfANearbyTargetCountsAsOnTarget() {
      // Centre 0.8 blocks above the line at 4 blocks: the 0.9 half-height still covers the crosshair.
      assertEquals(0.0, SpotRules.offsetDegrees(EYE, NORTH, new Vec3(0.0, 0.8, -4.0), HALF_PLAYER), 1.0E-9);
   }

   @Test
   void targetBehindIsFarOutsideEitherCone() {
      double offset = SpotRules.offsetDegrees(EYE, NORTH, new Vec3(0.0, 0.0, 20.0), HALF_PLAYER);
      assertTrue(offset > 170.0, "offset " + offset);
      assertTrue(offset > SpotRules.SERVER_CONE_DEGREES);
   }

   @Test
   void unnormalisedLookGivesTheSameAngle() {
      Vec3 target = new Vec3(3.0, 1.0, -30.0);
      assertEquals(
         SpotRules.offsetDegrees(EYE, NORTH, target, HALF_PLAYER), SpotRules.offsetDegrees(EYE, NORTH.scale(7.5), target, HALF_PLAYER), 1.0E-9
      );
   }

   @Test
   void degenerateInputsAreHandled() {
      assertEquals(0.0, SpotRules.offsetDegrees(EYE, NORTH, EYE, HALF_PLAYER), 1.0E-9);
      assertEquals(180.0, SpotRules.offsetDegrees(EYE, Vec3.ZERO, new Vec3(0.0, 0.0, -5.0), HALF_PLAYER), 1.0E-9);
   }

   @Test
   void serverConeIsWiderThanClientCone() {
      // Every target the client may pick must pass the server, with room for rotation latency.
      assertTrue(SpotRules.SERVER_CONE_DEGREES >= SpotRules.CLIENT_CONE_DEGREES * 2.0);
   }
}

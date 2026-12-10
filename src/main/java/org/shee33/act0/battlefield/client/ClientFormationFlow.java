package org.shee33.act0.battlefield.client;

import javax.annotation.Nullable;
import org.shee33.act0.battlefield.formation.FormationFlow;
import org.shee33.act0.battlefield.network.FormationFlowDto;

/**
 * Client copy of the formation flow (vote → reveal → deploy → battle → result).
 * {@link #isSelecting()} is true while the vote or reveal screen owns the display.
 */
public final class ClientFormationFlow {
   @Nullable
   private static volatile FormationFlowDto flow;
   /** Client tick at which {@link #flow} arrived; used to count the timer down between packets. */
   private static volatile long receivedAtMillis;

   private ClientFormationFlow() {
   }

   public static void accept(FormationFlowDto dto) {
      flow = dto.active() ? dto : null;
      receivedAtMillis = System.currentTimeMillis();
      FormationScreens.onFlowChanged();
   }

   @Nullable
   public static FormationFlowDto current() {
      return flow;
   }

   /** Vote or reveal in progress: the deploy screen must wait. */
   public static boolean isSelecting() {
      FormationFlowDto dto = flow;
      return dto != null && dto.stage() != FormationFlow.Stage.DONE.ordinal();
   }

   /** Remaining stage time in ticks, interpolated since the last packet (server sends once per second). */
   public static int remainingTicksNow() {
      FormationFlowDto dto = flow;
      if (dto == null) {
         return 0;
      }

      long elapsedTicks = (System.currentTimeMillis() - receivedAtMillis) / 50L;
      return (int)Math.max(0L, dto.remainingTicks() - elapsedTicks);
   }

   public static void clear() {
      flow = null;
   }
}

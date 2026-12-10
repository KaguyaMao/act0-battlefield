package org.shee33.act0.battlefield.formation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import org.shee33.act0.battlefield.core.Faction;

/**
 * The random formation pool of one match (Espetro's {@code faction_pool_size} pool).
 *
 * <p>At match start every formation eligible for the map is shuffled once with the match seed.
 * The pool is the first {@code size} formations in that order. A side sees the first
 * {@code size} formations of the same order that it may field, so:
 * <ul>
 *   <li>both sides share the pool as long as nothing is excluded for them;</li>
 *   <li>when the second side loses candidates to the same-{@code faction_id} rule or to a
 *       side restriction, the gap is refilled from beyond the pool in the same shuffled order
 *       (Espetro refills too, so the card grid does not shrink);</li>
 *   <li>the same seed and formation set always yield the same candidates (replayable).</li>
 * </ul>
 */
public final class FormationPool {
   private final List<FormationDef> order;
   private final int size;

   private FormationPool(List<FormationDef> order, int size) {
      this.order = List.copyOf(order);
      this.size = size;
   }

   /**
    * Builds the pool for one match.
    *
    * @param all      every loaded formation
    * @param arenaKey map key used for each formation's {@code maps} filter
    * @param size     candidates shown per side (≥ 1)
    * @param seed     match seed; equal seeds give equal pools
    */
   public static FormationPool create(List<FormationDef> all, @Nullable String arenaKey, int size, long seed) {
      List<FormationDef> eligible = new ArrayList<>();
      for (FormationDef def : all) {
         if (!def.classes().isEmpty() && def.allowsMap(arenaKey)) {
            eligible.add(def);
         }
      }

      // Sort first so the shuffle result depends only on the seed, not on file listing order.
      eligible.sort(Comparator.comparing(FormationDef::id));
      Collections.shuffle(eligible, new Random(seed));
      return new FormationPool(eligible, Math.max(1, size));
   }

   public boolean isEmpty() {
      return this.order.isEmpty();
   }

   public int size() {
      return this.size;
   }

   /** The shared pool before any side-specific filtering. */
   public List<FormationDef> sharedPool() {
      return this.order.subList(0, Math.min(this.size, this.order.size()));
   }

   /**
    * Candidates a side may vote for.
    *
    * @param side             the voting side
    * @param opponentDecision the other side's formation if already decided; its {@code faction_id} is excluded
    */
   public List<FormationDef> candidatesFor(Faction side, @Nullable FormationDef opponentDecision) {
      List<FormationDef> out = new ArrayList<>(this.size);
      for (FormationDef def : this.order) {
         if (out.size() >= this.size) {
            break;
         }

         if (!def.allowsSide(side)) {
            continue;
         }

         if (def.sameFactionAs(opponentDecision)) {
            continue;
         }

         out.add(def);
      }

      return out;
   }

   public boolean isCandidate(Faction side, @Nullable FormationDef opponentDecision, String formationId) {
      for (FormationDef def : this.candidatesFor(side, opponentDecision)) {
         if (def.id().equals(formationId)) {
            return true;
         }
      }

      return false;
   }
}

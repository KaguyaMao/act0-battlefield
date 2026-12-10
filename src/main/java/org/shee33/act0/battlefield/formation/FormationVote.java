package org.shee33.act0.battlefield.formation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import javax.annotation.Nullable;

/**
 * Ballot box for one side's formation vote (Espetro rules).
 *
 * <ul>
 *   <li>each voter keeps only their last vote (votes may be changed until the phase ends);</li>
 *   <li>the most-voted candidate wins; ties are broken uniformly at random;</li>
 *   <li>with no votes at all, a candidate is drawn uniformly at random;</li>
 *   <li>votes for formations that are no longer candidates are ignored.</li>
 * </ul>
 */
public final class FormationVote {
   private final Map<UUID, String> votes = new LinkedHashMap<>();

   public void cast(UUID voter, String formationId) {
      this.votes.put(voter, formationId);
   }

   public boolean retract(UUID voter) {
      return this.votes.remove(voter) != null;
   }

   @Nullable
   public String voteOf(UUID voter) {
      return this.votes.get(voter);
   }

   public boolean hasVoted(UUID voter) {
      return this.votes.containsKey(voter);
   }

   /** Vote count per candidate id, in candidate order, zero-filled. */
   public Map<String, Integer> counts(List<String> candidateIds) {
      Map<String, Integer> counts = new LinkedHashMap<>();
      for (String id : candidateIds) {
         counts.put(id, 0);
      }

      for (String vote : this.votes.values()) {
         counts.computeIfPresent(vote, (id, count) -> count + 1);
      }

      return counts;
   }

   /** Winning candidate id, or null when there are no candidates. */
   @Nullable
   public String winner(List<String> candidateIds, Random random) {
      if (candidateIds.isEmpty()) {
         return null;
      }

      Map<String, Integer> counts = this.counts(candidateIds);
      int best = 0;
      for (int count : counts.values()) {
         best = Math.max(best, count);
      }

      List<String> leaders = new ArrayList<>();
      for (Map.Entry<String, Integer> entry : counts.entrySet()) {
         // best == 0 makes every candidate a "leader": the no-vote random draw.
         if (entry.getValue() == best) {
            leaders.add(entry.getKey());
         }
      }

      return leaders.get(random.nextInt(leaders.size()));
   }
}

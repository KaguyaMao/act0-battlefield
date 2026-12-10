package org.shee33.act0.battlefield.formation;

import java.util.List;

/** A formation file or editor draft that was rejected, with every problem found. */
public final class FormationException extends Exception {
   private final String formationId;
   private final List<String> problems;

   public FormationException(String formationId, List<String> problems) {
      super("[编制拒载] " + formationId + ": " + String.join("；", problems));
      this.formationId = formationId;
      this.problems = List.copyOf(problems);
   }

   public String formationId() {
      return this.formationId;
   }

   public List<String> problems() {
      return this.problems;
   }
}

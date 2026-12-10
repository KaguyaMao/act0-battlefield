package org.shee33.act0.battlefield.client;

import org.shee33.act0.battlefield.network.SquadRosterDto;

public final class ClientSquadRoster {
   private static volatile SquadRosterDto roster = SquadRosterDto.empty();

   public static void accept(SquadRosterDto dto) {
      roster = dto == null ? SquadRosterDto.empty() : dto;
   }

   public static SquadRosterDto get() {
      return roster;
   }

   public static void clear() {
      roster = SquadRosterDto.empty();
   }

   private ClientSquadRoster() {
   }
}

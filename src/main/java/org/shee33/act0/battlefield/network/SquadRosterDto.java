package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record SquadRosterDto(int mySquadId, List<SquadRosterDto.Squad> squads) {
   private static final int MAX_SQUADS = 64;

   public static SquadRosterDto empty() {
      return new SquadRosterDto(0, List.of());
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.mySquadId);
      buf.writeVarInt(this.squads.size());

      for (SquadRosterDto.Squad s : this.squads) {
         s.encode(buf);
      }
   }

   public static SquadRosterDto decode(FriendlyByteBuf buf) {
      int mine = buf.readVarInt();
      int n = buf.readVarInt();
      List<SquadRosterDto.Squad> squads = new ArrayList<>(Math.max(0, Math.min(n, 64)));

      for (int i = 0; i < n; i++) {
         squads.add(SquadRosterDto.Squad.decode(buf));
      }

      return new SquadRosterDto(mine, squads);
   }

   public record Member(String name, boolean self, boolean leader, boolean downed) {
      void encode(FriendlyByteBuf buf) {
         buf.writeUtf(this.name);
         buf.writeBoolean(this.self);
         buf.writeBoolean(this.leader);
         buf.writeBoolean(this.downed);
      }

      static SquadRosterDto.Member decode(FriendlyByteBuf buf) {
         return new SquadRosterDto.Member(buf.readUtf(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean());
      }
   }

   public record Squad(int squadId, boolean locked, List<SquadRosterDto.Member> members) {
      public int size() {
         return this.members.size();
      }

      void encode(FriendlyByteBuf buf) {
         buf.writeVarInt(this.squadId);
         buf.writeBoolean(this.locked);
         buf.writeVarInt(this.members.size());

         for (SquadRosterDto.Member m : this.members) {
            m.encode(buf);
         }
      }

      static SquadRosterDto.Squad decode(FriendlyByteBuf buf) {
         int id = buf.readVarInt();
         boolean locked = buf.readBoolean();
         int n = buf.readVarInt();
         List<SquadRosterDto.Member> members = new ArrayList<>(Math.max(0, Math.min(n, 64)));

         for (int i = 0; i < n; i++) {
            members.add(SquadRosterDto.Member.decode(buf));
         }

         return new SquadRosterDto.Squad(id, locked, members);
      }
   }
}

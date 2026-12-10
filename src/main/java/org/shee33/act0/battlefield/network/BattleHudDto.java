package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record BattleHudDto(
   int myFaction,
   int alphaTickets,
   int bravoTickets,
   int maxTickets,
   List<ControlPointHudDto> points,
   List<SquadMateHudDto> squad,
   String focusName,
   int focusState,
   int focusProgress,
   int focusFaction,
   List<DownedMateDto> downedMates,
   String revivingName,
   int revivingProgress,
   String beingRevivedByName,
   int beingRevivedProgress,
   boolean isSquadLeader,
   int streak,
   int squadOrderPointId,
   boolean squadOrderAttack
) {
   private static final int MAX_LIST_ENTRIES = 256;

   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.myFaction);
      buf.writeVarInt(this.alphaTickets);
      buf.writeVarInt(this.bravoTickets);
      buf.writeVarInt(this.maxTickets);
      buf.writeVarInt(this.points.size());

      for (ControlPointHudDto p : this.points) {
         p.encode(buf);
      }

      buf.writeVarInt(this.squad.size());

      for (SquadMateHudDto s : this.squad) {
         s.encode(buf);
      }

      buf.writeUtf(this.focusName);
      buf.writeVarInt(this.focusState);
      buf.writeVarInt(this.focusProgress);
      buf.writeVarInt(this.focusFaction);
      buf.writeVarInt(this.downedMates.size());

      for (DownedMateDto d : this.downedMates) {
         d.encode(buf);
      }

      buf.writeUtf(this.revivingName);
      buf.writeVarInt(this.revivingProgress);
      buf.writeUtf(this.beingRevivedByName);
      buf.writeVarInt(this.beingRevivedProgress);
      buf.writeBoolean(this.isSquadLeader);
      buf.writeVarInt(this.streak);
      buf.writeVarInt(this.squadOrderPointId);
      buf.writeBoolean(this.squadOrderAttack);
   }

   public static BattleHudDto decode(FriendlyByteBuf buf) {
      int mf = buf.readVarInt();
      int at = buf.readVarInt();
      int bt = buf.readVarInt();
      int mt = buf.readVarInt();
      int pn = Math.max(0, Math.min(buf.readVarInt(), 256));
      List<ControlPointHudDto> pts = new ArrayList<>(pn);

      for (int i = 0; i < pn; i++) {
         pts.add(ControlPointHudDto.decode(buf));
      }

      int sn = Math.max(0, Math.min(buf.readVarInt(), 256));
      List<SquadMateHudDto> sq = new ArrayList<>(sn);

      for (int i = 0; i < sn; i++) {
         sq.add(SquadMateHudDto.decode(buf));
      }

      String fn = buf.readUtf();
      int fs = buf.readVarInt();
      int fp = buf.readVarInt();
      int ff = buf.readVarInt();
      int dn = Math.max(0, Math.min(buf.readVarInt(), 256));
      List<DownedMateDto> dm = new ArrayList<>(dn);

      for (int i = 0; i < dn; i++) {
         dm.add(DownedMateDto.decode(buf));
      }

      String rn = buf.readUtf();
      int rp = buf.readVarInt();
      String brn = buf.readUtf();
      int brp = buf.readVarInt();
      boolean sl = buf.readBoolean();
      int sk = buf.readVarInt();
      int sop = buf.readVarInt();
      boolean soa = buf.readBoolean();
      return new BattleHudDto(mf, at, bt, mt, pts, sq, fn, fs, fp, ff, dm, rn, rp, brn, brp, sl, sk, sop, soa);
   }
}

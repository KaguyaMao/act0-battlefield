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
      buf.m_130130_(this.myFaction);
      buf.m_130130_(this.alphaTickets);
      buf.m_130130_(this.bravoTickets);
      buf.m_130130_(this.maxTickets);
      buf.m_130130_(this.points.size());

      for (ControlPointHudDto p : this.points) {
         p.encode(buf);
      }

      buf.m_130130_(this.squad.size());

      for (SquadMateHudDto s : this.squad) {
         s.encode(buf);
      }

      buf.m_130070_(this.focusName);
      buf.m_130130_(this.focusState);
      buf.m_130130_(this.focusProgress);
      buf.m_130130_(this.focusFaction);
      buf.m_130130_(this.downedMates.size());

      for (DownedMateDto d : this.downedMates) {
         d.encode(buf);
      }

      buf.m_130070_(this.revivingName);
      buf.m_130130_(this.revivingProgress);
      buf.m_130070_(this.beingRevivedByName);
      buf.m_130130_(this.beingRevivedProgress);
      buf.writeBoolean(this.isSquadLeader);
      buf.m_130130_(this.streak);
      buf.m_130130_(this.squadOrderPointId);
      buf.writeBoolean(this.squadOrderAttack);
   }

   public static BattleHudDto decode(FriendlyByteBuf buf) {
      int mf = buf.m_130242_();
      int at = buf.m_130242_();
      int bt = buf.m_130242_();
      int mt = buf.m_130242_();
      int pn = Math.max(0, Math.min(buf.m_130242_(), 256));
      List<ControlPointHudDto> pts = new ArrayList<>(pn);

      for (int i = 0; i < pn; i++) {
         pts.add(ControlPointHudDto.decode(buf));
      }

      int sn = Math.max(0, Math.min(buf.m_130242_(), 256));
      List<SquadMateHudDto> sq = new ArrayList<>(sn);

      for (int i = 0; i < sn; i++) {
         sq.add(SquadMateHudDto.decode(buf));
      }

      String fn = buf.m_130277_();
      int fs = buf.m_130242_();
      int fp = buf.m_130242_();
      int ff = buf.m_130242_();
      int dn = Math.max(0, Math.min(buf.m_130242_(), 256));
      List<DownedMateDto> dm = new ArrayList<>(dn);

      for (int i = 0; i < dn; i++) {
         dm.add(DownedMateDto.decode(buf));
      }

      String rn = buf.m_130277_();
      int rp = buf.m_130242_();
      String brn = buf.m_130277_();
      int brp = buf.m_130242_();
      boolean sl = buf.readBoolean();
      int sk = buf.m_130242_();
      int sop = buf.m_130242_();
      boolean soa = buf.readBoolean();
      return new BattleHudDto(mf, at, bt, mt, pts, sq, fn, fs, fp, ff, dm, rn, rp, brn, brp, sl, sk, sop, soa);
   }
}

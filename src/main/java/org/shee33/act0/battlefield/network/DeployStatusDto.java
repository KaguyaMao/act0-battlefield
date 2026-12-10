package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record DeployStatusDto(
   boolean active,
   boolean canSquad,
   boolean canPoint,
   boolean canBase,
   String selectedKind,
   String selectedTarget,
   int readyInTicks,
   double baseX,
   double baseY,
   double baseZ,
   double squadX,
   double squadY,
   double squadZ,
   List<DeployPointDto> points,
   List<DeploySquadMateDto> squadMates,
   List<DeployAllyDto> allies,
   boolean hasArea,
   double areaMinX,
   double areaMinY,
   double areaMinZ,
   double areaMaxX,
   double areaMaxY,
   double areaMaxZ,
   boolean areaExplicit,
   List<double[]> areaBoundary,
   int spectateEntityId,
   String modeName,
   String mapName
) {
   private static final int MAX_LIST_ENTRIES = 256;

   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.active);
      buf.writeBoolean(this.canSquad);
      buf.writeBoolean(this.canPoint);
      buf.writeBoolean(this.canBase);
      buf.m_130070_(this.selectedKind);
      buf.m_130070_(this.selectedTarget);
      buf.m_130130_(this.readyInTicks);
      buf.writeDouble(this.baseX);
      buf.writeDouble(this.baseY);
      buf.writeDouble(this.baseZ);
      buf.writeDouble(this.squadX);
      buf.writeDouble(this.squadY);
      buf.writeDouble(this.squadZ);
      buf.m_130130_(this.points.size());

      for (DeployPointDto point : this.points) {
         point.encode(buf);
      }

      buf.m_130130_(this.squadMates.size());

      for (DeploySquadMateDto mate : this.squadMates) {
         mate.encode(buf);
      }

      buf.m_130130_(this.allies.size());

      for (DeployAllyDto ally : this.allies) {
         ally.encode(buf);
      }

      buf.writeBoolean(this.hasArea);
      buf.writeDouble(this.areaMinX);
      buf.writeDouble(this.areaMinY);
      buf.writeDouble(this.areaMinZ);
      buf.writeDouble(this.areaMaxX);
      buf.writeDouble(this.areaMaxY);
      buf.writeDouble(this.areaMaxZ);
      buf.writeBoolean(this.areaExplicit);
      buf.m_130130_(this.areaBoundary.size());

      for (double[] v : this.areaBoundary) {
         buf.writeDouble(v[0]);
         buf.writeDouble(v[1]);
      }

      buf.m_130130_(this.spectateEntityId);
      buf.m_130070_(this.modeName);
      buf.m_130070_(this.mapName);
   }

   public static DeployStatusDto decode(FriendlyByteBuf buf) {
      boolean active = buf.readBoolean();
      boolean canSquad = buf.readBoolean();
      boolean canPoint = buf.readBoolean();
      boolean canBase = buf.readBoolean();
      String selectedKind = buf.m_130277_();
      String selectedTarget = buf.m_130277_();
      int ready = buf.m_130242_();
      double baseX = buf.readDouble();
      double baseY = buf.readDouble();
      double baseZ = buf.readDouble();
      double squadX = buf.readDouble();
      double squadY = buf.readDouble();
      double squadZ = buf.readDouble();
      int n = Math.max(0, Math.min(buf.m_130242_(), 256));
      List<DeployPointDto> points = new ArrayList<>(n);

      for (int i = 0; i < n; i++) {
         points.add(DeployPointDto.decode(buf));
      }

      int sn = Math.max(0, Math.min(buf.m_130242_(), 256));
      List<DeploySquadMateDto> squadMates = new ArrayList<>(sn);

      for (int i = 0; i < sn; i++) {
         squadMates.add(DeploySquadMateDto.decode(buf));
      }

      int an = Math.max(0, Math.min(buf.m_130242_(), 256));
      List<DeployAllyDto> allies = new ArrayList<>(an);

      for (int i = 0; i < an; i++) {
         allies.add(DeployAllyDto.decode(buf));
      }

      boolean hasArea = buf.readBoolean();
      double aminX = buf.readDouble();
      double aminY = buf.readDouble();
      double aminZ = buf.readDouble();
      double amaxX = buf.readDouble();
      double amaxY = buf.readDouble();
      double amaxZ = buf.readDouble();
      boolean areaExplicit = buf.readBoolean();
      int bn = Math.max(0, Math.min(buf.m_130242_(), 256));
      List<double[]> areaBoundary = new ArrayList<>(bn);

      for (int i = 0; i < bn; i++) {
         areaBoundary.add(new double[]{buf.readDouble(), buf.readDouble()});
      }

      int spectateEntityId = buf.m_130242_();
      String modeName = buf.m_130277_();
      String mapName = buf.m_130277_();
      return new DeployStatusDto(
         active,
         canSquad,
         canPoint,
         canBase,
         selectedKind,
         selectedTarget,
         ready,
         baseX,
         baseY,
         baseZ,
         squadX,
         squadY,
         squadZ,
         points,
         squadMates,
         allies,
         hasArea,
         aminX,
         aminY,
         aminZ,
         amaxX,
         amaxY,
         amaxZ,
         areaExplicit,
         areaBoundary,
         spectateEntityId,
         modeName,
         mapName
      );
   }

   public static DeployStatusDto inactive() {
      return new DeployStatusDto(
         false,
         false,
         false,
         false,
         "",
         "",
         0,
         0.0,
         0.0,
         0.0,
         0.0,
         0.0,
         0.0,
         List.of(),
         List.of(),
         List.of(),
         false,
         0.0,
         0.0,
         0.0,
         0.0,
         0.0,
         0.0,
         false,
         List.of(),
         -1,
         "",
         ""
      );
   }
}

package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record ControlPointHudDto(
   String name,
   int owner,
   int pressure,
   int progress,
   double x,
   double y,
   double z,
   double markerScale,
   int markerDistance,
   int pointId,
   List<double[]> boundary
) {
   private static final int MAX_BOUNDARY_VERTICES = 256;

   public ControlPointHudDto {
      boundary = boundary == null ? List.of() : List.copyOf(boundary);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.m_130070_(this.name);
      buf.m_130130_(this.owner);
      buf.m_130130_(this.pressure);
      buf.m_130130_(this.progress);
      buf.writeDouble(this.x);
      buf.writeDouble(this.y);
      buf.writeDouble(this.z);
      buf.writeDouble(this.markerScale);
      buf.m_130130_(this.markerDistance);
      buf.m_130130_(this.pointId);
      buf.m_130130_(this.boundary.size());

      for (double[] vertex : this.boundary) {
         buf.writeDouble(vertex[0]);
         buf.writeDouble(vertex[1]);
         buf.writeDouble(vertex[2]);
      }
   }

   public static ControlPointHudDto decode(FriendlyByteBuf buf) {
      String name = buf.m_130277_();
      int owner = buf.m_130242_();
      int pressure = buf.m_130242_();
      int progress = buf.m_130242_();
      double x = buf.readDouble();
      double y = buf.readDouble();
      double z = buf.readDouble();
      double markerScale = buf.readDouble();
      int markerDistance = buf.m_130242_();
      int pointId = buf.m_130242_();
      int count = Math.max(0, Math.min(buf.m_130242_(), 256));
      List<double[]> boundary = new ArrayList<>(count);

      for (int i = 0; i < count; i++) {
         boundary.add(new double[]{buf.readDouble(), buf.readDouble(), buf.readDouble()});
      }

      return new ControlPointHudDto(name, owner, pressure, progress, x, y, z, markerScale, markerDistance, pointId, boundary);
   }
}

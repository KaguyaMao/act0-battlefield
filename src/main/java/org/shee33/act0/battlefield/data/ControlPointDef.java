package org.shee33.act0.battlefield.data;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.AABB;
import org.shee33.act0.battlefield.core.Polygon2D;

public final class ControlPointDef {
   private final int pointId;
   private final BlockPos pos;
   private int radius;
   private int height;
   private String name;
   private double markerOffsetX;
   private double markerOffsetY;
   private double markerOffsetZ;
   private double markerScale;
   private int markerDistance;
   private List<BlockPos> boundary = List.of();
   @Nullable
   private Polygon2D polygonCache;

   public ControlPointDef(int pointId, BlockPos pos, int radius, int height, String name) {
      this.pointId = pointId;
      this.pos = pos.m_7949_();
      this.radius = Math.max(1, radius);
      this.height = Math.max(1, height);
      this.name = name != null && !name.isBlank() ? name : pointName(pointId);
      this.markerOffsetX = 0.0;
      this.markerOffsetY = 2.75;
      this.markerOffsetZ = 0.0;
      this.markerScale = 1.25;
      this.markerDistance = 320;
   }

   public static ControlPointDef placed(int pointId, BlockPos pos) {
      return new ControlPointDef(pointId, pos, 8, 4, pointName(pointId));
   }

   private static String pointName(int id) {
      return id >= 0 && id < 26 ? String.valueOf((char)(65 + id)) : "据点 " + id;
   }

   public int pointId() {
      return this.pointId;
   }

   public BlockPos pos() {
      return this.pos;
   }

   public int radius() {
      return this.radius;
   }

   public int height() {
      return this.height;
   }

   public String name() {
      return this.name;
   }

   public double markerOffsetX() {
      return this.markerOffsetX;
   }

   public double markerOffsetY() {
      return this.markerOffsetY;
   }

   public double markerOffsetZ() {
      return this.markerOffsetZ;
   }

   public double markerScale() {
      return this.markerScale;
   }

   public int markerDistance() {
      return this.markerDistance;
   }

   public void setRadius(int radius) {
      this.radius = Math.max(1, radius);
   }

   public void setHeight(int height) {
      this.height = Math.max(1, height);
   }

   public void setName(String name) {
      if (name != null && !name.isBlank()) {
         this.name = name;
      }
   }

   public void setMarkerOffset(double x, double y, double z) {
      this.markerOffsetX = clamp(x, -64.0, 64.0);
      this.markerOffsetY = clamp(y, -64.0, 64.0);
      this.markerOffsetZ = clamp(z, -64.0, 64.0);
   }

   public void setMarkerScale(double scale) {
      this.markerScale = clamp(scale, 0.4, 5.0);
   }

   public void setMarkerDistance(int distance) {
      this.markerDistance = Math.max(32, Math.min(1000, distance));
   }

   private static double clamp(double v, double min, double max) {
      return Math.max(min, Math.min(max, v));
   }

   public boolean hasBoundary() {
      return this.boundary.size() >= 3;
   }

   public List<BlockPos> boundary() {
      return this.boundary;
   }

   public void setBoundary(@Nullable List<BlockPos> vertices) {
      this.boundary = vertices == null ? List.of() : List.copyOf(vertices);
      this.polygonCache = null;
   }

   public void clearBoundary() {
      this.setBoundary(null);
   }

   @Nullable
   private Polygon2D polygon() {
      if (!this.hasBoundary()) {
         return null;
      }

      if (this.polygonCache == null) {
         List<double[]> verts = new ArrayList<>(this.boundary.size());

         for (BlockPos p : this.boundary) {
            verts.add(new double[]{p.m_123341_() + 0.5, p.m_123343_() + 0.5});
         }

         this.polygonCache = Polygon2D.of(verts);
      }

      return this.polygonCache;
   }

   public boolean contains(double x, double y, double z) {
      if (!(y < this.pos.m_123342_() - this.height) && !(y >= this.pos.m_123342_() + this.height + 1)) {
         Polygon2D poly = this.polygon();
         return poly != null
            ? poly.contains(x, z)
            : x >= this.pos.m_123341_() - this.radius
               && x < this.pos.m_123341_() + this.radius + 1
               && z >= this.pos.m_123343_() - this.radius
               && z < this.pos.m_123343_() + this.radius + 1;
      } else {
         return false;
      }
   }

   public AABB zone() {
      Polygon2D poly = this.polygon();
      return poly != null
         ? new AABB(poly.minX(), this.pos.m_123342_() - this.height, poly.minZ(), poly.maxX(), this.pos.m_123342_() + this.height + 1, poly.maxZ())
         : new AABB(
            this.pos.m_123341_() - this.radius,
            this.pos.m_123342_() - this.height,
            this.pos.m_123343_() - this.radius,
            this.pos.m_123341_() + this.radius + 1,
            this.pos.m_123342_() + this.height + 1,
            this.pos.m_123343_() + this.radius + 1
         );
   }

   public CompoundTag save() {
      CompoundTag t = new CompoundTag();
      t.m_128405_("id", this.pointId);
      t.m_128356_("pos", this.pos.m_121878_());
      t.m_128405_("radius", this.radius);
      t.m_128405_("height", this.height);
      t.m_128359_("name", this.name);
      t.m_128347_("markerOffsetX", this.markerOffsetX);
      t.m_128347_("markerOffsetY", this.markerOffsetY);
      t.m_128347_("markerOffsetZ", this.markerOffsetZ);
      t.m_128347_("markerScale", this.markerScale);
      t.m_128405_("markerDistance", this.markerDistance);
      if (!this.boundary.isEmpty()) {
         long[] arr = new long[this.boundary.size()];

         for (int i = 0; i < arr.length; i++) {
            arr[i] = this.boundary.get(i).m_121878_();
         }

         t.m_128388_("boundary", arr);
      }

      return t;
   }

   public static ControlPointDef load(CompoundTag t) {
      ControlPointDef def = new ControlPointDef(
         t.m_128451_("id"), BlockPos.m_122022_(t.m_128454_("pos")), t.m_128451_("radius"), t.m_128451_("height"), t.m_128461_("name")
      );
      if (t.m_128441_("markerOffsetX")) {
         def.setMarkerOffset(t.m_128459_("markerOffsetX"), t.m_128459_("markerOffsetY"), t.m_128459_("markerOffsetZ"));
      }

      if (t.m_128441_("markerScale")) {
         def.setMarkerScale(t.m_128459_("markerScale"));
      }

      if (t.m_128441_("markerDistance")) {
         def.setMarkerDistance(t.m_128451_("markerDistance"));
      }

      if (t.m_128441_("boundary")) {
         long[] arr = t.m_128467_("boundary");
         List<BlockPos> list = new ArrayList<>(arr.length);

         for (long packed : arr) {
            list.add(BlockPos.m_122022_(packed));
         }

         def.setBoundary(list);
      }

      return def;
   }
}

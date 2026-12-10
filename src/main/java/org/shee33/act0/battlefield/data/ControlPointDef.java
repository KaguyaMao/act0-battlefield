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
      this.pos = pos.immutable();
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
            verts.add(new double[]{p.getX() + 0.5, p.getZ() + 0.5});
         }

         this.polygonCache = Polygon2D.of(verts);
      }

      return this.polygonCache;
   }

   public boolean contains(double x, double y, double z) {
      if (!(y < this.pos.getY() - this.height) && !(y >= this.pos.getY() + this.height + 1)) {
         Polygon2D poly = this.polygon();
         return poly != null
            ? poly.contains(x, z)
            : x >= this.pos.getX() - this.radius
               && x < this.pos.getX() + this.radius + 1
               && z >= this.pos.getZ() - this.radius
               && z < this.pos.getZ() + this.radius + 1;
      } else {
         return false;
      }
   }

   public AABB zone() {
      Polygon2D poly = this.polygon();
      return poly != null
         ? new AABB(poly.minX(), this.pos.getY() - this.height, poly.minZ(), poly.maxX(), this.pos.getY() + this.height + 1, poly.maxZ())
         : new AABB(
            this.pos.getX() - this.radius,
            this.pos.getY() - this.height,
            this.pos.getZ() - this.radius,
            this.pos.getX() + this.radius + 1,
            this.pos.getY() + this.height + 1,
            this.pos.getZ() + this.radius + 1
         );
   }

   public CompoundTag save() {
      CompoundTag t = new CompoundTag();
      t.putInt("id", this.pointId);
      t.putLong("pos", this.pos.asLong());
      t.putInt("radius", this.radius);
      t.putInt("height", this.height);
      t.putString("name", this.name);
      t.putDouble("markerOffsetX", this.markerOffsetX);
      t.putDouble("markerOffsetY", this.markerOffsetY);
      t.putDouble("markerOffsetZ", this.markerOffsetZ);
      t.putDouble("markerScale", this.markerScale);
      t.putInt("markerDistance", this.markerDistance);
      if (!this.boundary.isEmpty()) {
         long[] arr = new long[this.boundary.size()];

         for (int i = 0; i < arr.length; i++) {
            arr[i] = this.boundary.get(i).asLong();
         }

         t.putLongArray("boundary", arr);
      }

      return t;
   }

   public static ControlPointDef load(CompoundTag t) {
      ControlPointDef def = new ControlPointDef(
         t.getInt("id"), BlockPos.of(t.getLong("pos")), t.getInt("radius"), t.getInt("height"), t.getString("name")
      );
      if (t.contains("markerOffsetX")) {
         def.setMarkerOffset(t.getDouble("markerOffsetX"), t.getDouble("markerOffsetY"), t.getDouble("markerOffsetZ"));
      }

      if (t.contains("markerScale")) {
         def.setMarkerScale(t.getDouble("markerScale"));
      }

      if (t.contains("markerDistance")) {
         def.setMarkerDistance(t.getInt("markerDistance"));
      }

      if (t.contains("boundary")) {
         long[] arr = t.getLongArray("boundary");
         List<BlockPos> list = new ArrayList<>(arr.length);

         for (long packed : arr) {
            list.add(BlockPos.of(packed));
         }

         def.setBoundary(list);
      }

      return def;
   }
}

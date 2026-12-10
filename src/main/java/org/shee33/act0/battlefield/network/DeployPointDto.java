package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record DeployPointDto(String id, String name, int owner, boolean deployable, double x, double y, double z, List<double[]> boundary) {
   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.id);
      buf.writeUtf(this.name);
      buf.writeVarInt(this.owner);
      buf.writeBoolean(this.deployable);
      buf.writeDouble(this.x);
      buf.writeDouble(this.y);
      buf.writeDouble(this.z);
      buf.writeVarInt(this.boundary.size());

      for (double[] vertex : this.boundary) {
         buf.writeDouble(vertex[0]);
         buf.writeDouble(vertex[1]);
      }
   }

   public static DeployPointDto decode(FriendlyByteBuf buf) {
      String id = buf.readUtf();
      String name = buf.readUtf();
      int owner = buf.readVarInt();
      boolean deployable = buf.readBoolean();
      double x = buf.readDouble();
      double y = buf.readDouble();
      double z = buf.readDouble();
      int count = buf.readVarInt();
      List<double[]> boundary = new ArrayList<>(Math.max(0, count));

      for (int i = 0; i < count; i++) {
         boundary.add(new double[]{buf.readDouble(), buf.readDouble()});
      }

      return new DeployPointDto(id, name, owner, deployable, x, y, z, List.copyOf(boundary));
   }
}

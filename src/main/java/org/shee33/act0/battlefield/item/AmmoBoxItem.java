package org.shee33.act0.battlefield.item;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item.Properties;
import org.shee33.act0.battlefield.deployable.DeployableKind;

public final class AmmoBoxItem extends DeployableBoxItem {
   public AmmoBoxItem(Properties properties) {
      super(properties, DeployableKind.AMMO);
   }

   @Override
   protected ItemStack displayStack() {
      return new ItemStack(Items.f_42009_);
   }
}

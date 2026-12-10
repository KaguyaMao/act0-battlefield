package org.shee33.act0.battlefield.item;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item.Properties;
import org.shee33.act0.battlefield.deployable.DeployableKind;

public final class MedicBoxItem extends DeployableBoxItem {
   public MedicBoxItem(Properties properties) {
      super(properties, DeployableKind.MEDIC);
   }

   @Override
   protected ItemStack displayStack() {
      return new ItemStack(Items.ENDER_CHEST);
   }
}

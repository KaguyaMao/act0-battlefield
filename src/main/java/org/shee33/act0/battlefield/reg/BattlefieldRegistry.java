package org.shee33.act0.battlefield.reg;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.shee33.act0.battlefield.block.ControlPointBlock;
import org.shee33.act0.battlefield.item.AmmoBoxItem;
import org.shee33.act0.battlefield.item.BattlefieldTerminalItem;
import org.shee33.act0.battlefield.item.MedicBoxItem;
import org.shee33.act0.battlefield.item.MedicSyringeItem;

public final class BattlefieldRegistry {
   public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "act0_battlefield");
   public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "act0_battlefield");
   public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "act0_battlefield");
   public static final RegistryObject<Block> CONTROL_POINT = BLOCKS.register(
      "control_point",
      () -> new ControlPointBlock(Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).lightLevel(s -> 7).noLootTable())
   );
   public static final RegistryObject<Item> CONTROL_POINT_ITEM = ITEMS.register(
      "control_point", () -> new BlockItem((Block)CONTROL_POINT.get(), new net.minecraft.world.item.Item.Properties())
   );
   public static final RegistryObject<Item> BATTLEFIELD_TERMINAL = ITEMS.register(
      "battlefield_terminal", () -> new BattlefieldTerminalItem(new net.minecraft.world.item.Item.Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> AMMO_BOX = ITEMS.register(
      "ammo_box", () -> new AmmoBoxItem(new net.minecraft.world.item.Item.Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> MEDIC_BOX = ITEMS.register(
      "medic_box", () -> new MedicBoxItem(new net.minecraft.world.item.Item.Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> MEDIC_SYRINGE = ITEMS.register(
      "medic_syringe", () -> new MedicSyringeItem(new net.minecraft.world.item.Item.Properties().stacksTo(1))
   );
   public static final RegistryObject<CreativeModeTab> TAB = TABS.register(
      "main",
      () -> CreativeModeTab.builder()
         .title(Component.literal("ACT0 大战场"))
         .icon(() -> ((Item)CONTROL_POINT_ITEM.get()).getDefaultInstance())
         .displayItems((params, output) -> {
            output.accept((ItemLike)BATTLEFIELD_TERMINAL.get());
            output.accept((ItemLike)CONTROL_POINT_ITEM.get());
            output.accept((ItemLike)AMMO_BOX.get());
            output.accept((ItemLike)MEDIC_BOX.get());
            output.accept((ItemLike)MEDIC_SYRINGE.get());
         })
         .build()
   );

   private BattlefieldRegistry() {
   }

   public static void register(IEventBus modEventBus) {
      BLOCKS.register(modEventBus);
      ITEMS.register(modEventBus);
      TABS.register(modEventBus);
   }
}

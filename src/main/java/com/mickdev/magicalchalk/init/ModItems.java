package com.mickdev.magicalchalk.init;

import com.mickdev.magicalchalk.MagicalChalk;
import com.mickdev.magicalchalk.item.ChalkItem;
import com.mickdev.magicalchalk.item.MagicalChalkItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MagicalChalk.MODID);

    public static final DeferredItem<Item> CHALK = ITEMS.register("chalk",
            () -> new ChalkItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> MAGICAL_CHALK = ITEMS.register("magical_chalk",
            () -> new MagicalChalkItem(new Item.Properties().stacksTo(1)));

    private ModItems() {
    }
}

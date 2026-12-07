package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class LegacySaveData {
    private LegacySaveData() {}

    public static Codec<Holder<Item>> readDanmakuIds(Codec<Holder<Item>> current) {
        return Codec.withAlternative(current, ResourceLocation.CODEC.comapFlatMap(LegacySaveData::findDanmaku,
                item -> BuiltInRegistries.ITEM.getKey(item.value())));
    }

    private static DataResult<Holder<Item>> findDanmaku(ResourceLocation id) {
        if (id.getNamespace().equals("danmaku_api") || id.getNamespace().equals("youkaishomecoming_danmaku")) {
            var dest = BuiltInRegistries.ITEM.getHolder(YoukaisHomecoming.id(id.getPath()));
            if (dest.isPresent()) {
                var item = dest.get().value();
                if (item instanceof DanmakuItem || item instanceof LaserItem
                        || item == YoukaisHomecoming.CUSTOM_RING || item == YoukaisHomecoming.CUSTOM_HOMING) {
                    return DataResult.success(dest.get());
                }
            }
        }
        return DataResult.error(() -> "Unknown legacy item " + id);
    }

    static void loadItems(CompoundTag old, String key, Container inventory, HolderLookup.Provider access) {
        var list = old.getList(key, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size() && i < inventory.getContainerSize(); i++) {
            var entry = list.getCompound(i);
            if (!entry.getBoolean("_null")) inventory.setItem(i, ItemStack.parseOptional(access, entry));
        }
    }

    static FluidVariant fluid(CompoundTag legacy) {
        var id = ResourceLocation.tryParse(legacy.getString("id"));
        if (id == null || !BuiltInRegistries.FLUID.containsKey(id)) return FluidVariant.blank();
        return FluidVariant.of(BuiltInRegistries.FLUID.get(id));
    }

    static long droplets(CompoundTag legacy) {
        return (long) legacy.getInt("amount") * (FluidConstants.BUCKET / 1000);
    }
}


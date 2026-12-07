package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import vectorwing.farmersdelight.common.registry.ModRecipeTypes;
import vectorwing.farmersdelight.common.registry.ModSounds;

import java.util.ArrayList;
import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class CuisineBoardEntity extends BlockEntity {
    private static final TagKey<Item> RICE = TagKey.create(Registries.ITEM, id("cuisine/cooked_rice"));
    private static final TagKey<Item> KELP = TagKey.create(Registries.ITEM, id("cuisine/dried_kelp"));
    private static final TagKey<Item> BAMBOO = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:bamboo"));
    private static final TagKey<Item> RAW_RICE = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:grains/rice"));
    private static final TagKey<Item> SOYBEAN = TagKey.create(Registries.ITEM, id("soybean"));
    private static final TagKey<Item> RAW_PORK = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:foods/raw_pork"));
    private static final TagKey<Item> CARROT = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:vegetables/carrot"));
    private static final TagKey<Item> BROWN_MUSHROOM = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:mushrooms/brown"));
    private static final TagKey<Item> ONION = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:vegetables/onion"));
    private static final TagKey<Item> WITH_CONTAINER = TagKey.create(Registries.ITEM, id("place_with_container"));
    private final List<ItemStack> ingredients = new ArrayList<>();
    private Stage stage = Stage.EMPTY;
    private ItemStack rolled = ItemStack.EMPTY;

    CuisineBoardEntity(BlockPos pos, BlockState state) {
        super(CuisineBoard.ENTITY, pos, state);
    }

    public Stage stage() { return stage; }
    public List<ItemStack> ingredients() { return List.copyOf(ingredients); }
    public ItemStack rolled() { return rolled; }

    boolean add(ItemStack stack, Player player) {
        return add(stack, player, false);
    }

    boolean addSauce(ItemStack sauce, Player player) {
        return !sauce.isEmpty() && add(sauce, player, true);
    }

    private boolean add(ItemStack stack, Player player, boolean fromFlask) {
        if (level == null) return false;
        var next = nextBase(stack);
        if (next != null) {
            if (!level.isClientSide) {
                stage = next;
                consume(stack, player, 1);
                if (completionVisible()) crafted(player);
                changed();
            }
            return true;
        }
        if (stage == Stage.EMPTY && !stack.isEmpty()) return placeFinished(stack, player);
        if (stack.isEmpty() && requiresRoll()) {
            var result = matchingResult();
            if (result.isEmpty()) return false;
            if (!level.isClientSide) {
                rolled = result;
                ingredients.clear();
                stage = Stage.ROLLED;
                crafted(player);
                changed();
            }
            return true;
        }
        if (stack.isEmpty() || base() == null || ingredients.size() == 12) return false;
        var added = new ArrayList<>(ingredients);
        added.add(stack.copyWithCount(1));
        if (recipe(base(), added, false) == null) return false;
        if (!level.isClientSide) {
            ingredients.add(stack.copyWithCount(1));
            if (!fromFlask) consume(stack, player, 1);
            if (completionVisible()) crafted(player);
            changed();
        }
        return true;
    }

    private void crafted(Player player) {
        if (player instanceof ServerPlayer server) CuisineBoard.COMPLETED.award(server);
    }

    private boolean completionVisible() {
        return !requiresRoll() && !completed().isEmpty();
    }

    private boolean requiresRoll() {
        if (stage.requiresRoll()) return true;
        if (stage != Stage.ROLLED || ingredients.isEmpty()) return false;
        var recipe = matchingRecipe();
        return recipe != null && recipe.kind() == CuisineRecipe.Kind.MIXED;
    }

    private @Nullable Stage nextBase(ItemStack stack) {
        if (!ingredients.isEmpty()) return null;
        return switch (stage) {
            case EMPTY -> {
                if (stack.is(BAMBOO)) yield Stage.BAMBOO;
                yield stack.is(RICE) ? Stage.RICE : stack.is(KELP) ? Stage.KELP : null;
            }
            case BAMBOO -> {
                if (stack.is(SOYBEAN)) yield Stage.BAMBOO_SOYBEAN;
                if (stack.is(CARROT)) yield Stage.BAMBOO_CARROT;
                yield stack.is(RAW_RICE) ? Stage.BAMBOO_RICE : null;
            }
            case BAMBOO_RICE -> stack.isEmpty() ? Stage.BAMBOO_CONGEE : null;
            case BAMBOO_SOYBEAN -> stack.is(RAW_PORK) ? Stage.BAMBOO_SOY_PORK : null;
            case BAMBOO_SOY_PORK -> stack.is(RAW_RICE) ? Stage.BAMBOO_PORK_RICE : null;
            case BAMBOO_PORK_RICE -> stack.isEmpty() ? Stage.BAMBOO_PORK : null;
            case BAMBOO_CARROT -> stack.is(BROWN_MUSHROOM) ? Stage.BAMBOO_CARROT_MUSHROOM : null;
            case BAMBOO_CARROT_MUSHROOM -> stack.is(ONION) ? Stage.BAMBOO_CARROT_ONION : null;
            case BAMBOO_CARROT_ONION -> stack.is(RAW_RICE) ? Stage.BAMBOO_CARROT_RICE : null;
            case BAMBOO_CARROT_RICE -> stack.isEmpty() ? Stage.BAMBOO_KAGUYA : null;
            case RICE -> stack.isEmpty() ? Stage.SUSHI : stack.is(RICE) ? Stage.RICE_DOUBLE : null;
            case RICE_DOUBLE -> stack.is(KELP) ? Stage.CALIFORNIA : null;
            case SUSHI -> stack.is(KELP) ? Stage.GUNKAN : null;
            case KELP -> stack.is(RICE) ? Stage.HOSOMAKI : null;
            case HOSOMAKI -> stack.is(RICE) ? Stage.FUTOMAKI : null;
            default -> null;
        };
    }

    private static void consume(ItemStack input, Player player, int count) {
        if (input.isEmpty() || player.isCreative()) return;
        Item remainder = input.getItem().getCraftingRemainingItem();
        boolean leavesContainer = remainder != null && !input.is(WITH_CONTAINER);
        input.shrink(count);
        if (leavesContainer) player.getInventory().placeItemBackInInventory(new ItemStack(remainder, count));
    }

    private boolean placeFinished(ItemStack stack, Player player) {
        if (level == null) return false;
        for (var holder : level.getRecipeManager().getAllRecipesFor(CuisineBoard.RECIPE)) {
            var recipe = holder.value();
            if (!ItemStack.isSameItemSameComponents(recipe.result(), stack)) continue;
            int count = recipe.result().getCount();
            if (stack.getCount() < count) continue;
            if (level.isClientSide) return true;
            if (recipe.base().equals(Stage.SUSHI.base) || recipe.base().equals(Stage.GUNKAN.base)) {
                var toppings = new ArrayList<ItemStack>();
                for (var ingredient : recipe.getIngredients()) {
                    var choices = ingredient.getItems();
                    if (choices.length == 0) return false;
                    toppings.add(choices[0].copyWithCount(1));
                }
                stage = recipe.base().equals(Stage.SUSHI.base) ? Stage.SUSHI : Stage.GUNKAN;
                ingredients.addAll(toppings);
            } else if (recipe.base().equals(Stage.BAMBOO_CONGEE.base)) {
                stage = Stage.BAMBOO_CONGEE;
            } else if (recipe.base().equals(Stage.BAMBOO_PORK.base)) {
                stage = Stage.BAMBOO_PORK;
            } else if (recipe.base().equals(Stage.BAMBOO_KAGUYA.base)) {
                stage = Stage.BAMBOO_KAGUYA;
            } else {
                stage = Stage.ROLLED;
                rolled = stack.copyWithCount(count);
            }
            consume(stack, player, count);
            changed();
            return true;
        }
        return false;
    }

    private @Nullable ResourceLocation base() {
        if (stage.base != null) return stage.base;
        return stage == Stage.ROLLED && !rolled.isEmpty() ? BuiltInRegistries.ITEM.getKey(rolled.getItem()) : null;
    }

    private @Nullable CuisineRecipe recipe(ResourceLocation base, List<ItemStack> used, boolean complete) {
        if (level == null) return null;
        var input = new CuisineRecipe.Input(base, used, complete);
        return level.getRecipeManager().getRecipeFor(CuisineBoard.RECIPE, input, level).map(holder -> holder.value()).orElse(null);
    }

    private ItemStack matchingResult() {
        var match = matchingRecipe();
        return match == null ? ItemStack.EMPTY : match.result().copy();
    }

    private @Nullable CuisineRecipe matchingRecipe() {
        var base = base();
        return base == null ? null : recipe(base, ingredients, true);
    }

    public ItemStack completed() {
        if (requiresRoll()) return ItemStack.EMPTY;
        if (stage == Stage.ROLLED && ingredients.isEmpty()) return rolled.copy();
        return matchingResult();
    }

    boolean take(Player player) {
        ItemStack result = completed();
        if (result.isEmpty()) return false;
        if (level != null && !level.isClientSide) {
            player.getInventory().placeItemBackInInventory(result);
            clear();
        }
        return true;
    }

    boolean cut(ItemStack tool) {
        if (level == null) return false;
        var food = completed();
        if (food.isEmpty()) return false;
        for (var holder : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CUTTING.get())) {
            var recipe = holder.value();
            var inputs = recipe.getIngredients();
            // Cutting board recipes expect Farmer's Delight's own input type in matches().
            if (inputs.isEmpty() || !inputs.getFirst().test(food) || !recipe.getTool().test(tool)) continue;
            if (!level.isClientSide) {
                var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                int fortune = EnchantmentHelper.getItemEnchantmentLevel(enchantments.getOrThrow(Enchantments.FORTUNE), tool);
                for (var result : recipe.getRollableResults()) {
                    var stack = result.rollOutput(level.random, fortune);
                    if (!stack.isEmpty()) Block.popResource(level, worldPosition, stack);
                }
                level.playSound(null, worldPosition, ModSounds.BLOCK_CUTTING_BOARD_KNIFE.get(), SoundSource.BLOCKS, 0.8F, 1);
                clear();
            }
            return true;
        }
        return false;
    }

    public List<Ingredient> hints() {
        var options = new ArrayList<Ingredient>();
        if (level == null) return options;
        if (ingredients.isEmpty()) {
            switch (stage) {
                case EMPTY -> { options.add(Ingredient.of(RICE)); options.add(Ingredient.of(KELP)); options.add(Ingredient.of(BAMBOO)); }
                case BAMBOO -> options.addAll(List.of(Ingredient.of(RAW_RICE), Ingredient.of(SOYBEAN), Ingredient.of(CARROT)));
                case BAMBOO_SOYBEAN -> options.add(Ingredient.of(RAW_PORK));
                case BAMBOO_SOY_PORK, BAMBOO_CARROT_ONION -> options.add(Ingredient.of(RAW_RICE));
                case BAMBOO_CARROT -> options.add(Ingredient.of(BROWN_MUSHROOM));
                case BAMBOO_CARROT_MUSHROOM -> options.add(Ingredient.of(ONION));
                case BAMBOO_RICE, BAMBOO_PORK_RICE, BAMBOO_CARROT_RICE -> options.add(Ingredient.EMPTY);
                case RICE -> { options.add(Ingredient.EMPTY); options.add(Ingredient.of(RICE)); }
                case SUSHI, RICE_DOUBLE -> options.add(Ingredient.of(KELP));
                case KELP, HOSOMAKI -> options.add(Ingredient.of(RICE));
                default -> {}
            }
        }
        if (requiresRoll() && !matchingResult().isEmpty()) return List.of(Ingredient.EMPTY);
        var base = base();
        if (base != null) {
            var input = new CuisineRecipe.Input(base, ingredients, false);
            for (var holder : level.getRecipeManager().getRecipesFor(CuisineBoard.RECIPE, input, level)) {
                options.addAll(holder.value().hints(ingredients));
            }
        }
        return options;
    }

    void clear() {
        stage = Stage.EMPTY;
        ingredients.clear();
        rolled = ItemStack.EMPTY;
        changed();
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider access) {
        super.saveAdditional(tag, access);
        tag.putString("Stage", stage.name());
        var contents = new ListTag();
        for (var stack : ingredients) contents.add(stack.saveOptional(access));
        tag.put("Ingredients", contents);
        if (!rolled.isEmpty()) tag.put("Rolled", rolled.saveOptional(access));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider access) {
        super.loadAdditional(tag, access);
        stage = Stage.fromTag(tag.getString("Stage"));
        ingredients.clear();
        var stored = tag.getList("Ingredients", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(12, stored.size()); i++) {
            var stack = ItemStack.parseOptional(access, stored.getCompound(i));
            if (!stack.isEmpty()) ingredients.add(stack);
        }
        rolled = ItemStack.parseOptional(access, tag.getCompound("Rolled"));
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider access) { return saveWithoutMetadata(access); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    public enum Stage {
        EMPTY(null, false), RICE(null, false), RICE_DOUBLE(null, false), KELP(null, false),
        SUSHI("sushi", false), GUNKAN("gunkan", false), HOSOMAKI("hosomaki", true),
        FUTOMAKI("futomaki", true), CALIFORNIA("california", true), ROLLED(null, false),
        BAMBOO(null, false), BAMBOO_RICE(null, false), BAMBOO_CONGEE("tutu_congee", false),
        BAMBOO_SOYBEAN(null, false), BAMBOO_SOY_PORK(null, false), BAMBOO_PORK_RICE(null, false),
        BAMBOO_PORK("rice_powder_pork", false), BAMBOO_CARROT(null, false), BAMBOO_CARROT_MUSHROOM(null, false),
        BAMBOO_CARROT_ONION(null, false), BAMBOO_CARROT_RICE(null, false), BAMBOO_KAGUYA("kaguya_hime", false);

        private final @Nullable ResourceLocation base;
        private final boolean requiresRoll;

        Stage(@Nullable String base, boolean requiresRoll) {
            this.base = base == null ? null : id(base);
            this.requiresRoll = requiresRoll;
        }

        boolean requiresRoll() { return requiresRoll; }

        private static Stage fromTag(String saved) {
            for (var stage : values()) if (saved.equals(stage.name())) return stage;
            return EMPTY;
        }
    }
}

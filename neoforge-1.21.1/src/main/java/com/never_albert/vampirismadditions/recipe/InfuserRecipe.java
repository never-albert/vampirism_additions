package com.never_albert.vampirismadditions.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.never_albert.vampirismadditions.item.PureLevel;
import com.never_albert.vampirismadditions.registry.ModRecipes;
import de.teamlapen.vampirism.items.VampireSwordItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.stream.Stream;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 InfuserRecipe (NeoForge 1.21.1).
 */
public class InfuserRecipe implements Recipe<InfuserRecipe.InfuserRecipeInput> {
    private final String group;
    private final @Nullable Ingredient ingredient1;
    private final @Nullable Ingredient ingredient2;
    private final @Nullable Ingredient ingredient3;
    private final @Nullable Ingredient ingredient4;
    private final Ingredient item;
    private final ItemStack result1;
    private final ItemStack result2;
    private final ItemStack result3;
    private final Optional<ItemStack> result;
    private final int cookingTime;

    public InfuserRecipe(
        String group,
        Optional<Ingredient> ingredient1,
        Optional<Ingredient> ingredient2,
        Optional<Ingredient> ingredient3,
        Optional<Ingredient> ingredient4,
        Ingredient item,
        Optional<ItemStack> result1,
        Optional<ItemStack> result2,
        Optional<ItemStack> result3,
        Optional<ItemStack> result,
        int cookingTime
    ) {
        this.group = group;
        this.ingredient1 = ingredient1.orElse(null);
        this.ingredient2 = ingredient2.orElse(null);
        this.ingredient3 = ingredient3.orElse(null);
        this.ingredient4 = ingredient4.orElse(null);
        this.item = item;
        this.result1 = result1.orElse(ItemStack.EMPTY);
        this.result2 = result2.orElse(ItemStack.EMPTY);
        this.result3 = result3.orElse(ItemStack.EMPTY);
        this.result = result;
        this.cookingTime = cookingTime;
    }

    public Optional<Ingredient> ingredient1() { return Optional.ofNullable(ingredient1); }
    public Optional<Ingredient> ingredient2() { return Optional.ofNullable(ingredient2); }
    public Optional<Ingredient> ingredient3() { return Optional.ofNullable(ingredient3); }
    public Optional<Ingredient> ingredient4() { return Optional.ofNullable(ingredient4); }
    public Ingredient item() { return item; }
    public ItemStack result1() { return result1.copy(); }
    public ItemStack result2() { return result2.copy(); }
    public ItemStack result3() { return result3.copy(); }
    public Optional<ItemStack> result() { return result.map(ItemStack::copy); }
    public int cookingTime() { return cookingTime; }

    @Override
    public @NotNull String getGroup() { return group; }

    @Override
    public boolean matches(@NotNull InfuserRecipeInput input, @NotNull Level level) {
        return this.item.test(input.item())
            && ((this.ingredient1 == null && input.input1().isEmpty()) || (this.ingredient1 != null && this.ingredient1.test(input.input1())))
            && ((this.ingredient2 == null && input.input2().isEmpty()) || (this.ingredient2 != null && this.ingredient2.test(input.input2())))
            && ((this.ingredient3 == null && input.input3().isEmpty()) || (this.ingredient3 != null && this.ingredient3.test(input.input3())))
            && ((this.ingredient4 == null && input.input4().isEmpty()) || (this.ingredient4 != null && this.ingredient4.test(input.input4())));
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull InfuserRecipeInput input, @NotNull HolderLookup.Provider registries) {
        int pureLevel = Stream.of(input.input1(), input.input2(), input.input3(), input.input4())
            .filter(s -> !s.isEmpty())
            .mapToInt(PureLevel::getLevel)
            .filter(l -> l >= 0)
            .min()
            .orElse(-1);
        ItemStack out = this.result.map(ItemStack::copy).orElseGet(() -> input.item().copyWithCount(1));
        if (out.getItem() instanceof VampireSwordItem sword) {
            sword.setCharged(out, 1.0F);
        }
        if (pureLevel >= 0) {
            PureLevel.pureBlood(out, pureLevel);
        }
        return out;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) { return true; }

    @Override
    public @NotNull ItemStack getResultItem(@NotNull HolderLookup.Provider registries) {
        return this.result.map(ItemStack::copy).orElse(ItemStack.EMPTY);
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return ModRecipes.INFUSER.get();
    }

    @Override
    public @NotNull RecipeType<?> getType() {
        return ModRecipes.INFUSER_TYPE.get();
    }

    public record InfuserRecipeInput(ItemStack input1, ItemStack input2, ItemStack input3, ItemStack input4, ItemStack item) implements RecipeInput {
        @Override
        public @NotNull ItemStack getItem(int index) {
            return switch (index) {
                case 0 -> this.input1;
                case 1 -> this.input2;
                case 2 -> this.input3;
                case 3 -> this.input4;
                case 4 -> this.item;
                default -> throw new IllegalArgumentException("Invalid slot " + index);
            };
        }

        @Override
        public int size() { return 5; }
    }

    public static final class Serializer implements RecipeSerializer<InfuserRecipe> {
        public static final MapCodec<InfuserRecipe> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(InfuserRecipe::getGroup),
            Ingredient.CODEC.optionalFieldOf("ingredient1").forGetter(InfuserRecipe::ingredient1),
            Ingredient.CODEC.optionalFieldOf("ingredient2").forGetter(InfuserRecipe::ingredient2),
            Ingredient.CODEC.optionalFieldOf("ingredient3").forGetter(InfuserRecipe::ingredient3),
            Ingredient.CODEC.optionalFieldOf("ingredient4").forGetter(InfuserRecipe::ingredient4),
            Ingredient.CODEC.fieldOf("item").forGetter(InfuserRecipe::item),
            ItemStack.STRICT_CODEC.optionalFieldOf("result1").forGetter(r -> r.result1.isEmpty() ? Optional.empty() : Optional.of(r.result1)),
            ItemStack.STRICT_CODEC.optionalFieldOf("result2").forGetter(r -> r.result2.isEmpty() ? Optional.empty() : Optional.of(r.result2)),
            ItemStack.STRICT_CODEC.optionalFieldOf("result3").forGetter(r -> r.result3.isEmpty() ? Optional.empty() : Optional.of(r.result3)),
            ItemStack.STRICT_CODEC.optionalFieldOf("result").forGetter(r -> r.result),
            Codec.INT.optionalFieldOf("cookingtime", 200).forGetter(InfuserRecipe::cookingTime)
        ).apply(inst, InfuserRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, InfuserRecipe> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public @NotNull InfuserRecipe decode(@NotNull RegistryFriendlyByteBuf buf) {
                String group = buf.readUtf();
                Optional<Ingredient> i1 = buf.readBoolean() ? Optional.of(Ingredient.CONTENTS_STREAM_CODEC.decode(buf)) : Optional.empty();
                Optional<Ingredient> i2 = buf.readBoolean() ? Optional.of(Ingredient.CONTENTS_STREAM_CODEC.decode(buf)) : Optional.empty();
                Optional<Ingredient> i3 = buf.readBoolean() ? Optional.of(Ingredient.CONTENTS_STREAM_CODEC.decode(buf)) : Optional.empty();
                Optional<Ingredient> i4 = buf.readBoolean() ? Optional.of(Ingredient.CONTENTS_STREAM_CODEC.decode(buf)) : Optional.empty();
                Ingredient item = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
                Optional<ItemStack> r1 = buf.readBoolean() ? Optional.of(ItemStack.STREAM_CODEC.decode(buf)) : Optional.empty();
                Optional<ItemStack> r2 = buf.readBoolean() ? Optional.of(ItemStack.STREAM_CODEC.decode(buf)) : Optional.empty();
                Optional<ItemStack> r3 = buf.readBoolean() ? Optional.of(ItemStack.STREAM_CODEC.decode(buf)) : Optional.empty();
                Optional<ItemStack> res = buf.readBoolean() ? Optional.of(ItemStack.STREAM_CODEC.decode(buf)) : Optional.empty();
                int time = buf.readVarInt();
                return new InfuserRecipe(group, i1, i2, i3, i4, item, r1, r2, r3, res, time);
            }

            @Override
            public void encode(@NotNull RegistryFriendlyByteBuf buf, @NotNull InfuserRecipe r) {
                buf.writeUtf(r.group);
                writeOptIng(buf, r.ingredient1);
                writeOptIng(buf, r.ingredient2);
                writeOptIng(buf, r.ingredient3);
                writeOptIng(buf, r.ingredient4);
                Ingredient.CONTENTS_STREAM_CODEC.encode(buf, r.item);
                writeOptStack(buf, r.result1);
                writeOptStack(buf, r.result2);
                writeOptStack(buf, r.result3);
                writeOptStack(buf, r.result.orElse(ItemStack.EMPTY));
                buf.writeVarInt(r.cookingTime);
            }

            private void writeOptIng(RegistryFriendlyByteBuf buf, @Nullable Ingredient ing) {
                buf.writeBoolean(ing != null);
                if (ing != null) Ingredient.CONTENTS_STREAM_CODEC.encode(buf, ing);
            }

            private void writeOptStack(RegistryFriendlyByteBuf buf, ItemStack stack) {
                buf.writeBoolean(!stack.isEmpty());
                if (!stack.isEmpty()) ItemStack.STREAM_CODEC.encode(buf, stack);
            }
        };

        @Override public @NotNull MapCodec<InfuserRecipe> codec() { return CODEC; }
        @Override public @NotNull StreamCodec<RegistryFriendlyByteBuf, InfuserRecipe> streamCodec() { return STREAM_CODEC; }
    }
}

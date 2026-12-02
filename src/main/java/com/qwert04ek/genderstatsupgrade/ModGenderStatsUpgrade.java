package com.qwert04ek.genderstatsupgrade;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

public class ModGenderStatsUpgrade implements ModInitializer {
    public static final String MOD_ID = "modgenderstatsupgrade";

    public static final Item DESTINY_BOOK = new Item(new Item.Properties().stacksTo(1)) {
        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();

            if (tag.contains("ChosenGender")) {
                if (!level.isClientSide) {
                    String gender = tag.getString("ChosenGender");
                    player.displayClientMessage(Component.literal("§eТы уже выбрал свой путь: " + gender), true);
                }
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
            }

            if (level.isClientSide) {
                Minecraft.getInstance().setScreen(new GenderSelectScreen(
                        () -> applyChoice(player, stack, "§9Мальчик"),
                        () -> applyChoice(player, stack, "§dДевочка")
                ));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
    };

    private static void applyChoice(Player player, ItemStack stack, String gender) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putString("ChosenGender", gender);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

        player.displayClientMessage(Component.literal("§aСудьба определена! Теперь ты: " + gender), false);

        if (gender.contains("Мальчик")) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, Integer.MAX_VALUE, 0, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, Integer.MAX_VALUE, 0, false, false));
        } else {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, Integer.MAX_VALUE, 0, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.JUMP, Integer.MAX_VALUE, 0, false, false));
        }
    }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath(MOD_ID, "destiny_book"), DESTINY_BOOK);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            var player = handler.getPlayer();
            if (!player.getTags().contains("gsu_got_book")) {
                ItemStack book = new ItemStack(DESTINY_BOOK);
                book.set(DataComponents.CUSTOM_NAME, Component.literal("§6§lКнига Судьбы"));
                player.getInventory().add(book);
                player.addTag("gsu_got_book");
                player.sendSystemMessage(Component.literal("§6[GSU] §fОткрой §eКнигу Судьбы §fв руке (ПКМ), чтобы выбрать пол и навыки!"));
            }
        });
    }
}

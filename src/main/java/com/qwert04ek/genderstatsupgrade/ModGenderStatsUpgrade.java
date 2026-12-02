package com.qwert04ek.genderstatsupgrade;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

public class ModGenderStatsUpgrade implements ModInitializer {
    public static final String MOD_ID = "modgenderstatsupgrade";

    private static final ResourceLocation BOY_DAMAGE_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "boy_damage");
    private static final ResourceLocation BOY_MINING_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "boy_mining");
    private static final ResourceLocation GIRL_SPEED_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "girl_speed");
    private static final ResourceLocation GIRL_JUMP_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "girl_jump");

    public static final Item DESTINY_BOOK = new Item(new Item.Properties().stacksTo(1)) {
        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();

            if (tag.contains("ChosenGender") || player.getTags().contains("gsu_boy") || player.getTags().contains("gsu_girl")) {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.literal("§eТы уже выбрал свой путь!"), true);
                }
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
            }

            if (level.isClientSide) {
                Minecraft.getInstance().setScreen(new GenderSelectScreen(
                        () -> applyChoice(player, stack, "boy"),
                        () -> applyChoice(player, stack, "girl")
                ));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
    };

    private static void applyChoice(Player player, ItemStack stack, String type) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putString("ChosenGender", type);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

        // Эффект потемнения и головокружения на 4 секунды (80 тиков)
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false));
        player.level().playSound(player, player.blockPosition(), SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 0.7f, 1.2f);

        if (type.equals("boy")) {
            player.addTag("gsu_boy");
            player.displayClientMessage(Component.literal("§9§lВы стали мальчиком! Теперь вы сильны и быстро копаете!"), true);
        } else {
            player.addTag("gsu_girl");
            player.displayClientMessage(Component.literal("§d§lВы стали девочкой! Теперь вы быстры и высоко прыгаете!"), true);
        }

        applyPermanentStats(player);
    }

    public static void applyPermanentStats(Player player) {
        if (player.getTags().contains("gsu_boy")) {
            addAttr(player.getAttribute(Attributes.ATTACK_DAMAGE), BOY_DAMAGE_ID, 3.0);
            addAttr(player.getAttribute(Attributes.BLOCK_BREAK_SPEED), BOY_MINING_ID, 0.5);
        } else if (player.getTags().contains("gsu_girl")) {
            addAttr(player.getAttribute(Attributes.MOVEMENT_SPEED), GIRL_SPEED_ID, 0.03);
            addAttr(player.getAttribute(Attributes.JUMP_STRENGTH), GIRL_JUMP_ID, 0.15);
        }
    }

    private static void addAttr(AttributeInstance attr, ResourceLocation id, double amount) {
        if (attr != null && !attr.hasModifier(id)) {
            attr.addPermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath(MOD_ID, "destiny_book"), DESTINY_BOOK);

        // Выдача книги при первом входе и восстановление статов при перезаходе
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            applyPermanentStats(player);
            if (!player.getTags().contains("gsu_got_book")) {
                ItemStack book = new ItemStack(DESTINY_BOOK);
                book.set(DataComponents.CUSTOM_NAME, Component.literal("§6§lКнига Судьбы"));
                player.getInventory().add(book);
                player.addTag("gsu_got_book");
                player.sendSystemMessage(Component.literal("§6[GSU] §fОткрой §eКнигу Судьбы §fв руке (ПКМ), чтобы выбрать пол и навыки!"));
            }
        });

        // Возвращаем бонусы после смерти и возрождения!
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (oldPlayer.getTags().contains("gsu_boy")) newPlayer.addTag("gsu_boy");
            if (oldPlayer.getTags().contains("gsu_girl")) newPlayer.addTag("gsu_girl");
            if (oldPlayer.getTags().contains("gsu_got_book")) newPlayer.addTag("gsu_got_book");
            applyPermanentStats(newPlayer);
        });
    }
}

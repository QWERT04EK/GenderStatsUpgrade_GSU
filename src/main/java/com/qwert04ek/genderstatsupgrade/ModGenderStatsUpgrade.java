package com.qwert04ek.genderstatsupgrade;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ModGenderStatsUpgrade implements ModInitializer, ClientModInitializer {
    public static final String MOD_ID = "modgenderstatsupgrade";
        private static final Map<UUID, ModNetworking.VisualData> SERVER_VISUALS = new HashMap<>();

    public static ModNetworking.VisualData getServerVisual(Player player, boolean isGirl, boolean isMommy) {
        return SERVER_VISUALS.computeIfAbsent(player.getUUID(), id -> ModNetworking.VisualData.defaultData(isGirl, isMommy));
    }


    public static final Item DESTINY_BOOK = new Item(new Item.Properties().stacksTo(1)) {
        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);

            if (level.isClientSide) {
                if (player.getTags().contains("gsu_boy")) {
                    Minecraft.getInstance().setScreen(new SkillTreeScreen(player, true));
                } else if (player.getTags().contains("gsu_girl")) {
                    Minecraft.getInstance().setScreen(new SkillTreeScreen(player, false));
                } else {
                    Minecraft.getInstance().setScreen(new GenderSelectScreen(
                            () -> {
                                player.addTag("gsu_boy");
                                ClientPlayNetworking.send(new ModNetworking.ActionPayload("choose_boy", 0.0F));
                            },
                            () -> {
                                player.addTag("gsu_girl");
                                ClientPlayNetworking.send(new ModNetworking.ActionPayload("choose_girl", 0.0F));
                            }
                    ));
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
    };

    public static void handleChooseGender(ServerPlayer player, String type) {
        if (player.getTags().contains("gsu_boy") || player.getTags().contains("gsu_girl")) return;

        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 90, 0, false, false));
        player.level().playSound(null, player.blockPosition(), SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 0.8f, 1.1f);

        if (type.equals("boy")) {
            player.addTag("gsu_boy");
            player.displayClientMessage(Component.literal("§9§lВы стали мальчиком! Откройте книгу снова для прокачки!"), true);
        } else {
            player.addTag("gsu_girl");
           SERVER_VISUALS.put(player.getUUID(), ModNetworking.VisualData.defaultData(true, false));
            player.displayClientMessage(Component.literal("§d§lВы стали девочкой! Откройте книгу для прокачки и внешности!"), true);
        }
        ModNetworking.broadcastVisuals(player);
    }

            public static void handleUpdateVisual(ServerPlayer player, String param, float value) {
        if (!player.getTags().contains("gsu_girl")) return;
        boolean isMommy = player.getTags().contains("gsu_mommy");
        ModNetworking.VisualData cur = getServerVisual(player, true, isMommy);

        float size = cur.bustSize();
        float cleavage = cur.cleavage();
        float yOffset = cur.yOffset();
        float angle = cur.angle();
        float physics = cur.physics();
        boolean armor = cur.showOnArmor();

        switch (param) {
            case "size" -> size = Math.max(0.0F, Math.min(isMommy ? 10.0F : 5.0F, value));
            case "cleavage" -> cleavage = Math.max(0.0F, Math.min(1.5F, value));
            case "yoffset" -> yOffset = Math.max(0.0F, Math.min(1.0F, value));
            case "angle" -> angle = Math.max(0.0F, Math.min(1.5F, value));
            case "physics" -> physics = Math.max(0.0F, Math.min(3.0F, value));
            case "armor" -> armor = (value > 0.5F);
        }

        SERVER_VISUALS.put(player.getUUID(), new ModNetworking.VisualData(true, size, cleavage, yOffset, angle, physics, armor, isMommy));
        ModNetworking.broadcastVisuals(player);
    }

    public static void handleBecomeMommy(ServerPlayer player) {
        if (!player.getTags().contains("gsu_girl") || player.getTags().contains("gsu_mommy")) return;

        player.addTag("gsu_mommy");
        ModNetworking.VisualData cur = getServerVisual(player, true, true);
        SERVER_VISUALS.put(player.getUUID(), new ModNetworking.VisualData(true, 6.0F, cur.cleavage(), cur.yOffset(), cur.angle(), cur.physics(), cur.showOnArmor(), true));

        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_SCREAM, SoundSource.PLAYERS, 1.0f, 0.7f);
        player.level().playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.8f, 0.8f);
        player.displayClientMessage(Component.literal("§4§lПУТИ НАЗАД НЕТ! Вы стали Мамочкой навсегда (размер открыт до 1000%)!"), true);

        applyTreeAttributes(player);
        ModNetworking.broadcastVisuals(player);
    }



    public static void handleUnlockNode(ServerPlayer player, String nodeId) {
        String tag = "gsu_node_" + nodeId;
        if (player.getTags().contains(tag)) return;

        int cost = switch (nodeId) {
            case "boy_1", "girl_1" -> 3;
            case "boy_2", "girl_2" -> 5;
            case "boy_3", "girl_3" -> 8;
            case "boy_4", "girl_4" -> 12;
            default -> 999;
        };

        if (player.experienceLevel >= cost) {
            player.giveExperienceLevels(-cost);
            player.addTag(tag);
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.3f);
            applyTreeAttributes(player);
        }
    }

    public static void applyTreeAttributes(Player player) {
        if (player.getTags().contains("gsu_node_boy_1"))
            setAttr(player.getAttribute(Attributes.ATTACK_DAMAGE), "boy_1", 2.0);
        if (player.getTags().contains("gsu_node_boy_2"))
            setAttr(player.getAttribute(Attributes.BLOCK_BREAK_SPEED), "boy_2", 0.4);
        if (player.getTags().contains("gsu_node_boy_3")) {
            setAttr(player.getAttribute(Attributes.MAX_HEALTH), "boy_3_hp", 4.0);
            setAttr(player.getAttribute(Attributes.KNOCKBACK_RESISTANCE), "boy_3_kb", 0.4);
        }
        if (player.getTags().contains("gsu_node_boy_4")) {
            setAttr(player.getAttribute(Attributes.ATTACK_DAMAGE), "boy_4_dmg", 3.0);
            setAttr(player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE), "boy_4_rng", 1.0);
        }

        if (player.getTags().contains("gsu_node_girl_1"))
            setAttr(player.getAttribute(Attributes.MOVEMENT_SPEED), "girl_1", 0.02);
        if (player.getTags().contains("gsu_node_girl_2")) {
            setAttr(player.getAttribute(Attributes.JUMP_STRENGTH), "girl_2_jmp", 0.14);
            setAttr(player.getAttribute(Attributes.SAFE_FALL_DISTANCE), "girl_2_fall", 4.0);
        }
        if (player.getTags().contains("gsu_node_girl_3")) {
            setAttr(player.getAttribute(Attributes.MAX_HEALTH), "girl_3_hp", 4.0);
            setAttr(player.getAttribute(Attributes.LUCK), "girl_3_luck", 2.0);
        }
        if (player.getTags().contains("gsu_node_girl_4")) {
            setAttr(player.getAttribute(Attributes.MOVEMENT_SPEED), "girl_4_spd", 0.025);
            setAttr(player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE), "girl_4_rng", 1.5);
        }

        AttributeInstance scaleAttr = player.getAttribute(Attributes.SCALE);
        ResourceLocation mommyScaleId = ResourceLocation.fromNamespaceAndPath(MOD_ID, "mommy_scale");
        if (player.getTags().contains("gsu_mommy")) {
            setAttr(scaleAttr, "mommy_scale", 0.5);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Integer.MAX_VALUE, 0, false, false));
        } else if (scaleAttr != null && scaleAttr.hasModifier(mommyScaleId)) {
            scaleAttr.removeModifier(mommyScaleId);
        }
    }

    private static void setAttr(AttributeInstance attr, String name, double amount) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(MOD_ID, name);
        if (attr != null && !attr.hasModifier(id)) {
            attr.addPermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public void onInitialize() {
        ModNetworking.registerServer();
        Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath(MOD_ID, "destiny_book"), DESTINY_BOOK);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            applyTreeAttributes(player);
            ModNetworking.broadcastVisuals(player);

            if (!player.getTags().contains("gsu_got_book")) {
                ItemStack book = new ItemStack(DESTINY_BOOK);
                book.set(DataComponents.CUSTOM_NAME, Component.literal("§6§lКнига Судьбы"));
                player.getInventory().add(book);
                player.addTag("gsu_got_book");
                player.sendSystemMessage(Component.literal("§6[GSU] §fОткрой §eКнигу Судьбы §fв руке (ПКМ)!"));
            }
        });

        EntityTrackingEvents.START_TRACKING.register((entity, player) -> {
            if (entity instanceof ServerPlayer target) {
                ModNetworking.broadcastVisuals(target);
            }
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            for (String tag : oldPlayer.getTags()) {
                if (tag.startsWith("gsu_")) {
                    newPlayer.addTag(tag);
                }
            }
            applyTreeAttributes(newPlayer);
            newPlayer.setHealth(newPlayer.getMaxHealth());
            ModNetworking.broadcastVisuals(newPlayer);
        });
    }

    @Override
    public void onInitializeClient() {
        ModNetworking.registerClient();
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
            if (entityType == EntityType.PLAYER && entityRenderer instanceof PlayerRenderer playerRenderer) {
                registrationHelper.register(new GenderFeatureRenderer(playerRenderer));
            }
        });
    }
}

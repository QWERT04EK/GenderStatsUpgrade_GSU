package com.qwert04ek.genderstatsupgrade;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ModGenderStatsUpgrade implements ModInitializer, ClientModInitializer {
    public static final String MOD_ID = "modgenderstatsupgrade";
    private static final Map<UUID, ModNetworking.VisualData> SERVER_VISUALS = new HashMap<>();
    private static final Map<UUID, Long> LOVE_COOLDOWN = new HashMap<>();
    private static int tickCounter = 0;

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

    public static final Item LOVE_GRIMOIRE = new Item(new Item.Properties().stacksTo(1)) {
        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                handleEndlessLove(sp);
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
        float maxLim = player.getTags().contains("gsu_giga_mommy") ? 500.0F
                : (player.getTags().contains("gsu_mega_mommy") ? 100.0F : (isMommy ? 10.0F : 5.0F));
        float size = cur.bustSize(), cleavage = cur.cleavage(), yOffset = cur.yOffset(), angle = cur.angle(), physics = cur.physics();
        boolean armor = cur.showOnArmor();
        switch (param) {
            case "size" -> size = Math.max(0.0F, Math.min(maxLim, value));
            case "cleavage" -> cleavage = Math.max(0.0F, Math.min(1.5F, value));
            case "yoffset" -> yOffset = Math.max(0.0F, Math.min(1.0F, value));
            case "angle" -> angle = Math.max(0.0F, Math.min(1.5F, value));
            case "physics" -> physics = Math.max(0.0F, Math.min(3.0F, value));
            case "armor" -> armor = (value > 0.5F);
        }
        SERVER_VISUALS.put(player.getUUID(), new ModNetworking.VisualData(true, size, cleavage, yOffset, angle, physics, armor, isMommy));
        ModNetworking.broadcastVisuals(player);
    }

    public static void handleEvolveMommy(ServerPlayer player) {
        if (!player.getTags().contains("gsu_girl")) return;
        ModNetworking.VisualData cur = getServerVisual(player, true, true);
        if (!player.getTags().contains("gsu_mommy")) {
            player.addTag("gsu_mommy");
            SERVER_VISUALS.put(player.getUUID(), new ModNetworking.VisualData(true, 6.0F, cur.cleavage(), cur.yOffset(), cur.angle(), cur.physics(), cur.showOnArmor(), true));
            player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_SCREAM, SoundSource.PLAYERS, 1.0f, 0.7f);
            player.displayClientMessage(Component.literal("§4§lВЫ СТАЛИ МАМОЧКОЙ (3 БЛОКА)! Открыта ветка Покровительницы!"), true);
        } else if (!player.getTags().contains("gsu_mega_mommy")) {
            player.addTag("gsu_mega_mommy");
            SERVER_VISUALS.put(player.getUUID(), new ModNetworking.VisualData(true, 35.0F, cur.cleavage(), cur.yOffset(), cur.angle(), cur.physics(), cur.showOnArmor(), true));
            player.level().playSound(null, player.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.PLAYERS, 1.0f, 0.6f);
            player.displayClientMessage(Component.literal("§5§lМЕГА-МАМОЧКА (6 БЛОКОВ)! Ползунок открыт до 10 000%!"), true);
        } else if (!player.getTags().contains("gsu_giga_mommy")) {
            player.addTag("gsu_giga_mommy");
            SERVER_VISUALS.put(player.getUUID(), new ModNetworking.VisualData(true, 150.0F, cur.cleavage(), cur.yOffset(), cur.angle(), cur.physics(), cur.showOnArmor(), true));
            player.level().playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0f, 0.6f);
            player.displayClientMessage(Component.literal("§6§lГИГА-МАМОЧКА (12 БЛОКОВ)! Ползунок открыт до 50 000%!"), true);
        }
        applyTreeAttributes(player);
        ModNetworking.broadcastVisuals(player);
    }

    public static void handleEndlessLove(ServerPlayer player) {
        if (!player.getTags().contains("gsu_node_mommy_3")) {
            player.displayClientMessage(Component.literal("§cСначала изучите «Бескрайнюю любовь» в Книге Судьбы!"), true);
            return;
        }
        if (!(player.level() instanceof ServerLevel serverLevel)) return;
        long now = serverLevel.getGameTime();
        long readyAt = LOVE_COOLDOWN.getOrDefault(player.getUUID(), 0L);
        if (now < readyAt) {
            player.displayClientMessage(Component.literal("§e⏳ Перезарядка «Бескрайней любви»: §f" + ((readyAt - now) / 20 + 1) + " сек."), true);
            return;
        }
        List<Mob> mobs = serverLevel.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(16.0), m -> m instanceof Enemy && m.isAlive());
        int count = 0;
        for (Mob mob : mobs) {
            mob.addTag("gsu_charmed");
            mob.setTarget(null);
            mob.setLastHurtByMob(null);
            mob.setAggressive(false);
            mob.targetSelector.removeAllGoals(goal -> true);
            mob.setCustomName(Component.literal("§d♥ Подопечный " + player.getName().getString()));
mob.setCustomNameVisible(true);
mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, Integer.MAX_VALUE, 1));
mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, Integer.MAX_VALUE, 1));
serverLevel.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getY() + 1.5, mob.getZ(), 10, 0.4, 0.4, 0.4, 0.1);
count++;
}
LOVE_COOLDOWN.put(player.getUUID(), now + 400L);
serverLevel.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 2.0, player.getZ(), 40, 3.0, 1.5, 3.0, 0.1);
player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 1.4f);
player.displayClientMessage(Component.literal("§d§l♥ БЕСКРАЙНЯЯ ЛЮБОВЬ! Очаровано подопечных: §e" + count), true);
}public static void handleUnlockNode(ServerPlayer player, String nodeId) {
        String tag = "gsu_node_" + nodeId;
        if (player.getTags().contains(tag)) return;
        int cost = switch (nodeId) {
            case "boy_1", "girl_1" -> 3;
            case "boy_2", "girl_2", "mommy_1" -> 5;
            case "boy_3", "girl_3" -> 8;
            case "mommy_2" -> 10;
            case "boy_4", "girl_4" -> 12;
            case "mommy_3" -> 15;
            case "mommy_4" -> 25;
            default -> 999;
        };
        if (player.experienceLevel >= cost) {
            player.giveExperienceLevels(-cost);
            player.addTag(tag);
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.3f);
            if (nodeId.equals("mommy_3")) {
                ItemStack grimoire = new ItemStack(LOVE_GRIMOIRE);
                grimoire.set(DataComponents.CUSTOM_NAME, Component.literal("§d§lГримуар Бескрайней Любви"));
                player.getInventory().add(grimoire);
                player.sendSystemMessage(Component.literal("§d[GSU] §fВы получили §dГримуар Бескрайней Любви§f!"));
            }
            applyTreeAttributes(player);
        }
    }

    public static void applyTreeAttributes(Player player) {
        if (player.getTags().contains("gsu_node_boy_1")) setAttr(player.getAttribute(Attributes.ATTACK_DAMAGE), "boy_1", 2.0);
        if (player.getTags().contains("gsu_node_boy_2")) setAttr(player.getAttribute(Attributes.BLOCK_BREAK_SPEED), "boy_2", 0.4);
        if (player.getTags().contains("gsu_node_boy_3")) {
            setAttr(player.getAttribute(Attributes.MAX_HEALTH), "boy_3_hp", 4.0);
            setAttr(player.getAttribute(Attributes.KNOCKBACK_RESISTANCE), "boy_3_kb", 0.4);
        }
        if (player.getTags().contains("gsu_node_boy_4")) {
            setAttr(player.getAttribute(Attributes.ATTACK_DAMAGE), "boy_4_dmg", 3.0);
            setAttr(player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE), "boy_4_rng", 1.0);
        }
        if (player.getTags().contains("gsu_node_girl_1")) setAttr(player.getAttribute(Attributes.MOVEMENT_SPEED), "girl_1", 0.02);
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
        if (player.getTags().contains("gsu_node_mommy_4")) setAttr(player.getAttribute(Attributes.MAX_HEALTH), "mommy_4_hp", 20.0);

        AttributeInstance scaleAttr = player.getAttribute(Attributes.SCALE);
        ResourceLocation mommyScaleId = ResourceLocation.fromNamespaceAndPath(MOD_ID, "mommy_scale");
        if (scaleAttr != null && scaleAttr.hasModifier(mommyScaleId)) scaleAttr.removeModifier(mommyScaleId);

        if (player.getTags().contains("gsu_giga_mommy")) {
            setAttr(scaleAttr, "mommy_scale", 5.0);
            setAttr(player.getAttribute(Attributes.KNOCKBACK_RESISTANCE), "giga_kb", 1.0);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Integer.MAX_VALUE, 2, false, false));
        } else if (player.getTags().contains("gsu_mega_mommy")) {
            setAttr(scaleAttr, "mommy_scale", 2.0);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Integer.MAX_VALUE, 1, false, false));
        } else if (player.getTags().contains("gsu_mommy")) {
            setAttr(scaleAttr, "mommy_scale", 0.5);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Integer.MAX_VALUE, 0, false, false));
        }
    }

    private static void setAttr(AttributeInstance attr, String name, double amount) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(MOD_ID, name);
        if (attr != null && !attr.hasModifier(id)) attr.addPermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
    }

    @Override
    public void onInitialize() {
        ModNetworking.registerServer();
        Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath(MOD_ID, "destiny_book"), DESTINY_BOOK);
        Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath(MOD_ID, "love_grimoire"), LOVE_GRIMOIRE);

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tickCounter++;
            if (tickCounter % 10 != 0) return;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (player.getTags().contains("gsu_node_mommy_1")) {
                    List<ServerPlayer> allies = player.serverLevel().getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(12.0), p -> p != player);
                    for (ServerPlayer ally : allies) {
                        ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
                        ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false));
                    }
                }
                if (player.getTags().contains("gsu_node_mommy_3")) {
                    List<Mob> charmed = player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24.0), m -> m.getTags().contains("gsu_charmed"));
                    List<Mob> enemies = player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(20.0), m -> m instanceof Enemy && !m.getTags().contains("gsu_charmed"));
                    for (Mob bodyguard : charmed) {
                        if (bodyguard.getTarget() instanceof Player) { bodyguard.setTarget(null); bodyguard.setAggressive(false); }
                        if (!enemies.isEmpty() && (bodyguard.getTarget() == null || !bodyguard.getTarget().isAlive())) bodyguard.setTarget(enemies.get(0));
                    }
                }
            }
        });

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
            if (entity instanceof ServerPlayer target) ModNetworking.broadcastVisuals(target);
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            for (String tag : oldPlayer.getTags()) if (tag.startsWith("gsu_")) newPlayer.addTag(tag);
            applyTreeAttributes(newPlayer);
            newPlayer.setHealth(newPlayer.getMaxHealth());
            ModNetworking.broadcastVisuals(newPlayer);
        });
    }

    @Override
    public void onInitializeClient() {
        ModNetworking.registerClient();
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
            if (entityType == EntityType.PLAYER && entityRenderer instanceof PlayerRenderer playerRenderer) registrationHelper.register(new GenderFeatureRenderer(playerRenderer));
        });
    }
}

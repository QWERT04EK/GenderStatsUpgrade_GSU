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

        float size = cur.bustSize();
        float cleavage = cur.cleavage();
        float yOffset = cur.yOffset();
        float angle = cur.angle();
        float physics = cur.physics();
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

    // Активная способность: БЕСКРАЙНЯЯ ЛЮБОВЬ (влюбляет мобов в радиусе 16 блоков!)
    public static void handleEndlessLove(ServerPlayer player) {
        if (!player.getTags().contains("gsu_node_mommy_3")) return;
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        AABB box = player.getBoundingBox().inflate(16.0);
        List<Mob> mobs = serverLevel.getEntitiesOfClass(Mob.class, box, m -> m instanceof Enemy && m.isAlive());

        int count = 0;
        for (Mob mob : mobs) {
            mob.addTag("gsu_charmed");
            mob.setTarget(null);
            mob.setCustomName(Component.literal("§d♥ Подопечный " + player.getName().getString()));
            mob.setCustomNameVisible(true);
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, Integer.MAX_VALUE, 1));
            mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, Integer.MAX_VALUE, 1));
            serverLevel.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getY() + 1.5, mob.getZ(), 10, 0.4, 0.4, 0.4, 0.1);
            count++;
        }

        serverLevel.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 2.0, player.getZ(), 40, 3.0, 1.5, 3.0, 0.1);
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 1.4f);
        player.displayClientMessage(Component.literal("§d§l♥ БЕСКРАЙНЯЯ ЛЮБОВЬ! Очаровано подопечных: §e" + count), true);
    }

    public static void handleUnlockNode(ServerPlayer player, String nodeId) {
        String tag = "gsu_node_" + nodeId;
        if (player.getTags().contains(tag)) return;

        int cost = switch (nodeId) {
            case "boy_1", "girl_1" -> 3;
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

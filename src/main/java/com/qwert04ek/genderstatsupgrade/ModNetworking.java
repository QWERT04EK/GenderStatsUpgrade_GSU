package com.qwert04ek.genderstatsupgrade;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ModNetworking {
    // Клиентское хранилище параметров всех игроков на сервере для 3D-рендера
    public static final Map<UUID, VisualData> CLIENT_VISUALS = new HashMap<>();

    public record VisualData(boolean isGirl, float bustSize, boolean isMommy) {}

    // Пакет действий (выбор пола, прокачка, настройка внешности) -> на Сервер
    public record ActionPayload(String action, float value) implements CustomPacketPayload {
        public static final Type<ActionPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(ModGenderStatsUpgrade.MOD_ID, "gsu_action")
        );
        public static final StreamCodec<FriendlyByteBuf, ActionPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, ActionPayload::action,
                ByteBufCodecs.FLOAT, ActionPayload::value,
                ActionPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // Пакет синхронизации внешности от Сервера ко всем Игрокам
    public record SyncVisualPayload(UUID playerUuid, boolean isGirl, float bustSize, boolean isMommy) implements CustomPacketPayload {
        public static final Type<SyncVisualPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(ModGenderStatsUpgrade.MOD_ID, "gsu_sync_visual")
        );
        public static final StreamCodec<FriendlyByteBuf, SyncVisualPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8.map(UUID::fromString, UUID::toString), SyncVisualPayload::playerUuid,
                ByteBufCodecs.BOOL, SyncVisualPayload::isGirl,
                ByteBufCodecs.FLOAT, SyncVisualPayload::bustSize,
                ByteBufCodecs.BOOL, SyncVisualPayload::isMommy,
                SyncVisualPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void registerServer() {
        PayloadTypeRegistry.playC2S().register(ActionPayload.TYPE, ActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncVisualPayload.TYPE, SyncVisualPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            String act = payload.action();
            float val = payload.value();

            context.server().execute(() -> {
                if (act.equals("choose_boy") || act.equals("choose_girl")) {
                    ModGenderStatsUpgrade.handleChooseGender(player, act.equals("choose_boy") ? "boy" : "girl");
                } else if (act.startsWith("unlock_")) {
                    ModGenderStatsUpgrade.handleUnlockNode(player, act.substring(7));
                } else if (act.equals("set_bust")) {
                    ModGenderStatsUpgrade.handleSetBust(player, val);
                } else if (act.equals("toggle_mommy")) {
                    ModGenderStatsUpgrade.handleToggleMommy(player);
                }
            });
        });
    }

    public static void registerClient() {
        ClientPlayNetworking.registerGlobalReceiver(SyncVisualPayload.TYPE, (payload, context) -> {
            context.client().execute(() -> {
                CLIENT_VISUALS.put(payload.playerUuid(), new VisualData(payload.isGirl(), payload.bustSize(), payload.isMommy()));
            });
        });
    }

    public static void broadcastVisuals(ServerPlayer target) {
        boolean isGirl = target.getTags().contains("gsu_girl");
        boolean isMommy = target.getTags().contains("gsu_mommy");
        float size = ModGenderStatsUpgrade.getServerBustSize(target);

        SyncVisualPayload packet = new SyncVisualPayload(target.getUUID(), isGirl, size, isMommy);
        ServerPlayNetworking.send(target, packet);
        for (ServerPlayer other : PlayerLookup.tracking(target)) {
            if (other != target) {
                ServerPlayNetworking.send(other, packet);
            }
        }
    }
}

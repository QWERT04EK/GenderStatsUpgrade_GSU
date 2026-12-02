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
    public static final Map<UUID, VisualData> CLIENT_VISUALS = new HashMap<>();

    // Все 6 параметров: размер, расхождение, высота, угол, физика и отображение поверх брони
    public record VisualData(boolean isGirl, float bustSize, float cleavage, float yOffset, float angle, float physics, boolean showOnArmor, boolean isMommy) {
        public static VisualData defaultData(boolean isGirl, boolean isMommy) {
            return new VisualData(isGirl, isMommy ? 6.0F : 1.2F, 0.35F, 0.5F, 0.45F, 1.0F, true, isMommy);
        }
    }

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

    public record SyncVisualPayload(UUID playerUuid, boolean isGirl, float bustSize, float cleavage, float yOffset, float angle, float physics, boolean showOnArmor, boolean isMommy) implements CustomPacketPayload {
        public static final Type<SyncVisualPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(ModGenderStatsUpgrade.MOD_ID, "gsu_sync_visual")
        );
        public static final StreamCodec<FriendlyByteBuf, SyncVisualPayload> CODEC = StreamCodec.of(
                (buf, val) -> {
                    buf.writeUUID(val.playerUuid());
                    buf.writeBoolean(val.isGirl());
                    buf.writeFloat(val.bustSize());
                    buf.writeFloat(val.cleavage());
                    buf.writeFloat(val.yOffset());
                    buf.writeFloat(val.angle());
                    buf.writeFloat(val.physics());
                    buf.writeBoolean(val.showOnArmor());
                    buf.writeBoolean(val.isMommy());
                },
                buf -> new SyncVisualPayload(
                        buf.readUUID(),
                        buf.readBoolean(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readFloat(),
                        buf.readBoolean(),
                        buf.readBoolean()
                )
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
                } else if (act.startsWith("vis_")) {
                    ModGenderStatsUpgrade.handleUpdateVisual(player, act.substring(4), val);
                } else if (act.equals("evolve_mommy")) {
                    ModGenderStatsUpgrade.handleEvolveMommy(player);
                } else if (act.equals("cast_endless_love")) {
                    ModGenderStatsUpgrade.handleEndlessLove(player);
                }
            });

            });
        });
    }

    public static void registerClient() {
        ClientPlayNetworking.registerGlobalReceiver(SyncVisualPayload.TYPE, (payload, context) -> {
            context.client().execute(() -> {
                CLIENT_VISUALS.put(payload.playerUuid(), new VisualData(
                        payload.isGirl(), payload.bustSize(), payload.cleavage(), payload.yOffset(),
                        payload.angle(), payload.physics(), payload.showOnArmor(), payload.isMommy()
                ));
            });
        });
    }

    public static void broadcastVisuals(ServerPlayer target) {
        boolean isGirl = target.getTags().contains("gsu_girl");
        boolean isMommy = target.getTags().contains("gsu_mommy");
        VisualData d = ModGenderStatsUpgrade.getServerVisual(target, isGirl, isMommy);

        SyncVisualPayload packet = new SyncVisualPayload(
                target.getUUID(), isGirl, d.bustSize(), d.cleavage(), d.yOffset(), d.angle(), d.physics(), d.showOnArmor(), isMommy
        );
        ServerPlayNetworking.send(target, packet);
        for (ServerPlayer other : PlayerLookup.tracking(target)) {
            if (other != target) {
                ServerPlayNetworking.send(other, packet);
            }
        }
    }
}

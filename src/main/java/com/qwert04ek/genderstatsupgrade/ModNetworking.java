package com.qwert04ek.genderstatsupgrade;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class ModNetworking {
    public record ActionPayload(String action) implements CustomPacketPayload {
        public static final Type<ActionPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(ModGenderStatsUpgrade.MOD_ID, "gsu_action")
        );
        public static final StreamCodec<FriendlyByteBuf, ActionPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, ActionPayload::action, ActionPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(ActionPayload.TYPE, ActionPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            String act = payload.action();

            context.server().execute(() -> {
                if (act.equals("choose_boy") || act.equals("choose_girl")) {
                    ModGenderStatsUpgrade.handleChooseGender(player, act.equals("choose_boy") ? "boy" : "girl");
                } else if (act.startsWith("unlock_")) {
                    ModGenderStatsUpgrade.handleUnlockNode(player, act.substring(7));
                }
            });
        });
    }
}

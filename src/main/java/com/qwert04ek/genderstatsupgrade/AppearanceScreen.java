package com.qwert04ek.genderstatsupgrade;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public class AppearanceScreen extends Screen {
    private final Player player;
    private float currentSize;

    public AppearanceScreen(Player player) {
        super(Component.literal("Настройка внешности"));
        this.player = player;
        ModNetworking.VisualData data = ModNetworking.CLIENT_VISUALS.get(player.getUUID());
        this.currentSize = (data != null) ? data.bustSize() : 1.0F;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;

        // Ползунок размера от 0.0 (0%) до 2.0 (200%)
        this.addRenderableWidget(new AbstractSliderButton(cx - 100, cy - 20, 200, 20,
                Component.literal("Размер: " + Math.round(currentSize * 100) + "%"), currentSize / 2.0D) {
            @Override
            protected void updateMessage() {
                int percent = (int) Math.round(this.value * 200);
                this.setMessage(Component.literal("§dРазмер: §f" + percent + "%"));
            }

            @Override
            protected void applyValue() {
                currentSize = (float) (this.value * 2.0D);
                ClientPlayNetworking.send(new ModNetworking.ActionPayload("set_bust", currentSize));
            }
        });

        // Кнопка возврата к древу навыков
        this.addRenderableWidget(Button.builder(
                Component.literal("← Назад к Древу Навыков"),
                b -> this.minecraft.setScreen(new SkillTreeScreen(player, false)))
                .bounds(cx - 100, cy + 15, 200, 20)
                .build()
        );

        // Пасхальная кнопка в правом нижнем углу экрана!
        boolean isMommy = player.getTags().contains("gsu_mommy");
        String mommyText = isMommy ? "§aВернуть обычный рост (1.8 блока)" : "§4§lСТАТЬ МАМОЧКОЙ (НЕ НАЖИМАЙ!)";
        this.addRenderableWidget(Button.builder(
                Component.literal(mommyText),
                b -> {
                    ClientPlayNetworking.send(new ModNetworking.ActionPayload("toggle_mommy", 0.0F));
                    this.onClose();
                })
                .bounds(this.width - 215, this.height - 28, 205, 20)
                .build()
        );
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, Component.literal("§d§lНАСТРОЙКА ВНЕШНОСТИ"), this.width / 2, this.height / 2 - 50, 0xFFFFFF);
        graphics.drawCenteredString(this.font, Component.literal("§7Изменения видны всем игрокам на сервере!"), this.width / 2, this.height / 2 - 36, 0xAAAAAA);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

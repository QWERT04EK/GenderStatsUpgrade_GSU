package com.qwert04ek.genderstatsupgrade;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GenderSelectScreen extends Screen {
    private final Runnable onSelectBoy;
    private final Runnable onSelectGirl;

    public GenderSelectScreen(Runnable onSelectBoy, Runnable onSelectGirl) {
        super(Component.literal("Выбор Судьбы"));
        this.onSelectBoy = onSelectBoy;
        this.onSelectGirl = onSelectGirl;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        this.addRenderableWidget(Button.builder(
                Component.literal("§9§lЯ Мальчик §7(Сила и Шахта)"),
                button -> {
                    onSelectBoy.run();
                    this.onClose();
                })
                .bounds(centerX - 110, centerY - 25, 220, 24)
                .build()
        );

        this.addRenderableWidget(Button.builder(
                Component.literal("§d§lЯ Девочка §7(Скорость и Магия)"),
                button -> {
                    onSelectGirl.run();
                    this.onClose();
                })
                .bounds(centerX - 110, centerY + 10, 220, 24)
                .build()
        );
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(
                this.font,
                Component.literal("§6§lКТО ТЫ В ЭТОМ МИРЕ?"),
                this.width / 2,
                this.height / 2 - 55,
                0xFFFFFF
        );
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

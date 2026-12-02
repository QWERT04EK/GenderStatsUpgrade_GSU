package com.qwert04ek.genderstatsupgrade;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;

public class AppearanceScreen extends Screen {
    private final Player player;
    private float currentSize;
    private int warningStage = 0; // Счётчик предупреждений (0 -> 1 -> 2 -> 3 -> превращение!)

    public AppearanceScreen(Player player) {
        super(Component.literal("Настройка внешности"));
        this.player = player;
        ModNetworking.VisualData data = ModNetworking.CLIENT_VISUALS.get(player.getUUID());
        this.currentSize = (data != null) ? data.bustSize() : 1.0F;
    }

    @Override
    protected void init() {
        rebuildWidgets();
    }

    private void rebuildWidgets() {
        this.clearWidgets();
        int cx = this.width / 2;
        int cy = this.height / 2;
        boolean isMommy = player.getTags().contains("gsu_mommy");

        // Обычный ползунок от 0% до 400% (значение от 0.0 до 4.0)
        double normalSliderPos = Math.min(currentSize, 4.0F) / 4.0D;
        this.addRenderableWidget(new AbstractSliderButton(cx - 105, cy - 25, 210, 20,
                Component.literal("§dРазмер: §f" + Math.round(Math.min(currentSize, 4.0F) * 100) + "%"), normalSliderPos) {
            @Override
            protected void updateMessage() {
                int percent = (int) Math.round(this.value * 400);
                this.setMessage(Component.literal("§dРазмер: §f" + percent + "%"));
            }

            @Override
            protected void applyValue() {
                currentSize = (float) (this.value * 4.0D);
                ClientPlayNetworking.send(new ModNetworking.ActionPayload("set_bust", currentSize));
            }
        });

        // Если игрок стал Мамочкой — открывается СЕКРЕТНЫЙ ползунок до 800%!
        if (isMommy) {
            double secretSliderPos = Math.max(0.0D, Math.min(currentSize, 8.0F) / 8.0D);
            this.addRenderableWidget(new AbstractSliderButton(cx - 105, cy + 2, 210, 20,
                    Component.literal("§4§lСЕКРЕТНЫЙ РАЗМЕР: §e" + Math.round(currentSize * 100) + "%"), secretSliderPos) {
                @Override
                protected void updateMessage() {
                    int percent = (int) Math.round(this.value * 800);
                    this.setMessage(Component.literal("§4§lСЕКРЕТНЫЙ РАЗМЕР: §e" + percent + "%"));
                }

                @Override
                protected void applyValue() {
                    currentSize = (float) (this.value * 8.0D);
                    ClientPlayNetworking.send(new ModNetworking.ActionPayload("set_bust", currentSize));
                }
            });
        }

        // Кнопка возврата к древу навыков
        this.addRenderableWidget(Button.builder(
                Component.literal("← Назад к Древу Навыков"),
                b -> this.minecraft.setScreen(new SkillTreeScreen(player, false)))
                .bounds(cx - 105, cy + (isMommy ? 32 : 10), 210, 20)
                .build()
        );

        // Кнопка с 3 предупреждениями (исчезает навсегда после превращения!)
        if (!isMommy) {
            String btnLabel = switch (warningStage) {
                case 0 -> "§4§lСТАТЬ МАМОЧКОЙ (НЕ НАЖИМАЙ!)";
                case 1 -> "§e⚠ ЭТО НАВСЕГДА! НАЗАД ДОРОГИ НЕТ! (1/3)";
                case 2 -> "§6⚠ ТЫ ТОЧНО УВЕРЕН?! ОТМЕНИТЬ НЕЛЬЗЯ! (2/3)";
                default -> "§4§l☠ ПОСЛЕДНЕЕ ПРЕДУПРЕЖДЕНИЕ! ЖМИ! (3/3)";
            };

            this.addRenderableWidget(Button.builder(
                    Component.literal(btnLabel),
                    b -> {
                        if (warningStage < 3) {
                            warningStage++;
                            player.playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 1.0f, 0.6f);
                            rebuildWidgets();
                        } else {
                            player.addTag("gsu_mommy");
                            currentSize = 4.5F;
                            ClientPlayNetworking.send(new ModNetworking.ActionPayload("become_mommy", 0.0F));
                            rebuildWidgets();
                        }
                    })
                    .bounds(this.width - 250, this.height - 28, 240, 20)
                    .build()
            );
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int cx = this.width / 2;
        int cy = this.height / 2;
        boolean isMommy = player.getTags().contains("gsu_mommy");

        graphics.drawCenteredString(this.font, Component.literal("§d§lНАСТРОЙКА ВНЕШНОСТИ"), cx, cy - 55, 0xFFFFFF);
        graphics.drawCenteredString(this.font, Component.literal("§7Изменения видны всем игрокам на сервере!"), cx, cy - 41, 0xAAAAAA);

        if (warningStage > 0 && !isMommy) {
            graphics.drawCenteredString(this.font,
                    Component.literal("§c§lВНИМАНИЕ: После превращения вернуть обычный рост будет НЕВОЗМОЖНО!"),
                    cx, this.height - 45, 0xFF5555);
        } else if (isMommy) {
            graphics.drawCenteredString(this.font,
                    Component.literal("§4§lРЕЖИМ МАМОЧКИ АКТИВЕН НАВСЕГДА! Доступен секретный ползунок до 800%"),
                    cx, cy + 60, 0xFF5555);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

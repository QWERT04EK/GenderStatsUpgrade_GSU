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
    private float bustSize;
    private float cleavage;
    private float yOffset;
    private float angle;
    private int warningStage = 0;

    public AppearanceScreen(Player player) {
        super(Component.literal("Студия внешности"));
        this.player = player;
        ModNetworking.VisualData d = ModNetworking.CLIENT_VISUALS.getOrDefault(
                player.getUUID(), ModNetworking.VisualData.defaultData(true, player.getTags().contains("gsu_mommy"))
        );
        this.bustSize = d.bustSize();
        this.cleavage = d.cleavage();
        this.yOffset = d.yOffset();
        this.angle = d.angle();
    }

    @Override
    protected void init() {
        refreshButtons();
    }

    private void refreshButtons() {
        super.clearWidgets();
        int cx = this.width / 2;
        int topY = this.height / 2 - 52;
        boolean isMommy = player.getTags().contains("gsu_mommy");

        // 1. Ползунок Размера (0% - 400%)
        this.addRenderableWidget(new AbstractSliderButton(cx - 105, topY, 210, 18,
                Component.literal("§dРазмер: §f" + Math.round(Math.min(bustSize, 4.0F) * 100) + "%"),
                Math.min(bustSize, 4.0F) / 4.0D) {
            @Override
            protected void updateMessage() {
                this.setMessage(Component.literal("§dРазмер: §f" + (int) Math.round(this.value * 400) + "%"));
            }

            @Override
            protected void applyValue() {
                bustSize = (float) (this.value * 4.0D);
                ClientPlayNetworking.send(new ModNetworking.ActionPayload("vis_size", bustSize));
            }
        });

        // 2. Ползунок Расхождения / Зазора (0% - 100%)
        this.addRenderableWidget(new AbstractSliderButton(cx - 105, topY + 21, 210, 18,
                Component.literal("§bРасхождение: §f" + Math.round(cleavage * 100) + "%"), cleavage) {
            @Override
            protected void updateMessage() {
                this.setMessage(Component.literal("§bРасхождение: §f" + (int) Math.round(this.value * 100) + "%"));
            }

            @Override
            protected void applyValue() {
                cleavage = (float) this.value;
                ClientPlayNetworking.send(new ModNetworking.ActionPayload("vis_cleavage", cleavage));
            }
        });

        // 3. Ползунок Высоты посадки (0% - 100%)
        this.addRenderableWidget(new AbstractSliderButton(cx - 105, topY + 42, 210, 18,
                Component.literal("§aВысота посадки: §f" + Math.round(yOffset * 100) + "%"), yOffset) {
            @Override
            protected void updateMessage() {
                this.setMessage(Component.literal("§aВысота посадки: §f" + (int) Math.round(this.value * 100) + "%"));
            }

            @Override
            protected void applyValue() {
                yOffset = (float) this.value;
                ClientPlayNetworking.send(new ModNetworking.ActionPayload("vis_yoffset", yOffset));
            }
        });

        // 4. Ползунок Угла наклона (0% - 100%)
        this.addRenderableWidget(new AbstractSliderButton(cx - 105, topY + 63, 210, 18,
                Component.literal("§eУгол наклона: §f" + Math.round(angle * 100) + "%"), angle) {
            @Override
            protected void updateMessage() {
                this.setMessage(Component.literal("§eУгол наклона: §f" + (int) Math.round(this.value * 100) + "%"));
            }

            @Override
            protected void applyValue() {
                angle = (float) this.value;
                ClientPlayNetworking.send(new ModNetworking.ActionPayload("vis_angle", angle));
            }
        });

        // 5. Секретный ползунок до 800% (появляется только у Мамочки!)
        if (isMommy) {
            this.addRenderableWidget(new AbstractSliderButton(cx - 105, topY + 86, 210, 18,
                    Component.literal("§4§lСЕКРЕТНЫЙ РАЗМЕР: §e" + Math.round(bustSize * 100) + "%"),
                    Math.max(0.0D, Math.min(bustSize, 8.0F) / 8.0D)) {
                @Override
                protected void updateMessage() {
                    this.setMessage(Component.literal("§4§lСЕКРЕТНЫЙ РАЗМЕР: §e" + (int) Math.round(this.value * 800) + "%"));
                }

                @Override
                protected void applyValue() {
                    bustSize = (float) (this.value * 8.0D);
                    ClientPlayNetworking.send(new ModNetworking.ActionPayload("vis_size", bustSize));
                }
            });
        }

        // Кнопка возврата
        this.addRenderableWidget(Button.builder(
                Component.literal("← Назад к Древу Навыков"),
                b -> this.minecraft.setScreen(new SkillTreeScreen(player, false)))
                .bounds(cx - 105, topY + (isMommy ? 110 : 88), 210, 20)
                .build()
        );

        // Пасхалка с 3 предупреждениями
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
                            refreshButtons();
                        } else {
                            player.addTag("gsu_mommy");
                            bustSize = 4.5F;
                            ClientPlayNetworking.send(new ModNetworking.ActionPayload("become_mommy", 0.0F));
                            refreshButtons();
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
        int topY = this.height / 2 - 52;
        boolean isMommy = player.getTags().contains("gsu_mommy");

        graphics.drawCenteredString(this.font, Component.literal("§d§lСТУДИЯ ВНЕШНОСТИ"), cx, topY - 26, 0xFFFFFF);
        graphics.drawCenteredString(this.font, Component.literal("§7Все 4 ползунка видны другим игрокам в реальном времени!"), cx, topY - 14, 0xAAAAAA);

        if (warningStage > 0 && !isMommy) {
            graphics.drawCenteredString(this.font,
                    Component.literal("§c§lВНИМАНИЕ: После превращения вернуть обычный рост будет НЕВОЗМОЖНО!"),
                    cx, this.height - 45, 0xFF5555);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

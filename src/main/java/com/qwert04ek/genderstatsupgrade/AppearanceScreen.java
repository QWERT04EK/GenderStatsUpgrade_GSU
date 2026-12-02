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
    private float physics;
    private boolean showOnArmor;
    private int warningStage = 0;

    public AppearanceScreen(Player player) {
        super(Component.literal("Безумная Студия Внешности"));
        this.player = player;
        ModNetworking.VisualData d = ModNetworking.CLIENT_VISUALS.getOrDefault(
                player.getUUID(), ModNetworking.VisualData.defaultData(true, player.getTags().contains("gsu_mommy"))
        );
        this.bustSize = d.bustSize();
        this.cleavage = d.cleavage();
        this.yOffset = d.yOffset();
        this.angle = d.angle();
        this.physics = d.physics();
        this.showOnArmor = d.showOnArmor();
    }

    @Override
    protected void init() {
        refreshButtons();
    }

    private void refreshButtons() {
        super.clearWidgets();
        int cx = this.width / 2;
        int topY = this.height / 2 - 72;
        boolean isMommy = player.getTags().contains("gsu_mommy");

        // 1. Размер: до 500% (или до 1000% в режиме Мамочки!)
        float maxScale = isMommy ? 10.0F : 5.0F;
        int maxPercent = isMommy ? 1000 : 500;
        String sizeTitle = isMommy ? "§4§lРАЗМЕР МАМОЧКИ: §e" : "§dРазмер: §f";

        this.addRenderableWidget(new AbstractSliderButton(cx - 110, topY, 220, 17,
                Component.literal(sizeTitle + Math.round(Math.min(bustSize, maxScale) * 100) + "%"),
                Math.min(bustSize, maxScale) / maxScale) {
            @Override
            protected void updateMessage() {
                this.setMessage(Component.literal(sizeTitle + (int) Math.round(this.value * maxPercent) + "%"));
            }

            @Override
            protected void applyValue() {
                bustSize = (float) (this.value * maxScale);
                ClientPlayNetworking.send(new ModNetworking.ActionPayload("vis_size", bustSize));
            }
        });

        // 2. Расхождение / Cleavage: до 150%
        this.addRenderableWidget(new AbstractSliderButton(cx - 110, topY + 19, 220, 17,
                Component.literal("§bРасхождение: §f" + Math.round(cleavage * 100) + "%"),
                Math.min(cleavage, 1.5F) / 1.5D) {
            @Override
            protected void updateMessage() {
                this.setMessage(Component.literal("§bРасхождение: §f" + (int) Math.round(this.value * 150) + "%"));
            }

            @Override
            protected void applyValue() {
                cleavage = (float) (this.value * 1.5D);
                ClientPlayNetworking.send(new ModNetworking.ActionPayload("vis_cleavage", cleavage));
            }
        });

        // 3. Высота посадки: 0% - 100%
        this.addRenderableWidget(new AbstractSliderButton(cx - 110, topY + 38, 220, 17,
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

        // 4. Угол / Наклон: до 150%
        this.addRenderableWidget(new AbstractSliderButton(cx - 110, topY + 57, 220, 17,
                Component.literal("§eУгол наклона: §f" + Math.round(angle * 100) + "%"),
                Math.min(angle, 1.5F) / 1.5D) {
            @Override
            protected void updateMessage() {
                this.setMessage(Component.literal("§eУгол наклона: §f" + (int) Math.round(this.value * 150) + "%"));
            }

            @Override
            protected void applyValue() {
                angle = (float) (this.value * 1.5D);
                ClientPlayNetworking.send(new ModNetworking.ActionPayload("vis_angle", angle));
            }
        });

        // 5. Безумная пружинная физика: от 0% до 300%!
        this.addRenderableWidget(new AbstractSliderButton(cx - 110, topY + 76, 220, 17,
                Component.literal("§6Прыгучесть (Физика): §f" + Math.round(physics * 100) + "%"),
                Math.min(physics, 3.0F) / 3.0D) {
            @Override
            protected void updateMessage() {
                this.setMessage(Component.literal("§6Прыгучесть (Физика): §f" + (int) Math.round(this.value * 300) + "%"));
            }

            @Override
            protected void applyValue() {
                physics = (float) (this.value * 3.0D);
                ClientPlayNetworking.send(new ModNetworking.ActionPayload("vis_physics", physics));
            }
        });

        // 6. Переключатель отображения поверх брони
        this.addRenderableWidget(Button.builder(
                Component.literal("§fПоверх брони: " + (showOnArmor ? "§aВКЛ" : "§cВЫКЛ")),
                b -> {
                    showOnArmor = !showOnArmor;
                    ClientPlayNetworking.send(new ModNetworking.ActionPayload("vis_armor", showOnArmor ? 1.0F : 0.0F));
                    refreshButtons();
                })
                .bounds(cx - 110, topY + 96, 220, 18)
                .build()
        );

        // Кнопка возврата
        this.addRenderableWidget(Button.builder(
                Component.literal("← Назад к Древу Навыков"),
                b -> this.minecraft.setScreen(new SkillTreeScreen(player, false)))
                .bounds(cx - 110, topY + 117, 220, 18)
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
                            bustSize = 6.0F;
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
        int topY = this.height / 2 - 72;
        boolean isMommy = player.getTags().contains("gsu_mommy");

        graphics.drawCenteredString(this.font, Component.literal("§d§lБЕЗУМНАЯ СТУДИЯ ВНЕШНОСТИ"), cx, topY - 24, 0xFFFFFF);
        graphics.drawCenteredString(this.font, Component.literal("§7Все 6 параметров видны другим игрокам в реальном времени!"), cx, topY - 12, 0xAAAAAA);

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

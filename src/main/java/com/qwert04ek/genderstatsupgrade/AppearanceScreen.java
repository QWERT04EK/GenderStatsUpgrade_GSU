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
        boolean anyMommy = player.getTags().contains("gsu_mommy") || player.getTags().contains("gsu_mega_mommy") || player.getTags().contains("gsu_giga_mommy");
        ModNetworking.VisualData d = ModNetworking.CLIENT_VISUALS.getOrDefault(
                player.getUUID(), ModNetworking.VisualData.defaultData(true, anyMommy)
        );
        this.bustSize = d.bustSize();
        this.cleavage = d.cleavage();
        this.yOffset = d.yOffset();
        this.angle = d.angle();
        this.physics = d.physics();
        this.showOnArmor = d.showOnArmor();
    }

    private int getMommyTier() {
        if (player.getTags().contains("gsu_giga_mommy")) return 3;
        if (player.getTags().contains("gsu_mega_mommy")) return 2;
        if (player.getTags().contains("gsu_mommy")) return 1;
        return 0;
    }

    @Override
    protected void init() {
        refreshButtons();
    }

    private void refreshButtons() {
        super.clearWidgets();
        int cx = this.width / 2;
        int topY = this.height / 2 - 72;
        int tier = getMommyTier();

        // Лимиты: 500% -> 1000% (Мамочка) -> 10000% (Мега) -> 50000% (Гига!)
        float maxScale = switch (tier) {
            case 3 -> 500.0F;
            case 2 -> 100.0F;
            case 1 -> 10.0F;
            default -> 5.0F;
        };
        int maxPercent = Math.round(maxScale * 100);
        String sizeTitle = switch (tier) {
            case 3 -> "§6§lГИГА-РАЗМЕР: §e";
            case 2 -> "§5§lМЕГА-РАЗМЕР: §e";
            case 1 -> "§4§lРАЗМЕР МАМОЧКИ: §e";
            default -> "§dРазмер: §f";
        };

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
ModNetworking.VisualData old = ModNetworking.CLIENT_VISUALS.get(player.getUUID());
if (old != null) {
    ModNetworking.CLIENT_VISUALS.put(player.getUUID(), new ModNetworking.VisualData(
            old.isGirl(), bustSize, old.cleavage(), old.yOffset(), old.angle(), old.physics(), old.showOnArmor(), old.isMommy()
    ));
}
ClientPlayNetworking.send(new ModNetworking.ActionPayload("vis_size", bustSize));

            }
        });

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

        this.addRenderableWidget(Button.builder(
                Component.literal("← Назад к Древу Навыков"),
                b -> this.minecraft.setScreen(new SkillTreeScreen(player, false)))
                .bounds(cx - 110, topY + 117, 220, 18)
                .build()
        );

        // Кнопка эволюции Мамочек (3 ступени, у каждой 3 предупреждения!)
        if (tier < 3) {
            String baseName = switch (tier) {
                case 0 -> "§4§lСТАТЬ МАМОЧКОЙ (3 БЛОКА)";
                case 1 -> "§5§lМЕГА-МАМОЧКА (6 БЛОКОВ)";
                default -> "§6§lГИГА-МАМОЧКА (12 БЛОКОВ!)";
            };
            String btnLabel = switch (warningStage) {
                case 0 -> baseName;
                case 1 -> "§e⚠ НАЗАД ДОРОГИ НЕ БУДЕТ! (1/3)";
                case 2 -> "§6⚠ ТЫ ТОЧНО УВЕРЕН?! (2/3)";
                default -> "§4§l☠ ПОДТВЕРДИТЬ ЭВОЛЮЦИЮ! (3/3)";
            };

            this.addRenderableWidget(Button.builder(
                    Component.literal(btnLabel),
                    b -> {
                        if (warningStage < 3) {
                            warningStage++;
                            player.playSound(SoundEvents.WARDEN_HEARTBEAT, 1.0f, 0.7f);
                            refreshButtons();
                        } else {
                            if (tier == 0) { player.addTag("gsu_mommy"); bustSize = 6.0F; }
                            else if (tier == 1) { player.addTag("gsu_mega_mommy"); bustSize = 35.0F; }
                            else { player.addTag("gsu_giga_mommy"); bustSize = 150.0F; }

                            warningStage = 0;
                            ClientPlayNetworking.send(new ModNetworking.ActionPayload("evolve_mommy", 0.0F));
                            refreshButtons();
                        }
                    })
                    .bounds(this.width - 255, this.height - 28, 245, 20)
                    .build()
            );
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int cx = this.width / 2;
        int topY = this.height / 2 - 72;

        graphics.drawCenteredString(this.font, Component.literal("§d§lБЕЗУМНАЯ СТУДИЯ ВНЕШНОСТИ"), cx, topY - 24, 0xFFFFFF);
        graphics.drawCenteredString(this.font, Component.literal("§7Эволюция Мамочки открывает особую ветку талантов в Книге!"), cx, topY - 12, 0xAAAAAA);

        if (warningStage > 0) {
            graphics.drawCenteredString(this.font,
                    Component.literal("§c§lВНИМАНИЕ: Это превращение НЕОБРАТИМО!"),
                    cx, this.height - 45, 0xFF5555);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

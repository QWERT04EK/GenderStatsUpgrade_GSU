package com.qwert04ek.genderstatsupgrade;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public class SkillTreeScreen extends Screen {
    private final Player player;
    private final boolean isBoy;

    public SkillTreeScreen(Player player, boolean isBoy) {
        super(Component.literal("Древо Талантов"));
        this.player = player;
        this.isBoy = isBoy;
    }

    @Override
    protected void init() {
        super.clearWidgets();
        int cx = this.width / 2;
        int top = 46;
        boolean isMommy = player.getTags().contains("gsu_mommy");

        // Если это Мамочка — показываем 2 колонки: слева базовая ветка Девочки, справа Ветка Покровительницы!
        int leftX = (!isBoy && isMommy) ? cx - 195 : cx - 95;
        int colW = (!isBoy && isMommy) ? 185 : 190;

        if (isBoy) {
            addNode(leftX, top, colW, "boy_1", "Сила Титана (+2 Урона)", 3, null);
            addNode(leftX, top + 26, colW, "boy_2", "Руки Шахтёра (+40% Копание)", 5, "boy_1");
            addNode(leftX, top + 52, colW, "boy_3", "Железная Стойкость (+2 Сердца)", 8, "boy_2");
            addNode(leftX, top + 78, colW, "boy_4", "Длань Берсерка (+3 Урона, +1 Дальн.)", 12, "boy_3");
        } else {
            addNode(leftX, top, colW, "girl_1", "Грация Ветра (+20% Скорость)", 3, null);
            addNode(leftX, top + 26, colW, "girl_2", "Лёгкость Перышка (+Прыжок)", 5, "girl_1");
            addNode(leftX, top + 52, colW, "girl_3", "Благословение Удачи (+2 Сердца)", 8, "girl_2");
            addNode(leftX, top + 78, colW, "girl_4", "Аура Валькирии (+Скор., +Дальн.)", 12, "girl_3");

            // Личная ветка Мамочки (Покровительница)
            if (isMommy) {
                int rightX = cx + 10;
                addNode(rightX, top, colW, "mommy_1", "♥ Материнская Опека (Аура союзн.)", 5, null);
                addNode(rightX, top + 26, colW, "mommy_2", "⚡ Тяжёлая Поступь (Удар при прыжке)", 10, "mommy_1");
                addNode(rightX, top + 52, colW, "mommy_3", "§d♥ БЕСКРАЙНЯЯ ЛЮБОВЬ (16 бл.)", 15, "mommy_2");
                addNode(rightX, top + 78, colW, "mommy_4", "§6♛ Сердце Титана (+10 Сердец)", 25, "mommy_3");

                // Если изучена Бескрайняя любовь — добавляем кнопку её активации!
                if (player.getTags().contains("gsu_node_mommy_3")) {
                    this.addRenderableWidget(Button.builder(
                            Component.literal("§d§l♥ ВЛЮБИТЬ МОБОВ ВОКРУГ (16 БЛОКОВ)"),
                            b -> {
                                ClientPlayNetworking.send(new ModNetworking.ActionPayload("cast_endless_love", 0.0F));
                                this.onClose();
                            })
                            .bounds(cx - 125, top + 108, 250, 20)
                            .build()
                    );
                }
            }

            // Кнопка перехода в Студию Внешности
            this.addRenderableWidget(Button.builder(
                    Component.literal("§d👗 Студия внешности и Эволюция"),
                    b -> this.minecraft.setScreen(new AppearanceScreen(player)))
                    .bounds(cx - 110, top + (isMommy ? 133 : 112), 220, 20)
                    .build()
            );
        }
    }

    private void addNode(int x, int y, int w, String id, String title, int cost, String prevId) {
        boolean unlocked = player.getTags().contains("gsu_node_" + id);
        boolean prevOk = (prevId == null) || player.getTags().contains("gsu_node_" + prevId);

        String label;
        if (unlocked) label = "§a✔ " + title;
        else if (!prevOk) label = "§8🔒 " + title + " (" + cost + " ур.)";
        else label = "§e★ " + title + " [" + cost + " ур.]";

        Button btn = Button.builder(Component.literal(label), b -> {
            if (!unlocked && prevOk && player.experienceLevel >= cost) {
                player.addTag("gsu_node_" + id);
                ClientPlayNetworking.send(new ModNetworking.ActionPayload("unlock_" + id, 0.0F));
                this.init();
            }
        }).bounds(x, y, w, 20).build();

        btn.active = !unlocked && prevOk && (player.experienceLevel >= cost);
        this.addRenderableWidget(btn);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int cx = this.width / 2;
        String header = isBoy ? "§9§lДРЕВО ТИТАНА (МАЛЬЧИК)" : "§d§lДРЕВО ВАЛЬКИРИИ И ПОКРОВИТЕЛЬНИЦЫ";
        graphics.drawCenteredString(this.font, Component.literal(header), cx, 14, 0xFFFFFF);
        graphics.drawCenteredString(this.font, Component.literal("§7Ваш опыт: §a" + player.experienceLevel + " ур."), cx, 28, 0xAAAAAA);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

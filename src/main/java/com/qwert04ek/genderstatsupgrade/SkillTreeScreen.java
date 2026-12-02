package com.qwert04ek.genderstatsupgrade;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.List;

public class SkillTreeScreen extends Screen {
    private final Player player;
    private final boolean isBoy;

    private record NodeInfo(String id, String title, String desc, int costLevels, String reqId, int offsetX, int offsetY) {}

    public SkillTreeScreen(Player player, boolean isBoy) {
        super(Component.literal("Древо Развития"));
        this.player = player;
        this.isBoy = isBoy;
    }

    private List<NodeInfo> getNodes() {
        if (isBoy) {
            return List.of(
                    new NodeInfo("boy_1", "Крепкие кулаки", "+2.0 к силе удара (даже рукой)", 3, null, 0, 55),
                    new NodeInfo("boy_2", "Шахтёрская закалка", "+40% к скорости копания блоков", 5, "boy_1", 0, 10),
                    new NodeInfo("boy_3", "Стальная кожа", "+2 сердца (4 HP) и стойкость", 8, "boy_2", -65, -35),
                    new NodeInfo("boy_4", "Режим Титана", "Ещё +3.0 к урону и дальность атаки", 12, "boy_2", 65, -35)
            );
        } else {
            return List.of(
                    new NodeInfo("girl_1", "Лёгкий шаг", "+20% к скорости передвижения", 3, null, 0, 55),
                    new NodeInfo("girl_2", "Прыжок рыси", "Выше прыжок и -50% урона от падения", 5, "girl_1", 0, 10),
                    new NodeInfo("girl_3", "Дар природы", "+2 сердца (4 HP) и +2 к Удаче", 8, "girl_2", -65, -35),
                    new NodeInfo("girl_4", "Высшая грация", "Ещё +25% к скорости и дальность", 12, "girl_2", 65, -35)
            );
        }
    }

    private boolean isUnlocked(String nodeId) {
        return player.getTags().contains("gsu_node_" + nodeId);
    }

    @Override
    protected void init() {
        rebuildButtons();
    }

    private void rebuildButtons() {
        this.clearWidgets();
        int cx = this.width / 2;
        int cy = this.height / 2;

        if (!isBoy) {
            this.addRenderableWidget(Button.builder(
                    Component.literal("§d👗 Настроить внешность"),
                    b -> this.minecraft.setScreen(new AppearanceScreen(player)))
                    .bounds(cx - 75, cy + 82, 150, 20)
                    .build()
            );
        }

        for (NodeInfo node : getNodes()) {
            boolean unlocked = isUnlocked(node.id());
            boolean reqMet = (node.reqId() == null) || isUnlocked(node.reqId());
            boolean canAfford = player.experienceLevel >= node.costLevels();

            String prefix = unlocked ? "§a✔ " : (reqMet ? "§e★ " : "§8🔒 ");
            Button btn = Button.builder(
                    Component.literal(prefix + node.title()),
                    b -> {
                        if (!unlocked && reqMet && canAfford) {
                            ClientPlayNetworking.send(new ModNetworking.ActionPayload("unlock_" + node.id(), 0.0F));
                            player.addTag("gsu_node_" + node.id());
                            rebuildButtons();
                        }
                    })
                    .bounds(cx + node.offsetX() - 58, cy + node.offsetY() - 10, 116, 20)
                    .build();

            btn.active = !unlocked && reqMet && canAfford;
            this.addRenderableWidget(btn);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int cx = this.width / 2;
        int cy = this.height / 2;

        graphics.vLine(cx, cy + 10, cy + 55, 0xFFAAAAAA);
        graphics.hLine(cx - 65, cx + 65, cy - 12, 0xFFAAAAAA);
        graphics.vLine(cx - 65, cy - 35, cy - 12, 0xFFAAAAAA);
        graphics.vLine(cx + 65, cy - 35, cy - 12, 0xFFAAAAAA);

        String header = isBoy ? "§9§lДРЕВО ТИТАНА (Мальчик)" : "§d§lДРЕВО ВАЛЬКИРИИ (Девочка)";
        graphics.drawCenteredString(this.font, Component.literal(header), cx, cy - 75, 0xFFFFFF);
        graphics.drawCenteredString(this.font, Component.literal("§7Твой уровень опыта: §a" + player.experienceLevel + " ур."), cx, cy - 62, 0xFFFFFF);

        for (NodeInfo node : getNodes()) {
            int bx = cx + node.offsetX() - 58;
            int by = cy + node.offsetY() - 10;
            if (mouseX >= bx && mouseX <= bx + 116 && mouseY >= by && mouseY <= by + 20) {
                String status = isUnlocked(node.id()) ? "§aИзучено!" : "§6Цена: " + node.costLevels() + " ур. опыта";
                graphics.renderTooltip(this.font, List.of(
                        Component.literal("§f§l" + node.title()).getVisualOrderText(),
                        Component.literal("§7" + node.desc()).getVisualOrderText(),
                        Component.literal(status).getVisualOrderText()
                ), mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

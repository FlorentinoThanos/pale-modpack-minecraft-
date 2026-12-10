package net.roguelikeboons.client;

import net.roguelikeboons.BoonPayloads;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** The Beacon Path list: one button per known beacon. */
public final class BeaconPathScreen extends Screen {
    private static final int PER_PAGE = 8;
    private final BoonPayloads.BeaconList list;
    private int page;

    public BeaconPathScreen(BoonPayloads.BeaconList list) {
        super(Component.translatable("screen.roguelikeboons.beacon_path.title"));
        this.list = list;
    }

    @Override
    protected void init() {
        clearWidgets();
        int top = height / 2 - 100;
        int from = page * PER_PAGE;
        for (int i = from; i < Math.min(list.beacons().size(), from + PER_PAGE); i++) {
            BoonPayloads.BeaconEntry entry = list.beacons().get(i);
            Component label = Component.literal(label(entry));
            Button button = Button.builder(label, b -> {
                PacketDistributor.sendToServer(new BoonPayloads.Travel(entry.index()));
                onClose();
            }).bounds(width / 2 - 130, top + 24 + (i - from) * 22, 260, 20).build();
            button.active = list.cooldown() <= 0;
            addRenderableWidget(button);
        }
        if (list.beacons().size() > PER_PAGE) {
            addRenderableWidget(Button.builder(Component.literal("<"), b -> { page = Math.max(0, page - 1); init(); })
                    .bounds(width / 2 - 130, top + 24 + PER_PAGE * 22 + 4, 40, 20).build());
            addRenderableWidget(Button.builder(Component.literal(">"), b -> {
                page = Math.min((list.beacons().size() - 1) / PER_PAGE, page + 1);
                init();
            }).bounds(width / 2 + 90, top + 24 + PER_PAGE * 22 + 4, 40, 20).build());
        }
    }

    private static String label(BoonPayloads.BeaconEntry entry) {
        String dimension = switch (entry.dimension()) {
            case "minecraft:overworld" -> Component.translatable("screen.roguelikeboons.beacon_path.overworld").getString();
            case "minecraft:the_nether" -> Component.translatable("screen.roguelikeboons.beacon_path.nether").getString();
            case "minecraft:the_end" -> Component.translatable("screen.roguelikeboons.beacon_path.end").getString();
            default -> entry.dimension();
        };
        String name = entry.name().isEmpty() ? Component.translatable("screen.roguelikeboons.beacon_path.unnamed").getString() : entry.name();
        return name + "  ·  " + entry.x() + ", " + entry.y() + ", " + entry.z() + "  ·  " + dimension;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int top = height / 2 - 100;
        graphics.drawCenteredString(font, title, width / 2, top, 0xFFFFE9A8);
        Component sub = list.beacons().isEmpty() ? Component.translatable("screen.roguelikeboons.beacon_path.none")
                : list.cooldown() > 0 ? Component.translatable("screen.roguelikeboons.beacon_path.cooldown", list.cooldown() / 60, list.cooldown() % 60)
                : Component.translatable("screen.roguelikeboons.beacon_path.hint");
        graphics.drawCenteredString(font, sub, width / 2, top + 12, 0xFFA0A0A0);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

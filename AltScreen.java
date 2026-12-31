package dev.wrench.alt;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;

public final class AltScreen extends Screen {
    private static final int LIST_TOP = 84;
    private static final int ROW = 24;

    private final Screen parent;
    private TextFieldWidget field;
    private int page;
    private String status = "";

    public AltScreen(Screen parent) {
        super(Text.literal("Alt Manager"));
        this.parent = parent;
    }

    private int perPage() {
        int room = height - 30 - LIST_TOP;
        return Math.max(1, Math.min(8, room / ROW));
    }

    @Override
    protected void init() {
        int cx = width / 2;
        field = new TextFieldWidget(textRenderer, cx - 100, 32, 200, 20, Text.literal("Nickname"));
        field.setMaxLength(16);
        field.setPlaceholder(Text.literal("Nickname"));
        addDrawableChild(field);

        addDrawableChild(ButtonWidget.builder(Text.literal("Add"), b -> {
            String n = field.getText().trim();
            if (AltManager.add(n)) {
                status = "Added " + n;
                clearAndInit();
            } else {
                status = "3 to 16 characters: letters, digits, _";
            }
        }).dimensions(cx - 100, 56, 64, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Random"), b ->
                field.setText(AltManager.randomName())).dimensions(cx - 32, 56, 64, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Use"), b -> {
            String n = field.getText().trim();
            if (AltManager.use(n)) {
                AltManager.add(n);
                status = "Logged in as " + n;
            } else {
                status = "3 to 16 characters: letters, digits, _";
            }
        }).dimensions(cx + 36, 56, 64, 20).build());

        List<String> alts = AltManager.alts();
        int per = perPage();
        int pages = Math.max(1, (alts.size() + per - 1) / per);
        page = Math.max(0, Math.min(page, pages - 1));
        int start = page * per;
        for (int i = 0; i < per && start + i < alts.size(); i++) {
            String name = alts.get(start + i);
            int y = LIST_TOP + i * ROW;
            addDrawableChild(ButtonWidget.builder(Text.literal(name), b -> {
                if (AltManager.use(name)) status = "Logged in as " + name;
            }).dimensions(cx - 100, y, 150, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Del"), b -> {
                AltManager.remove(name);
                clearAndInit();
            }).dimensions(cx + 54, y, 46, 20).build());
        }

        int by = height - 26;
        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> {
            page = Math.max(0, page - 1);
            clearAndInit();
        }).dimensions(cx - 100, by, 24, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                .dimensions(cx - 50, by, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> {
            page = Math.min(pages - 1, page + 1);
            clearAndInit();
        }).dimensions(cx + 76, by, 24, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        String title = "Alt Manager";
        ctx.drawText(textRenderer, title, width / 2 - textRenderer.getWidth(title) / 2, 8, 0xFFFFFFFF, true);
        String cur = "Current: " + AltManager.currentName();
        ctx.drawText(textRenderer, cur, width / 2 - textRenderer.getWidth(cur) / 2, 20, 0xFFA0A0B0, true);
        if (!status.isEmpty()) {
            ctx.drawText(textRenderer, status, width / 2 - textRenderer.getWidth(status) / 2, height - 40, 0xFF7DFFB3, true);
        }
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(parent);
    }
}

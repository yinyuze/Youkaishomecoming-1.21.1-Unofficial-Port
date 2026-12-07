package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.serialization.JsonOps;
import dev.xkmc.youkaishomecoming.fabric.CustomSpellSettings;
import dev.xkmc.youkaishomecoming.fabric.DanmakuShape;
import dev.xkmc.youkaishomecoming.fabric.HomecomingConfig;
import dev.xkmc.youkaishomecoming.fabric.SpellSettingsUpdate;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class CustomSpellSettingsScreen extends Screen {
    private final boolean homing;
    private final int slot;
    private final CustomSpellSettings defaults;
    private final Map<Field, String> values = new EnumMap<>(Field.class);
    private final Map<Field, EditBox> boxes = new EnumMap<>(Field.class);
    private DanmakuShape shape;
    private DyeColor color;
    private Component error;
    private boolean motionPage;

    CustomSpellSettingsScreen(Component title, CustomSpellSettings settings, CustomSpellSettings defaults, boolean homing, int slot) {
        super(title);
        this.homing = homing;
        this.slot = slot;
        this.defaults = defaults;
        populate(settings);
    }

    private void populate(CustomSpellSettings settings) {
        shape = settings.shape();
        color = settings.color();
        values.put(Field.BRANCHES, Integer.toString(settings.branches()));
        values.put(Field.STEPS, Integer.toString(settings.steps()));
        values.put(Field.DELAY, Integer.toString(settings.delay()));
        values.put(Field.BRANCH_ANGLE, Double.toString(settings.branchAngle()));
        values.put(Field.STEP_ANGLE, Double.toString(settings.stepAngle()));
        values.put(Field.RISE, Double.toString(settings.rise()));
        values.put(Field.SPEED, Double.toString(settings.speed()));
        values.put(Field.TURN_TIME, Integer.toString(settings.turnTime()));
        values.put(Field.RANGE, Double.toString(settings.range()));
        values.put(Field.RANGE_JITTER, Double.toString(settings.rangeJitter()));
        values.put(Field.ANGLE_JITTER, Double.toString(settings.angleJitter()));
        values.put(Field.SPEED_JITTER, Double.toString(settings.speedJitter()));
        values.put(Field.END_SPEED, Double.toString(settings.finalSpeed()));
    }

    @Override
    protected void init() {
        boxes.clear();
        int left = width / 2 - 112;
        int top = height / 2 - 66;
        addRenderableWidget(Button.builder(label("pattern_page"), button -> switchPage(false))
                .bounds(left, top - 22, 110, 18).build()).active = motionPage;
        addRenderableWidget(Button.builder(label("motion_page"), button -> switchPage(true))
                .bounds(left + 114, top - 22, 110, 18).build()).active = !motionPage;

        if (!motionPage) {
            addRenderableWidget(CycleButton.builder((DanmakuShape value) ->
                            label("shape." + value.name().toLowerCase(Locale.ROOT)))
                    .withValues(DanmakuShape.values()).withInitialValue(shape)
                    .create(left, top, 110, 18, label("shape"), (button, value) -> shape = value));
            addRenderableWidget(CycleButton.builder((DyeColor value) -> Component.translatable("color.minecraft." + value.getName()))
                    .withValues(DyeColor.values()).withInitialValue(color)
                    .create(left + 114, top, 110, 18, label("color"), (button, value) -> color = value));
        }

        List<Field> activeFields = motionPage
                ? (homing ? Field.HOMING_MOTION : Field.RING_MOTION) : Field.PATTERN;
        for (int i = 0; i < activeFields.size(); i++) {
            Field field = activeFields.get(i);
            int x = left + i % 2 * 114;
            int y = top + (motionPage ? 11 : 29) + i / 2 * 25;
            var box = new EditBox(font, x, y, 110, 15, label(field.key()));
            box.setMaxLength(10);
            box.setValue(values.get(field));
            box.setResponder(value -> values.put(field, value));
            boxes.put(field, addRenderableWidget(box));
        }

        int footer = top + 118;
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> save())
                .bounds(left, footer, 72, 18).build());
        addRenderableWidget(Button.builder(label("reset"), button -> {
            populate(defaults);
            error = null;
            rebuildWidgets();
        }).bounds(left + 76, footer, 72, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(left + 152, footer, 72, 18).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 101, 0xffffff);
        for (var entry : boxes.entrySet()) {
            var box = entry.getValue();
            graphics.drawString(font, label(entry.getKey().key()), box.getX(), box.getY() - 9, 0xffffff);
        }
        if (error != null) graphics.drawCenteredString(font, error, width / 2, height / 2 + 42, 0xff7777);
    }

    private void switchPage(boolean motion) {
        motionPage = motion;
        rebuildWidgets();
    }

    private void save() {
        try {
            var settings = new CustomSpellSettings(shape, color, integer(Field.BRANCHES), integer(Field.STEPS),
                    integer(Field.DELAY), decimal(Field.BRANCH_ANGLE), decimal(Field.STEP_ANGLE), decimal(Field.RISE),
                    decimal(Field.SPEED), integer(Field.TURN_TIME), decimal(Field.RANGE), decimal(Field.RANGE_JITTER),
                    decimal(Field.ANGLE_JITTER), decimal(Field.SPEED_JITTER), decimal(Field.END_SPEED));
            if (!settings.withinEditorLimits()
                    || CustomSpellSettings.CODEC.encodeStart(JsonOps.INSTANCE, settings).error().isPresent()) {
                error = label("invalid");
                return;
            }
            var rules = HomecomingConfig.customSpellRules(true);
            if (!rules.permits(settings)) {
                error = Component.translatable("youkaishomecoming.spell.duration_limit", rules.maxDuration());
                return;
            }
            ClientPlayNetworking.send(new SpellSettingsUpdate(slot, homing, settings));
            onClose();
        } catch (NumberFormatException exception) {
            error = label("invalid");
        }
    }

    private int integer(Field field) {
        return Integer.parseInt(values.get(field));
    }

    private double decimal(Field field) {
        return Double.parseDouble(values.get(field));
    }

    private static Component label(String field) {
        return Component.translatable("youkaishomecoming.spell." + field);
    }

    private enum Field {
        BRANCHES, STEPS, DELAY, BRANCH_ANGLE, STEP_ANGLE, RISE, SPEED, TURN_TIME,
        RANGE, RANGE_JITTER, ANGLE_JITTER, SPEED_JITTER, END_SPEED;

        static final List<Field> PATTERN = List.of(BRANCHES, STEPS, DELAY, BRANCH_ANGLE, STEP_ANGLE, RISE);
        static final List<Field> RING_MOTION = List.of(RANGE, RANGE_JITTER, ANGLE_JITTER, SPEED, END_SPEED, SPEED_JITTER);
        static final List<Field> HOMING_MOTION = List.of(RANGE, RANGE_JITTER, ANGLE_JITTER, SPEED, TURN_TIME);

        String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}

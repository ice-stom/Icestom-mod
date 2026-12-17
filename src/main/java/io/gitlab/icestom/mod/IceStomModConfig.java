package io.gitlab.icestom.mod;

import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.ColorControllerBuilder;
import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.SerialEntry;
import dev.isxander.yacl3.config.v2.api.serializer.GsonConfigSerializerBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.awt.Color;
import java.nio.file.Path;

public class IceStomModConfig {

    @SerialEntry
    public boolean enablePBLine = true;

    @SerialEntry
    public boolean enablePBLineSplines = false;

    @SerialEntry
    public boolean enableTrackRendering = true;

    @SerialEntry
    public boolean onlyRenderCheckpoints = true;

    @SerialEntry
    public Color pbLineColor = new Color(0x00FFFF);

    public static final ConfigClassHandler<IceStomModConfig> HANDLER = ConfigClassHandler.createBuilder(IceStomModConfig.class)
            .id(Identifier.fromNamespaceAndPath("icestom", "config"))
            .serializer(config -> GsonConfigSerializerBuilder.create(config)
                    .setPath(Path.of("config", "icestom_mod.json"))
                    .build())
            .build();

    public static IceStomModConfig get() {
        return HANDLER.instance();
    }

    public static Screen createScreen(Screen parentScreen) {
        return YetAnotherConfigLib.create(HANDLER, (defaults, config, builder) -> builder
                .title(Component.literal("IceStom Configuration"))
                .category(ConfigCategory.createBuilder()
                        .name(Component.literal("General"))
                        .tooltip(Component.literal("Basic settings for the mod"))

                        .option(Option.<Boolean>createBuilder()
                                .name(Component.literal("Enable PB Line"))
                                .description(OptionDescription.of(
                                        Component.literal("Renders your personal best line in the world.")))
                                .binding(
                                        defaults.enablePBLine,
                                        () -> config.enablePBLine,
                                        newVal -> config.enablePBLine = newVal)
                                .controller(BooleanControllerBuilder::create)
                                .build())

                        .option(Option.<Boolean>createBuilder()
                                .name(Component.literal("Enable PB Line Splines"))
                                .description(OptionDescription.of(
                                        Component.literal("Smooths the PB line using splines instead of straight segments.")))
                                .binding(
                                        defaults.enablePBLineSplines,
                                        () -> config.enablePBLineSplines,
                                        newVal -> config.enablePBLineSplines = newVal)
                                .controller(BooleanControllerBuilder::create)
                                .build())

                        .option(Option.<Color>createBuilder()
                                .name(Component.literal("PB Line Color"))
                                .description(OptionDescription.of(
                                        Component.literal("The color used to render the PB line.")))
                                .binding(
                                        defaults.pbLineColor,
                                        () -> config.pbLineColor,
                                        newVal -> config.pbLineColor = newVal)
                                .controller(opt -> ColorControllerBuilder.create(opt).allowAlpha(true))
                                .build())

                        .option(Option.<Boolean>createBuilder()
                                .name(Component.literal("Enable Track Rendering"))
                                .description(OptionDescription.of(
                                        Component.literal("Toggles rendering of the track.")))
                                .binding(
                                        defaults.enableTrackRendering,
                                        () -> config.enableTrackRendering,
                                        newVal -> config.enableTrackRendering = newVal)
                                .controller(BooleanControllerBuilder::create)
                                .build())

                        .option(Option.<Boolean>createBuilder()
                                .name(Component.literal("Only Render Checkpoints"))
                                .description(OptionDescription.of(
                                        Component.literal("Only renders checkpoints instead of the full track.")))
                                .binding(
                                        defaults.onlyRenderCheckpoints,
                                        () -> config.onlyRenderCheckpoints,
                                        newVal -> config.onlyRenderCheckpoints = newVal)
                                .controller(BooleanControllerBuilder::create)
                                .build())
                        .build())
        ).generateScreen(parentScreen);
    }
}
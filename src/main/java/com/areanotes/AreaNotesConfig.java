package com.areanotes;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup(AreaNotesConfig.GROUP)
public interface AreaNotesConfig extends Config {
    String GROUP = "areanotes";
    String AREAS_KEY = "areas";

    @ConfigItem(
        keyName = "showOverlay",
        name = "Show overlay",
        description = "Show the notes for the area you are standing in",
        position = 1
    )
    default boolean showOverlay() {
        return true;
    }

    @ConfigItem(
        keyName = "hideCompleted",
        name = "Hide ticked notes",
        description = "Hide notes you have ticked off in the overlay instead of marking them green (ticks reset on logout)",
        position = 2
    )
    default boolean hideCompleted() {
        return false;
    }

    @Range(min = 1, max = 50)
    @ConfigItem(
        keyName = "defaultRadius",
        name = "New area radius",
        description = "Tiles in each direction used when creating an area from your position",
        position = 3
    )
    default int defaultRadius() {
        return 10;
    }

    @ConfigItem(
        keyName = "showAreaOutline",
        name = "Show area outline",
        description = "Draw the boundary of saved areas on the ground",
        position = 4
    )
    default boolean showAreaOutline() {
        return true;
    }

    @Alpha
    @ConfigItem(
        keyName = "outlineColor",
        name = "Outline color",
        description = "Color of the ground boundary outline for saved areas",
        position = 5
    )
    default Color outlineColor() {
        return new Color(255, 165, 0, 180);
    }

    @ConfigItem(
        keyName = AREAS_KEY,
        name = "Areas",
        description = "Saved areas and notes (managed from the Area Notes panel)",
        hidden = true
    )
    default String areas() {
        return "[]";
    }
}

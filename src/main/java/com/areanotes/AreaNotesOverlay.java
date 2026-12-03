package com.areanotes;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

/** Draws the notes for every saved area the player is standing in. */
class AreaNotesOverlay extends OverlayPanel {
    private static final Color CHECKED_COLOR = new Color(80, 220, 100);
    private static final int BOX_SIZE = 10;

    private static final class RenderedNote {
        final String noteId;
        final boolean checked;
        final LineComponent component;

        RenderedNote(String noteId, boolean checked, LineComponent component) {
            this.noteId = noteId;
            this.checked = checked;
            this.component = component;
        }
    }

    private final AreaNotesPlugin plugin;
    private final AreaNotesConfig config;
    private volatile List<RenderedNote> renderedNotes = Collections.emptyList();

    AreaNotesOverlay(AreaNotesPlugin plugin, AreaNotesConfig config) {
        this.plugin = plugin;
        this.config = config;
        setPosition(OverlayPosition.TOP_LEFT);
    }

    @Override
    public Dimension render(Graphics2D graphics) {
        if (!config.showOverlay()) {
            renderedNotes = Collections.emptyList();
            return null;
        }

        panelComponent.getChildren().clear();
        List<RenderedNote> rendered = new ArrayList<>();

        for (Area area : plugin.getCurrentAreas()) {
            List<Note> notes = area.getNotesSnapshot().stream()
                .filter(n -> !(config.hideCompleted() && plugin.isChecked(n.getId())))
                .collect(Collectors.toList());
            if (notes.isEmpty()) {
                continue;
            }

            panelComponent.getChildren().add(TitleComponent.builder()
                .text(area.getName())
                .color(ColorScheme.BRAND_ORANGE)
                .build());

            for (Note note : notes) {
                boolean checked = plugin.isChecked(note.getId());
                // Leading spaces reserve room on the left for the drawn checkbox.
                LineComponent line = LineComponent.builder()
                    .left("    " + note.getText())
                    .leftColor(checked ? CHECKED_COLOR : Color.WHITE)
                    .build();
                panelComponent.getChildren().add(line);
                rendered.add(new RenderedNote(note.getId(), checked, line));
            }
        }

        if (rendered.isEmpty()) {
            renderedNotes = Collections.emptyList();
            return null;
        }

        Dimension size = super.render(graphics);
        drawCheckboxes(graphics, rendered);
        renderedNotes = rendered;
        return size;
    }

    private void drawCheckboxes(Graphics2D graphics, List<RenderedNote> rendered) {
        Object prevAA = graphics.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        for (RenderedNote entry : rendered) {
            Rectangle bounds = entry.component.getBounds();
            if (bounds == null) {
                continue;
            }
            int boxX = bounds.x + 1;
            int boxY = bounds.y + Math.max(0, (bounds.height - BOX_SIZE) / 2);

            graphics.setStroke(new BasicStroke(1f));
            graphics.setColor(entry.checked ? CHECKED_COLOR : Color.LIGHT_GRAY);
            graphics.drawRect(boxX, boxY, BOX_SIZE, BOX_SIZE);

            if (entry.checked) {
                graphics.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                graphics.setColor(CHECKED_COLOR);
                graphics.drawLine(boxX + 2, boxY + 5, boxX + 4, boxY + 8);
                graphics.drawLine(boxX + 4, boxY + 8, boxX + 8, boxY + 2);
            }
        }

        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, prevAA);
    }

    /** Returns the note ID at the given canvas point, or null if none was hit. */
    String getNoteIdAt(Point canvasPoint) {
        Rectangle overlayBounds = getBounds();
        if (overlayBounds == null || !overlayBounds.contains(canvasPoint)) {
            return null;
        }
        int localX = canvasPoint.x - overlayBounds.x;
        int localY = canvasPoint.y - overlayBounds.y;
        for (RenderedNote entry : renderedNotes) {
            Rectangle bounds = entry.component.getBounds();
            if (bounds != null && bounds.contains(localX, localY)) {
                return entry.noteId;
            }
        }
        return null;
    }
}

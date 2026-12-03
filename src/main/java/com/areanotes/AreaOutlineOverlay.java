package com.areanotes;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Draws the ground perimeter of saved areas on the player's current plane. */
class AreaOutlineOverlay extends Overlay {
    private final Client client;
    private final AreaNotesPlugin plugin;
    private final AreaNotesConfig config;

    AreaOutlineOverlay(Client client, AreaNotesPlugin plugin, AreaNotesConfig config) {
        this.client = client;
        this.plugin = plugin;
        this.config = config;
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_SCENE);
    }

    @Override
    public Dimension render(Graphics2D graphics) {
        if (!config.showAreaOutline()) {
            return null;
        }

        WorldView worldView = client.getTopLevelWorldView();
        if (worldView == null) {
            return null;
        }

        int currentPlane = worldView.getPlane();
        Color color = config.outlineColor();

        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setColor(color);
        graphics.setStroke(new BasicStroke(2f));

        for (Area area : plugin.getAreas()) {
            if (area.getPlane() != currentPlane) {
                continue;
            }
            drawAreaPerimeter(graphics, worldView, area);
        }

        return null;
    }

    private void drawAreaPerimeter(Graphics2D graphics, WorldView worldView, Area area) {
        int minX = area.getMinX();
        int maxX = area.getMaxX();
        int minY = area.getMinY();
        int maxY = area.getMaxY();

        // South edge (y == minY): polygon vertices 0 -> 1
        for (int x = minX; x <= maxX; x++) {
            drawTileEdge(graphics, worldView, x, minY, 0, 1);
        }
        // North edge (y == maxY): polygon vertices 2 -> 3
        for (int x = minX; x <= maxX; x++) {
            drawTileEdge(graphics, worldView, x, maxY, 2, 3);
        }
        // East edge (x == maxX): polygon vertices 1 -> 2
        for (int y = minY; y <= maxY; y++) {
            drawTileEdge(graphics, worldView, maxX, y, 1, 2);
        }
        // West edge (x == minX): polygon vertices 3 -> 0
        for (int y = minY; y <= maxY; y++) {
            drawTileEdge(graphics, worldView, minX, y, 3, 0);
        }
    }

    private void drawTileEdge(Graphics2D graphics, WorldView worldView, int worldX, int worldY, int v1, int v2) {
        LocalPoint lp = LocalPoint.fromWorld(worldView, worldX, worldY);
        if (lp == null) {
            return;
        }
        Polygon poly = Perspective.getCanvasTilePoly(client, lp);
        if (poly == null || poly.npoints < 4) {
            return;
        }
        graphics.drawLine(poly.xpoints[v1], poly.ypoints[v1], poly.xpoints[v2], poly.ypoints[v2]);
    }
}

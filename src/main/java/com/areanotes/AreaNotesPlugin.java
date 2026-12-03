package com.areanotes;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.input.MouseAdapter;
import net.runelite.client.input.MouseManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@PluginDescriptor(
    name = "Area Notes",
    description = "Save reminder checklists for areas and bosses. Notes show when you stand inside the area.",
    tags = {"notes", "reminder", "checklist", "area", "boss"}
)
public class AreaNotesPlugin extends Plugin {
    private static final Logger log = LoggerFactory.getLogger(AreaNotesPlugin.class);
    private static final Type AREA_LIST_TYPE = new TypeToken<List<Area>>() {}.getType();

    // Use RuneLite's shared Gson instead of creating our own (the Plugin Hub rejects fresh instances).
    @Inject
    private Gson gson;

    @Inject
    private Client client;

    @Inject
    private ClientToolbar clientToolbar;

    @Inject
    private OverlayManager overlayManager;

    @Inject
    private MouseManager mouseManager;

    @Inject
    private ConfigManager configManager;

    @Inject
    private AreaNotesConfig config;

    private final List<Area> areas = new CopyOnWriteArrayList<>();

    /** Note IDs ticked off this login session. Not persisted. */
    private final Set<String> checkedNoteIds = ConcurrentHashMap.newKeySet();

    private volatile WorldPoint playerLocation;

    /** Every saved area that contains the player's current tile. Areas can overlap, so this can hold several. */
    private volatile List<Area> currentAreas = Collections.emptyList();

    private AreaNotesOverlay overlay;
    private AreaOutlineOverlay outlineOverlay;
    private AreaNotesPanel panel;
    private NavigationButton navButton;

    private final MouseAdapter overlayClickListener = new MouseAdapter() {
        @Override
        public MouseEvent mousePressed(MouseEvent e) {
            if (!SwingUtilities.isLeftMouseButton(e) || e.isAltDown()) {
                return e;
            }
            AreaNotesOverlay currentOverlay = overlay;
            if (currentOverlay == null) {
                return e;
            }
            String noteId = currentOverlay.getNoteIdAt(e.getPoint());
            if (noteId != null) {
                toggleChecked(noteId);
                refreshPanel();
                e.consume();
            }
            return e;
        }
    };

    @Provides
    AreaNotesConfig provideConfig(ConfigManager configManager) {
        return configManager.getConfig(AreaNotesConfig.class);
    }

    @Override
    protected void startUp() {
        loadAreas();

        overlay = new AreaNotesOverlay(this, config);
        outlineOverlay = new AreaOutlineOverlay(client, this, config);
        overlayManager.add(overlay);
        overlayManager.add(outlineOverlay);
        mouseManager.registerMouseListener(overlayClickListener);

        panel = new AreaNotesPanel(this);
        navButton = NavigationButton.builder()
            .tooltip("Area Notes")
            .icon(createIcon())
            .priority(7)
            .panel(panel)
            .build();
        clientToolbar.addNavigation(navButton);

        updateCurrentAreas();
        refreshPanel();
    }

    @Override
    protected void shutDown() {
        mouseManager.unregisterMouseListener(overlayClickListener);
        overlayManager.remove(overlay);
        overlayManager.remove(outlineOverlay);
        clientToolbar.removeNavigation(navButton);
        overlay = null;
        outlineOverlay = null;
        panel = null;
        navButton = null;
        currentAreas = Collections.emptyList();
        playerLocation = null;
        checkedNoteIds.clear();
    }

    @Subscribe
    public void onGameTick(GameTick tick) {
        Player local = client.getLocalPlayer();
        playerLocation = local == null ? null : local.getWorldLocation();
        updateCurrentAreas();
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event) {
        if (event.getGameState() == GameState.LOGIN_SCREEN) {
            // Ticks are per login session, so clear them when the player logs out.
            checkedNoteIds.clear();
            playerLocation = null;
            updateCurrentAreas();
        }
    }

    // ----- Public API used by the panel and overlay -----

    public List<Area> getAreas() {
        return new ArrayList<>(areas);
    }

    /** All saved areas containing the player's current tile. Empty when none match or the player is logged out. */
    public List<Area> getCurrentAreas() {
        return currentAreas;
    }

    /** Creates an area around the player's current tile. Returns false if the player is not logged in. */
    public boolean createArea(String name) {
        WorldPoint location = playerLocation;
        if (location == null) {
            return false;
        }
        areas.add(new Area(name, location, config.defaultRadius()));
        persistAndRefresh();
        return true;
    }

    public void updateArea(String areaId, String newName, int newRadius) {
        Area area = findArea(areaId);
        if (area == null) {
            return;
        }
        if (newName != null && !newName.isBlank()) {
            area.setName(newName.trim());
        }
        area.setRadius(newRadius);
        persistAndRefresh();
    }

    public void deleteArea(String areaId) {
        areas.removeIf(a -> a.getId().equals(areaId));
        persistAndRefresh();
    }

    public void addNote(String areaId, String text) {
        Area area = findArea(areaId);
        if (area == null || text == null || text.isBlank()) {
            return;
        }
        area.addNote(new Note(text.trim()));
        persistAndRefresh();
    }

    public void editNote(String areaId, String noteId, String newText) {
        Area area = findArea(areaId);
        if (area == null || newText == null || newText.isBlank()) {
            return;
        }
        area.updateNote(noteId, newText.trim());
        persistAndRefresh();
    }

    public void deleteNote(String areaId, String noteId) {
        Area area = findArea(areaId);
        if (area == null) {
            return;
        }
        area.removeNote(noteId);
        persistAndRefresh();
    }

    public boolean isChecked(String noteId) {
        return checkedNoteIds.contains(noteId);
    }

    public void toggleChecked(String noteId) {
        if (!checkedNoteIds.remove(noteId)) {
            checkedNoteIds.add(noteId);
        }
    }

    // ----- Internals -----

    private void updateCurrentAreas() {
        List<Area> found = findAreasAt(playerLocation);
        if (!found.equals(currentAreas)) {
            currentAreas = found;
            refreshPanel();
        }
    }

    /** Returns every saved area containing the point, in the order they were created. */
    private List<Area> findAreasAt(WorldPoint point) {
        List<Area> matches = new ArrayList<>();
        if (point == null) {
            return matches;
        }
        for (Area area : areas) {
            if (area.contains(point)) {
                matches.add(area);
            }
        }
        return matches;
    }

    private Area findArea(String areaId) {
        for (Area area : areas) {
            if (area.getId().equals(areaId)) {
                return area;
            }
        }
        return null;
    }

    private void persistAndRefresh() {
        saveAreas();
        updateCurrentAreas();
        refreshPanel();
    }

    private void refreshPanel() {
        AreaNotesPanel p = panel;
        if (p != null) {
            SwingUtilities.invokeLater(p::refresh);
        }
    }

    private void loadAreas() {
        areas.clear();
        String json = config.areas();
        if (json == null || json.isBlank()) {
            return;
        }
        try {
            List<Area> loaded = gson.fromJson(json, AREA_LIST_TYPE);
            if (loaded != null) {
                areas.addAll(loaded);
            }
        } catch (JsonParseException e) {
            // Leave the list empty rather than crash the plugin on bad saved data.
            log.error("Could not read saved areas", e);
        }
    }

    private void saveAreas() {
        configManager.setConfiguration(AreaNotesConfig.GROUP, AreaNotesConfig.AREAS_KEY,
            gson.toJson(new ArrayList<>(areas), AREA_LIST_TYPE));
    }

    private static BufferedImage createIcon() {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(ColorScheme.BRAND_ORANGE);
        g.fillRoundRect(2, 1, 12, 14, 3, 3);
        g.setColor(Color.DARK_GRAY);
        g.fillRect(4, 5, 8, 1);
        g.fillRect(4, 8, 8, 1);
        g.fillRect(4, 11, 6, 1);
        g.dispose();
        return image;
    }
}

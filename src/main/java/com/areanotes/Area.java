package com.areanotes;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.runelite.api.coords.WorldPoint;

/**
 * A named rectangular region on one plane, with a list of notes that should be
 * shown while the player stands inside it.
 */
public class Area {
    private String id = UUID.randomUUID().toString();
    private String name = "";
    private int plane;
    private int minX;
    private int maxX;
    private int minY;
    private int maxY;
    private List<Note> notes = new ArrayList<>();

    // Required by Gson
    public Area() {
    }

    /**
     * Creates an area that is a square of {@code radius} tiles around {@code center}.
     */
    public Area(String name, WorldPoint center, int radius) {
        this.name = name;
        this.plane = center.getPlane();
        this.minX = center.getX() - radius;
        this.maxX = center.getX() + radius;
        this.minY = center.getY() - radius;
        this.maxY = center.getY() + radius;
    }

    public boolean contains(WorldPoint point) {
        return point.getPlane() == plane
            && point.getX() >= minX && point.getX() <= maxX
            && point.getY() >= minY && point.getY() <= maxY;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getPlane() {
        return plane;
    }

    public int getMinX() {
        return minX;
    }

    public int getMaxX() {
        return maxX;
    }

    public int getMinY() {
        return minY;
    }

    public int getMaxY() {
        return maxY;
    }

    public int getRadius() {
        return Math.max(1, (maxX - minX) / 2);
    }

    /** Resizes the area around its current center tile. */
    public void setRadius(int radius) {
        int clamped = Math.max(1, Math.min(50, radius));
        int centerX = (minX + maxX) / 2;
        int centerY = (minY + maxY) / 2;
        this.minX = centerX - clamped;
        this.maxX = centerX + clamped;
        this.minY = centerY - clamped;
        this.maxY = centerY + clamped;
    }

    public synchronized List<Note> getNotesSnapshot() {
        return new ArrayList<>(notes);
    }

    public synchronized void addNote(Note note) {
        notes.add(note);
    }

    public synchronized void updateNote(String noteId, String newText) {
        for (Note note : notes) {
            if (note.getId().equals(noteId)) {
                note.setText(newText);
                return;
            }
        }
    }

    public synchronized void removeNote(String noteId) {
        notes.removeIf(n -> n.getId().equals(noteId));
    }
}

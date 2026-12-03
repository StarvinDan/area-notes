package com.areanotes;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

public class AreaTest {

    @Test
    public void containsChecksBoundsAndPlane() {
        Area area = new Area("Olm", new WorldPoint(1000, 1000, 0), 2);

        assertTrue(area.contains(new WorldPoint(1000, 1000, 0)));
        assertTrue(area.contains(new WorldPoint(998, 1002, 0)));
        assertFalse(area.contains(new WorldPoint(1003, 1000, 0)));
        assertFalse(area.contains(new WorldPoint(1000, 997, 0)));
        assertFalse(area.contains(new WorldPoint(1000, 1000, 1)));
    }

    @Test
    public void areasAndNotesSurviveGsonRoundTrip() {
        Gson gson = new Gson();
        Type listType = new TypeToken<List<Area>>() {}.getType();

        Area area = new Area("Vardorvis", new WorldPoint(3000, 4000, 0), 5);
        area.addNote(new Note("Bring stamina potion"));
        area.addNote(new Note("Turn off long range"));

        List<Area> original = new ArrayList<>();
        original.add(area);

        List<Area> loaded = gson.fromJson(gson.toJson(original, listType), listType);

        assertEquals(1, loaded.size());
        Area copy = loaded.get(0);
        assertEquals(area.getId(), copy.getId());
        assertEquals("Vardorvis", copy.getName());
        assertTrue(copy.contains(new WorldPoint(3005, 3995, 0)));
        assertEquals(2, copy.getNotesSnapshot().size());
        assertEquals("Bring stamina potion", copy.getNotesSnapshot().get(0).getText());
    }

    @Test
    public void removeNoteOnlyRemovesMatchingId() {
        Area area = new Area("Test", new WorldPoint(0, 0, 0), 1);
        Note keep = new Note("keep");
        Note drop = new Note("drop");
        area.addNote(keep);
        area.addNote(drop);

        area.removeNote(drop.getId());

        List<Note> remaining = area.getNotesSnapshot();
        assertEquals(1, remaining.size());
        assertEquals(keep.getId(), remaining.get(0).getId());
    }

    @Test
    public void setRadiusResizesAroundCenter() {
        Area area = new Area("Barrows", new WorldPoint(3566, 3315, 0), 10);
        assertEquals(10, area.getRadius());

        area.setRadius(5);
        assertEquals(5, area.getRadius());
        assertTrue(area.contains(new WorldPoint(3571, 3320, 0)));
        assertFalse(area.contains(new WorldPoint(3572, 3315, 0)));
    }

    @Test
    public void updateNoteChangesTextInPlace() {
        Area area = new Area("Olm", new WorldPoint(0, 0, 0), 5);
        Note note = new Note("Bring stam");
        area.addNote(note);

        area.updateNote(note.getId(), "Bring stamina potion");
        assertEquals("Bring stamina potion", area.getNotesSnapshot().get(0).getText());
    }
}

package com.areanotes;

import java.util.UUID;

/**
 * A single reminder inside an {@link Area}. Ticked-off state is not stored here;
 * it lives in memory in the plugin so it resets each login session.
 */
public class Note {
    private String id = UUID.randomUUID().toString();
    private String text = "";

    // Required by Gson
    public Note() {
    }

    public Note(String text) {
        this.text = text;
    }

    public String getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }
}

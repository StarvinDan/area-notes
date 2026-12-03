package com.areanotes;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/**
 * Launches RuneLite in developer mode with the Area Notes plugin loaded.
 * Run this main method from your IDE to test the plugin in the client.
 */
public class AreaNotesPluginTest {
    public static void main(String[] args) throws Exception {
        ExternalPluginManager.loadBuiltin(AreaNotesPlugin.class);
        RuneLite.main(args);
    }
}

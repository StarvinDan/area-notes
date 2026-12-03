# Area Notes

A [RuneLite](https://runelite.net) plugin for Old School RuneScape that saves reminder checklists for areas and bosses.

Stand somewhere, create an area, and add notes such as "Bring stamina potion" or "Turn off long range before Olm". When you are inside the area, the notes appear in an on-screen overlay.

## Features

- Create named areas around your current position, with an adjustable radius.
- Add, edit, and delete notes for each area. Edit note text inline in the sidebar.
- Notes appear in an overlay while you stand inside an area. Overlapping areas all show their notes.
- Tick notes off during a session. Ticked notes turn green and show a checkmark. Ticks reset when you log out.
- Click a note in the overlay to tick it. The click does not pass through to the game.
- Optional ground outline showing the boundary of saved areas on your current plane.

## Settings

| Setting | Default | Description |
| --- | --- | --- |
| Show overlay | On | Show notes for the area you are standing in |
| Hide ticked notes | Off | Hide ticked notes instead of marking them green |
| New area radius | 10 | Tiles in each direction used when creating an area |
| Show area outline | On | Draw area boundaries on the ground |
| Outline color | Orange | Color of the ground outline |

## Data storage

Areas and notes are saved in your RuneLite profile configuration (config group `areanotes`). Every account that uses the same RuneLite profile sees the same areas.

## Development

Requirements: JDK 21 (the plugin compiles to Java 11 bytecode).

```
./gradlew build      # compile and run unit tests
./gradlew runClient  # launch RuneLite in developer mode with the plugin loaded
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

`runClient` starts RuneLite with `--developer-mode`, `--debug`, and `-ea` (assertions, which RuneLite requires). To log in, open the developer tools icon in the RuneLite sidebar, click **Add Jagex Account**, and follow the prompts. The Jagex Launcher's copy of RuneLite does not run in developer mode and will not load this plugin.

## License

BSD 2-Clause. See [LICENSE](LICENSE).

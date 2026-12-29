<p align="center"><img src="docs/banner.png" alt="Wintertodt Mass Helper" width="600"></p>

Wintertodt Mass Helper is a RuneLite plugin for mass Wintertodt games. It shows you the next click, gets you to 500
points with as few fletches as possible, and then switches you to burning plain roots for Firemaking XP.

## Features

### The next click

- **Exactly enough fletching**

  The panel counts how many roots you still need to fletch to reach 500, from your real points and what is in your
  bag. A sound tells you when to stop.

  ![The panel during fletching](docs/panel-fletch.png)

- **Chop and burn after 500**

  Once 500 points are secured the ring turns green and the knife is left alone. The panel shows how many roots still
  fit in the time left, and says "Feed now" when it is time to empty your bag.

  ![The panel after 500 points](docs/panel-burn.png)

- **Highlights in the arena and in your bag**

  The brazier, roots or bag items for the next step glow. The glow fades while you are already doing the right thing.

### Supplies

- **Everything you are missing, all at once**

  Between rounds every crate you still need is outlined, together with the sprouting roots for potions. Each outline
  goes away as soon as you have the item.

  ![The panel between rounds](docs/panel-lobby.png)

### Staying alive and useful

- **Low warmth**

  The potion glows red when your warmth gets low. The level is worked out from your Firemaking level, warm clothing
  and the lit braziers, or you can set your own.

  ![The panel at low warmth](docs/panel-low-warmth.png)

- **Heal, relight and repair**

  Points you to a downed pyromancer in your corner, and to your brazier when it goes out or breaks.

### Sounds

- **Click again, step done and danger**

  Three short sounds with their own volume. "Important only" drops the idle sound. A RuneLite notification can be
  sent as well.

### Display

- **One panel instead of the game's display**

  Your warmth and the Wintertodt's energy are on the panel, so the game's own circle and bars are hidden while it
  shows. Turn off "Hide the game's display" to keep both. Hold Alt and drag the panel's edge to resize it.

- **Hide other players**

  Optional. Stops drawing everyone else while you are in the Wintertodt area.

## Avoiding double alerts

RuneLite's own plugins can sound for the same events. To hear only this plugin, turn these off:

- **Wintertodt:** the damage, full inventory, empty inventory, brazier extinguish and round notifications
- **Idle Notifier:** idle animation notifications

## Credits

The panel uses the Noto Sans font under the
[SIL Open Font License](src/main/resources/com/oveduumnakal/wintertodtmass/fonts/OFL.txt).

## Links

- [Report a bug](https://github.com/Oveduumnakal/Wintertodt-Mass-Helper-Plugin/issues/new?template=bug_report.yml)
- [Request a feature](https://github.com/Oveduumnakal/Wintertodt-Mass-Helper-Plugin/issues/new?template=feature_request.yml)
- [Buy me a coffee](https://buymeacoffee.com/oveduumnakal)

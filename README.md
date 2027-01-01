<p align="center"><img src="docs/banner.jpg" alt="Easy Wintertodt" width="600"></p>

Easy Wintertodt is a RuneLite plugin for mass Wintertodt games. It shows you the next click, gets you to 500
points with as few fletches as possible, and then switches you to burning plain roots for Firemaking XP. It only
shows you what to do: every click is yours.

![The start of a round: the roots to chop, how many, and where to stand](docs/game-chop.jpg)

## Features

### The next click

- **Exactly enough fletching**

  The panel counts how many roots you still need to fletch to reach 500, from your real points and what is in your
  bag. A sound tells you when to stop.

  With no knife the round is played with plain roots instead: chop, feed, repeat. The "Goal" setting can also keep you
  fletching after 500, or leave the knife out of every round.

  ![The panel during fletching](docs/panel-fletch.png)

- **Chop and burn after 500**

  Reaching 500 plays its own sound and turns the ring green, and the knife is left alone. The green ring then fills up
  again towards the next reward, every further 500 points, with a dimmer part for what is in your bag. The panel shows
  the rewards your points are worth so far, how many roots still fit, about how long the round will last, and "Feed now"
  when it is time to empty your bag.

  ![Chopping and burning after 500 points](docs/game-burn.jpg)

- **Bars above your head**

  Set "Bars position" to Overhead to move the warmth and time bars from the panel to above your head. The orange bar the
  game shows there when you get cold is then hidden.

- **Highlights in the arena and in your bag**

  The brazier, roots or bag items for the next step glow. The glow fades while you are already doing the right thing.
  An arrow at the edge of the view points to a next click you cannot see, and the inventory tab is outlined when the
  next click is in a closed bag. When the panel says "Make space", the root to drop is outlined in your bag. Set the
  colours and how thick the outline is in the settings.

- **Where to stand**

  The tile where snowfall and a breaking brazier are least likely to hit you is outlined, for chopping, fletching and
  feeding. Turn it off with "Show where to stand".

  ![The brazier to feed and the tile to stand on](docs/game-feed.jpg)

- **A count where you are looking**

  A small card hovers over the roots or the brazier and shows how many are left to chop, fletch or feed. It moves aside
  when it would cover you or the tile to stand on.
  The last 5 seconds before a round are counted down over your brazier. To change which one is yours, stop beside
  another between rounds. When your brazier goes out within 6 tiles of you, the 2.4 seconds in which you can still
  start relighting it for the points are counted down too. From the roots that is hardly ever.

  ![The floating cards](docs/floating-cards.png)

  ![The countdown over the brazier](docs/game-countdown.jpg)

### Supplies

- **Everything you are missing, all at once**

  Between rounds every crate you still need is outlined, together with the sprouting roots for potions. Each outline
  goes away as soon as you have the item. The panel also counts your warm clothing, up to the four pieces that help.

  ![With no potion yet: the crate and the sprouting roots to make one, in red](docs/game-crates.jpg)

  ![The panel between rounds](docs/panel-lobby.png)

- **Rewards owed**

  The rewards waiting for you are shown over the reward cart in the camp, and in a box next to the panel between rounds.
  After a round the box also shows how many that round paid, like "+3".

  ![The rewards over the cart](docs/game-rewards.jpg)

  ![The end of a round that paid three rewards](docs/game-round-end.jpg)

### Staying alive and useful

- **No potion**

  Starting a round with no potion and no food plays the danger sound. A red potion stays on the panel, and the potion
  crate and sprouting roots stay outlined in red, until you have one. Red is the default "Danger colour".
  With "Doses wanted" at 0 there is no such warning, but a cold player with nothing to drink or eat is still shown how
  to get a potion between rounds.

- **Low warmth**

  The whole panel turns red and the potion glows when your warmth gets low, or your food if you have no potion left.
  The level is worked out from your Firemaking level, warm clothing and the lit braziers, or you can set your own.
  The danger sound plays again if your warmth keeps falling.

  ![The panel at low warmth](docs/panel-low-warmth.png)

- **How much a potion or food warms you**

  Hover a rejuvenation potion or food in your bag, and the warmth bar, on the panel or above your head, shows how far
  one click fills it.

- **The nearest pyromancer's health**

  A bar above her shows her health during a round, also after the game has hidden its own. It turns grey when that may be
  old: after she was out of your view, or when you first see her in mid-round. A grey bar keeps the last health seen
  until the game tells it again. The bar moves aside when it would cover you or the tile to stand on. Turn it off with
  "Pyromancer health".

- **Heal, relight and repair**

  Points you to a downed pyromancer in your corner, and to your brazier when it breaks. When your brazier goes out, it
  sends you there if you can arrive before someone else is likely to light it, or if nobody does. When no brazier is
  lit and you lack the tinderbox or hammer, it points you to the crate. With "Relight and repair" off, neither tool is
  asked for.

### Sounds

- **Click again, step done, 500 reached and danger**

  Four short sounds with their own volume, and a test sound when you change it. "Step done" plays when it is time to
  stop chopping or fletching, and when your bag is empty. "Click again" also plays 5 seconds before a round; "Round-start warning" sets the time,
  and 0 turns it off. "Important only" drops the idle sound and keeps the round-start one. A RuneLite notification can
  be sent as well.

### Display

- **One panel instead of the game's display**

  Your warmth and the Wintertodt's energy are on the panel, so the game's own circle and bars are hidden while it
  shows. Turn off "Hide the game's display" to keep both. Hold Alt and drag the panel's edge to resize it. Hold
  Shift, right-click the panel and pick "Configure" to open the settings.

- **Readable on a large screen**

  The panel, the floating cards and the bars grow with the game's window when it is higher than 1080p. A panel you
  resized yourself keeps your size. If the text looks fuzzy because Stretched Mode or your screen enlarges the game, set
  "Text style" to "Game font": RuneScape's letters stay sharp. A panel made much smaller keeps the smooth font, as the
  game's does not fit on it.

- **Hide other players**

  Optional. Stops drawing everyone else and their pets while you are in the Wintertodt area. "Keep friends and clan
  visible" under Crowd, off by default, leaves those on screen.

## Avoiding double alerts

Easy Wintertodt replaces RuneLite's own **Wintertodt** plugin, so the two cannot be on together. Starting Easy
Wintertodt switches the other off, and turning that back on switches Easy Wintertodt off. Other Wintertodt plugins, such
as Dark Wintertodt, are left alone.

If you update from 1.0 with RuneLite's plugin on, Easy Wintertodt may be off after the first start. Turn it on again once.

RuneLite's **Idle Notifier** can sound for the same events too. To hear only this plugin, turn off its idle animation
notifications.

## Credits

The panel uses the Noto Sans font under the
[SIL Open Font License](src/main/resources/com/oveduumnakal/easywintertodt/fonts/OFL.txt).

## Links

- [Report a bug](https://github.com/Oveduumnakal/Easy-Wintertodt/issues/new?template=bug_report.yml)
- [Request a feature](https://github.com/Oveduumnakal/Easy-Wintertodt/issues/new?template=feature_request.yml)
- [Buy me a coffee](https://buymeacoffee.com/oveduumnakal)

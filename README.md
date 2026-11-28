# Simple Trophies

Simple Trophies adds one block, and if you guess what it is correctly first try I'll give you a hundred bucks

<img src="https://raw.githubusercontent.com/quat1024/simpletrophies/master/.github/trophoo.png"/>

## Features

- Trophies!
- They display a rotating item (which cannot be retrieved by players)
- Can optionally have a custom color!
- And custom name!
- The name will show up when you hover over a placed trophy!

## Not features

- No methods are added for actually *obtaining* these trophies. That's on you.
- Definitely not a rip off of Age of Engineering's trophies. No sir.

<img src="https://raw.githubusercontent.com/quat1024/simpletrophies/master/.github/topee.png"/>

## Usage

### Illegal hacker NBT

Give your players a `simple_trophies:trophy` item with special NBT. All values are optional; if not specified, they will be created (which helps avoid problems caused by placing/breaking a trophy causing it to not stack with other trophies etc etc)

- `TrophyName`: a string. Determines the name of the trophy item. Will change the item's name, and also the name that is displayed when you hover over the trophy block. Translation keys are acceptable values - in fact, all names passed in are treated as localization keys. Defaults to an empty string, which causes the name to display as "Trophy" and no in-world tooltip to appear.
- `TrophyItem`: an item stack. Determines the item that is rotating on the trophy. Will show on the tooltip. Defaults to air.
- `TrophyColorRed`, `TrophyColorGreen`, `TrophyColorBlue`: an integer 0 - 255, determines the tint of the inner ring of the trophy. All default to 255 which makes white.
- `TrophyVariant`: a string. Determines the look of the trophy. There's a few to choose from:
  * "classic": The one you see above. Designed by yours truly. This is the default one.
  * "neon": A pulsating grey look. **Designed by 0x00FF00**.
  * "gold": A shiny, smooth gold look. **Designed by 0x00FF00**.
- `TrophyShowsTooltip`: a boolean. If this is true (er, if it's `1b` because NBT is weird), the tooltip of the displayed item will be repeated on the trophy's own tooltip. This is usually what you want, but some items are weird about this, so you can set it to false. It defaults to true.
  * If some funky item is crashing when showing the tooltip, btw, there's a clientside tooltip killswitch in the config.
- `TrophyEarnedTime`: a long, representing the amount of seconds past January 1, 1970 in the server's time zone that the trophy was earned at. If not specified, the default value is *right now*, so **don't put this tag on trophies you give to the player!**

As an example, here's how I could use an NBT tag to give myself that diamond axe trophy. Newlines added for clarity.

    /give @p simple_trophies:trophy 1 0 {
      TrophyItem:{id:"minecraft:diamond_axe",Count:1b,Damage:0s},
      TrophyName:"Cut th tree yes haha",
      TrophyColorRed:179,
      TrophyColorGreen:49,
      TrophyColorBlue:44,
      TrophyVariant:"classic"
    }

### Creative mode magic fairy stuff

Only if you are in Creative mode, you can create these trophies in-game without resorting to NBT hacking, if you prefer.

- Right click with a (vanilla) dye to set the color.
  - Holding dye in your mainhand *and* offhand at the same time will set the color to the RGB average of the two.
- Right click with any other item to set the item to whatever you're holding.
  - Empty hand will clear it.
  - Yeah this means you can't make a trophy of a vanilla dye without NBT hacking. Deal with it.
- You can pick-block the trophy (or just break it, it will drop, even in creative) to get an item form. No need to hold CTRL when you pick block.
- Rename a trophy in an anvil to change the name.
  - Since you can't *remove* a custom name with an anvil, the special anvil name `<CLEAR>` has been special cased for that purpose.
  - NB: when you pull the item out, it uses Minecraft's standard anvil naming format (italic) instead of the cool custom one (not italic), but it will get changed as soon as you bring it in to your inventory. Other anvil-related junk tags like repair cost will get deleted too.
  
(You may also edit placed trophies in-world using `/blockdata`, as usual.)

Once you are happy with your trophy item, right-click in the air with it. This will dump its NBT tag into the log and also copy it to your clipboard. *The datetime that the trophy was earned at is erased from this NBT tag* - it will be created the first time a player picks up the trophy item.

*None of these functions are available outside of Creative mode* so no need to worry about your players screwing up their hard earned trophies lol.

## Wtf dude it looks like GAR-BOGE!!!!!! pls fix kthx!!!!!!!!!!!!!!!

It's just a plain ol block model, so feel free to remodel it however you'd like. Anything with a `tintindex` of 0 will be tinted the custom color. How neat is that.

- Tiny brain: Retexture it and load your texture with Resource Loader.
- Medium brain: Remodel it and load your new model with Resource Loader.
- Galaxy brain: Pull request your model.

## Boring legal shit noone cares about except free software zealots

> This Source Code Form is subject to the terms of the Mozilla Public
> License, v. 2.0. If a copy of the MPL was not distributed with this
> file, You can obtain one at http://mozilla.org/MPL/2.0/.

Tl;dr Do whatever you want, use it, share it, update it, repost it, make money off of it, etc etc etc. All I care about is that you keep it free software.
## 1.20.1 Forge port

This branch is the same mod ported to Minecraft 1.20.1 / Forge 47 (`1.20.1-47.4.16`).
Block models, textures and translations are the original assets by quaternary and
0x00FF00, unchanged. Licensed MPL-2.0 — see `LICENSE.md`.

### What is different from the 1.21.1 NeoForge branch

The feature set is the same; what had to change is everything that 1.20.1 does not have:

- **Trophy payload is NBT, not a data component.** One `Trophy` compound tag on the
  item stack and on the block entity holds `TrophyName`, `TrophyDescription`,
  `TrophyEffects`, `TrophyItem`, `TrophyColor`, `TrophyVariant`, `TrophyEarnedAt` and
  `TrophyShowsTooltip` — the key names the 1.12.2 mod already used, so hand written
  trophies keep working.
- **Config is `ForgeConfigSpec`** instead of `ModConfigSpec`; same file,
  `config/simple_trophies-client.toml`.
- **Block interaction is `Block#use`.** 1.20.1 predates `useItemOn` and
  `ItemInteractionResult`, so a dye or an item in hand is read from the interaction hand.
- **The in-inventory renderer is handed over through `Item#initializeClient` and
  `IClientItemExtensions`**, because there is no `RegisterClientExtensionsEvent` yet.
- **The glow builds its own render type.** 1.20.1 has no `RenderType.dragonRays()`, so
  `FxGeometry` assembles an additive position-colour type (`simple_trophies_additive`)
  with the vanilla `position_color` shader, additive blending and no depth write.
  `RenderType#create` is private, so `META-INF/accesstransformer.cfg` opens it and the
  jar manifest declares that file as `FMLAT`.
- **Two 1.20.1 API names**: `ParticleTypes.WHITE_SMOKE` does not exist yet (silver
  sparkles use `WHITE_ASH`), and a dye's RGB comes from `DyeColor#getFireworkColor()`.
- **`META-INF/mods.toml`** with `forge` `[47,)` and `minecraft` `[1.20.1,1.21)`
  dependencies, and a `pack.mcmeta` at pack format 15.

### Building

Requires a JDK 17 (Gradle 8.1.1, which is pinned in the wrapper, only runs on 17 —
ForgeGradle 6 breaks on Gradle 8.9 and newer).

```bash
./gradlew build     # jar lands in build/libs/simple_trophies-1.2.4.jar
./gradlew runClient # dev client
./gradlew runServer # dev server (run/server)
```

`gradle.properties` points Gradle at a local JDK 17 installation and forbids the
automatic toolchain download; change `org.gradle.java.home` and
`org.gradle.java.installations.paths` to your own JDK 17 on another machine, or drop
both lines and let Gradle find one.

### Verifying it on this machine

Checked against the real thing rather than by inspection:

- `./gradlew build` produces `simple_trophies-1.2.4.jar` with `META-INF/mods.toml` and
  the access transformer manifest entry.
- A Forge 47.4.16 dedicated server loads the mod (`Simple Trophies 1.2.4 loaded`),
  parses `simple_trophies:rune` and the four tier presets from the data packs, and
  reaches `Done (…)!` with no crash report.
- Over RCON: `/simpletrophies effects` and `/simpletrophies presets` report what
  parsed, `setblock … simple_trophies:trophy[trophy_variant=gold,lit=true]` places the
  block, `data merge block` is read back field by field (including the effect DSL
  round trip), and breaking the block drops the trophy item with its full `Trophy` tag.
- The dev client starts, loads a world and joins it with no model or render errors.
- The hover label is not world-space text. Drawing a string from a block entity
  renderer or a level render stage never reached the screen in 1.20.1 — measured by
  capturing the same frame with and without the label and diffing the pixels: 17
  changed pixels out of 410k, all of them clouds, and a hardcoded giant magenta test
  string drawn the same way also produced zero pixels, in both `normal` and `see`
  modes. So the label projects the trophy's anchor to screen coordinates and draws
  with the GUI text path, which is the one every other string on screen already uses.

Not verified: the in-world look of the glow geometry, the hover label and the
in-inventory renderer were not looked at on screen — that needs a player in front of
the game.

### Effects, presets and the hover label

The command, effect DSL, data driven effects, tier presets and the `label` styling are
identical to the 1.21.1 branch; the documentation for them lives in that branch's
README section (`git show 1.21.1:README.md` shows it once that branch has the port).
Short version:

| option | what it does |
|---|---|
| `aura` `orbit` `beam` | dust spirals, a fast ring, a column of light and sparks |
| `halo` `pool` `rune` | additive geometry: rings over the pedestal, a light pool, a data driven example |
| `glow` `light` | enchantment glint on the displayed item, and block light from the trophy |
| `label` | styles the hover name plate: colour, gradient, rainbow, wave, glow, shadow, height |
| `all` | every built-in effect at once |
| `@tier=bronze\|silver\|gold\|mythic` | base style, trim colour and a bundle of effects |

```
/simpletrophies give @s minecraft:nether_star obsidian #7B2FBE @halo(r=0.8;s=0.6),pool,beam(h=2.2),light 终焉之星 | 从终焉炉里捞出来的那颗
/simpletrophies give @s minecraft:enchanted_golden_apple @tier=mythic 终焉之星 | 你能拿到它，说明你已经通关了
```

Effects a pack adds live in `data/<pack>/trophy_effect/<name>.json` and presets in
`data/<pack>/trophy_preset/<name>.json`; both are plain resources re-read on
`/reload`, and `/simpletrophies effects` prints what actually parsed.

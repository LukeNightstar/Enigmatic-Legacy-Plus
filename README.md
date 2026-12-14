# Enigmatic Legacy Plus — Minecraft 26.1.2 Port (Unofficial)

> **This is an unofficial, modified port. I do not own Enigmatic Legacy.**
>
> **Enigmatic Legacy** and all of its code, assets and binaries are the property of their original creator,
> **[Aizistral](https://aizistral.com/)**.
> Official distribution source: **[Aizistral-Studios/Enigmatic-Legacy](https://github.com/Aizistral-Studios/Enigmatic-Legacy)**
>
> This project is based on **[Enigmatic Legacy Plus](https://github.com/Auviotre/Enigmatic-Legacy-Plus)** by
> **[Auviotre](https://github.com/Auviotre)**, an unofficial port of Enigmatic Legacy to Minecraft 1.21.1.

## Credits

| Role | Who |
|---|---|
| Original author and owner of Enigmatic Legacy | [Aizistral](https://aizistral.com/) — [Enigmatic-Legacy](https://github.com/Aizistral-Studios/Enigmatic-Legacy) |
| Unofficial 1.21.1 port (Enigmatic Legacy Plus) | [Auviotre](https://github.com/Auviotre) — [Enigmatic-Legacy-Plus](https://github.com/Auviotre/Enigmatic-Legacy-Plus) |
| Unofficial 26.1.2 port (this repository, branch `26.1.2`) | [LukeNightstar](https://github.com/LukeNightstar) |

## Modifications

This repository **modifies** Auviotre's Enigmatic Legacy Plus (1.21.1-1.1.3). The modifications are:

- Porting the mod from Minecraft 1.21.1 / NeoForge 21.1 to **Minecraft 26.1.2 / NeoForge 26.1.2**.
- Updating dependencies to their 26.1.2 versions (Curios, Patchouli, JEI and compat mods).
- Adding a native EMI plugin (`compat/emi`) for [SEMI](https://github.com/Pandaismyname1/SEMI), the EMI continuation
  that exists for 26.1.2: Spellstone Crafting and Tainting categories, the Annihilating Sword recipe and recipe filling
  for the Spellstone Table. SEMI should also be installed on the server, since 26.1.2 clients only receive the recipes
  a server sends them.
- Replacing the **Caelus API** dependency, which is not available for 26.1.2: curio elytra glide through the vanilla
  `GLIDER` component plus a small mixin, and the cape is hidden through a NeoForge render state modifier.
- Any code, asset or data changes required by the above. Notable ones:
  - Wandering trader trades are data driven (`data/enigmaticlegacyplus/villager_trade`) instead of code.
  - Item model overrides are converted to 26.1.2 item model definitions (`assets/enigmaticlegacyplus/items`).
  - The screen darkening shader of the Annihilating Sword / Violence Scroll is replaced by a dark screen overlay,
    because 26.1.2 post effects can no longer take per-frame values.
  - Cursed/blessed/eldritch tooltip colors are tooltip sprites generated from the vanilla tooltip shapes.
  - The Infernal Shield's instant block and axe immunity are expressed through the `BLOCKS_ATTACKS` component.
  - Spellstone table recipes are synced to clients so JEI can show them.
  - The Antique Bag inventory uses NeoForge's transfer API (`ItemStacksResourceHandler`) instead of the removed-soon
    `ItemStackHandler`; bags saved in the old format are still read. Curios, JEI and screen calls deprecated for
    removal are replaced with their current equivalents.
  - Farmer's Delight's Nourishment effect, which the Forbidden Fruit blocks, is looked up by its registry id
    (`farmersdelight:nourishment`) once registries are filled, so there is no compile dependency on Farmer's Delight.
  - The Patchouli Spellstone page processor reads the Spellstone recipes that the server syncs to clients, and a
    missing recipe leaves the page empty instead of crashing the book.
  - The Annihilating Sword keeps an empty `ATTRIBUTE_MODIFIERS` component (its stats are computed per stack), so mods
    that read that component from every item, such as Better Combat, do not crash.
  - Curios 15 workarounds: worn curios stay equipped on login, and curio tooltips no longer crash a client that joins a
    dedicated server.
- Gameplay and translation changes made for this fork (marked "Fork change" in the code):
  - Eldritch Amulet: creatures the wearer strikes are slowed, fatigued and weakened for 3 seconds, instead of
    creatures under the wearer's gaze.
  - Ring of the Seven Curses: "For the Worthy" mode no longer pulls endermen towards the bearer when
    `minecraft:enderman` is in `neutralWhiteList`; only players track time with/without curses.
  - Curse/blessing checks only apply to players and are cached per player for the current tick.
  - Heart of the Earth stacks to 16; untainted hearts no longer keep a `taintable: false` component, so they stack
    with freshly crafted ones.
  - Spellcore stacks to 16. The Spellstone Table's core slot still holds one, and shift-clicking a stack moves
    only one into it; ending a Spellstone Sword resonance with a stack of Spellcores in the off hand uses one
    and puts the spellstone in the inventory.
  - Spellstone Sword: recharging an Angel's Blessing or Illusion Lantern resonance with another spellstone in the
    off hand no longer re-resonates with it and deletes the stored spellstone.
  - Wither: Nefarious Essence now drops from a LivingDropsEvent handler instead of a mixin, so it still drops
    with mods that cancel the Wither's own death loot, such as Wither Reincarnated.
  - Purified Necklace: its bonus to the Ring of Redemption now applies, and is not saved into the ring as the ring grows.
  - Scroll of Miracles: every full 100% of critical chance is a tier (three at most), and each tier adds the critical bonus
    once more. The chance stops at 300%. Bearers of the Ring of the Seven Curses no longer lose every full 100%.
  - Scroll of Miracles: the stated damage reduction always applies, and `/kill` and the void cannot be dodged.
  - Nature, Twisted and Purified Necklaces: adding experience keeps the stored heart, a finished necklace no longer takes
    experience, nothing is accepted while an effect choice is pending, the menu only opens from the main hand, the loot
    effect is limited to chests and no longer loses items or crashes on loot tables without an id, and the missing damage
    bonus against the Wither is added. A necklace that already lost its stored heart takes a heart again.
  - Cursed items purified by the Purified Ichor Sprite now work for a blessed player. The sprite no longer overwrites the
    item it holds or heals forever, and drops that item when it dies or loses its owner.
  - Totem of Crystal Sprite: no longer also spends a Flawless Forging Gem's save, and an empty Totem of Malice no longer
    blocks it.
  - Overgrowth no longer leaves an endless Vine Binding on its user, and drinking milk with Blooming no longer disconnects
    the player.
  - Ode to Living Beings checks the animal, not the player, for its exclusions.
  - Death crystals and Hearts of the Abyss stay visible after they are reloaded, and syncing who may see them can no longer
    disconnect a client.
  - Chests that give two one-time rewards give both.
  - Spellstone Huts: when the Spellstone Table is swapped for an enchanting table, its block entity is removed too, so
    new chunks no longer log "Trying to set block entity" warnings or "Failed to create block entity" errors for it.
  - Korean translation (`ko_kr.json`).
- The data generators (`auviotre.enigmatic.legacy.data`) are not ported and are excluded from the build; the
  generated data that was already committed is used as is.

Every individual change is recorded in the git history of the `26.1.2` branch
(`git log main..26.1.2`). The `main` branch tracks Auviotre's upstream 1.21.1 version unmodified.

## Compatibility

Compatibility with other mods that this fork adds or improves:

- [SEMI](https://github.com/Pandaismyname1/SEMI) (EMI): native plugin, see Modifications above.
- [Better Combat](https://modrinth.com/mod/better-combat): the Spellstone Sword and Annihilating Sword have weapon
  attributes, and the Annihilating Sword no longer crashes it.
- [Wither Reincarnated](https://modrinth.com/mod/wither-reincarnated): Nefarious Essence drops again when it is
  installed (it cancels the Wither's own death loot, which the essence drop used to hook into). The mod is only out
  for 1.21.1 so far; the same fix is on this branch.

## Status

**Work in progress.** The mod builds, and a dedicated server starts and generates a world without errors.
In-game testing (client and gameplay) is still ongoing.

- **Minecraft Version:** 26.1.2
- **NeoForge Version:** 26.1.2
- **Dependencies:** Curios API 15.0.0+26.1.2; Patchouli 26.1-94 (beta)

## License

This project is distributed under the **Enigmatic Legacy License, II Edition**, the license of the original work.
The full, unmodified license text is in [LICENSE.md](LICENSE.md).

In accordance with section IV.3 of that license:

- I do not own Enigmatic Legacy; its owner is [Aizistral](https://aizistral.com/).
- This project is a modified version, and its modifications are listed above.
- This project is open source. Its source may be viewed, redistributed and modified, and any project that copies,
  modifies, incorporates, depends on or extends it must be open source under the same terms.

---

*Original description:* This mod is designed to bring new magical-themed content to the game, mainly of utilitary
nature. New trinkets and powerful relics are restlessly waiting to contribute to your creational and/or destructional
purposes, whatever moral is standing behind them, if any at all...

# Enigmatic Legacy Plus — 1.21.1 Fork (Unofficial)

> **This is an unofficial, modified version. I do not own Enigmatic Legacy.**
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
| Modifications in this fork (branch `1.21.1-fork`) | [LukeNightstar](https://github.com/LukeNightstar) |

## Modifications

This branch **modifies** Auviotre's Enigmatic Legacy Plus (1.21.1-1.1.3). The modifications are (marked
"Fork change" in the code):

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
- Wither: Nefarious Essence now drops from a LivingDropsEvent handler instead of a mixin, so it still drops with
  mods that cancel the Wither's own death loot, such as Wither Reincarnated.
- Purified Necklace: its bonus to the Ring of Redemption now applies, and is not saved into the ring as the ring grows.
- Scroll of Miracles: every full 100% of critical chance is a tier (three at most), and each tier adds the critical bonus
  once more. The chance stops at 300%. Bearers of the Ring of the Seven Curses no longer lose every full 100%.
  With Immersive Damage Indicators installed, damage numbers show the tier (yellow, orange, red).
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
- Spellstone Huts: when the Spellstone Table is swapped for an enchanting table, its block entity is removed too, so new
  chunks no longer log "Trying to set block entity" warnings or "Failed to create block entity" errors for it.
- Flight items (Gift of the Heaven, Grace of the Creator, Revival Leaves, Heart of Creation, Spelltuner) also raise the
  client's `mayfly` ability flag while they grant flight, so client mods that read it see the player as able to fly.
  The server's abilities are unchanged.
- Korean translation (`ko_kr.json`), and the Eldritch Amulet tooltip updated in the other languages.
- A native [EMI](https://modrinth.com/mod/emi) plugin (`compat/emi`): Spellstone Crafting and Tainting categories,
  the Annihilating Sword recipe and recipe filling for the Spellstone Table, so these show in EMI without JEI.
- Missing model textures (Infernal Shield in hand, Dimensional Anchor, unknown item) and the Cosmic Cake subtitle key
  are fixed.
- The mod version carries a `-fork` suffix (`1.21.1-1.1.9-fork`) so the jar is not confused with the original. The
  number before it is this fork's own release number, kept above Auviotre's latest version (1.1.3). The suffix goes last so the version
  still sorts above earlier releases.

Every individual change is recorded in the git history of the `1.21.1-fork` branch
(`git log main..1.21.1-fork`). The `main` branch tracks Auviotre's upstream 1.21.1 version unmodified. A Minecraft
26.1.2 port with the same modifications lives on the `26.1.2` branch.

## Compatibility

Compatibility with other mods that this fork adds or improves:

- [EMI](https://modrinth.com/mod/emi): native plugin, see Modifications above.
- [Immersive Damage Indicators](https://modrinth.com/mod/immersive-damage-indicators): critical hits color the damage
  numbers, see Modifications above.
- [Better Combat](https://modrinth.com/mod/better-combat): the Spellstone Sword and Annihilating Sword have weapon
  attributes.
- Punchy! Moves: the creative flight animation plays while flying with a flight item (see Modifications above). The
  same goes for any client mod that reads the `mayfly` ability flag.
- [Wither Reincarnated](https://modrinth.com/mod/wither-reincarnated): Nefarious Essence drops again when it is
  installed (it cancels the Wither's own death loot, which the essence drop used to hook into).

## Requirements

- **Minecraft Version:** 1.21.1
- **NeoForge Version:** 21.1.1 or later
- **Dependencies:** Curios API 1.21.1-9.5.1 or later; Patchouli 1.21.1-93 or later; Caelus API 1.21.1-7.0.1 or later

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

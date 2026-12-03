# Abyssal Juggernaut — final validation plan

This checklist is intended for a disposable Minecraft 1.21.11 test world. Do not test terrain destruction on a production SMP or a valuable world backup.

## Build gate

1. Install JDK 21 and a Gradle version supported by Fabric Loom 1.19.7.
2. Run `python3 tools/verify_project.py` from the project root.
3. Run `gradle build`.
4. Confirm `build/libs/abyssal-juggernaut-1.0.3.jar` exists and inspect the remapped JAR for `fabric.mod.json`, the mixin config, item model, texture and language file.
5. Start a dedicated Minecraft 1.21.11 server with Fabric Loader 0.20.1 and the matching Fabric API. Confirm startup has no missing mixin targets, injection failures or client-class loading errors.

## Single-player / operator checks

- Run `/juggernaut spawn`; verify exactly one Heart appears.
- Run `/juggernaut spawn` again; verify it refuses to create another.
- Run `/juggernaut spawn <player>` on a second test account; verify the same one-time guard.
- Restart the server with the Heart in a player inventory, on the ground, and in an unloaded chunk. Verify the item remains unique and the spawn command does not mint another.
- Try Q-drop, creative drop, container slot insertion, hopper insertion, hopper extraction, hopper pickup, Ender Chest insertion and shulker insertion.
- Hold the Heart with Elytra equipped and while already gliding; verify gliding is stopped and cannot restart.
- Try using an Ender Pearl while holding the Heart.
- Wear four armor pieces, receive knockback and suffocation damage, then remove one armor piece and repeat. Verify the 0.60 additive knockback-resistance modifier is removed immediately on the next player tick.
- Sprint into each supported fragile block type. Verify it breaks without drops, protected blocks remain intact, and the player does not lose sprint momentum.

## Weapon checks

- Fire a loaded crossbow with arrows and with fireworks. Verify the vanilla projectile plus the two angled scatter projectiles spawn and all three carry the explosive impact tag.
- Test vanilla Multishot; verify the extra scatter pair is added once per discharge rather than once per Multishot lane.
- Impact blocks and entities at the center and edge of the 7.5-block blast. Verify damage falloff, knockback, block cap, no drops, and protection checks.
- Hit an entity with the mace and land a mace fall from below and above four blocks. Verify one shockwave per qualifying action and no repeated trigger from uncharged clicks.
- Have a second player block with a shield and receive a fully charged axe hit. Verify shield durability loss, shield cooldown, follow-through damage and knockback. Repeat with the shield lowered and with an uncharged attack; the special should not trigger.

## Ability checks (two or more players)

- Press R without the Heart, while dead, while spectating, during another cast, and during cooldown. The server must reject each invalid request.
- Press R with the Heart. Verify the 15-tick telegraph, 25-block by 5-block by 4-block trench, 12 damage, upward launch and 100-tick shield cooldown.
- Verify the Fissure skips bedrock, obsidian, fluids, block entities, protected positions and unbreakable blocks; verify the debris/fire caps.
- Press G with the Heart. Verify the 30-tick charge, one-block controlled lift, 14-block pull, unique-player counting and 8-block sphere detonation.
- Verify Nova damage is `min(24, 8 + 2.5 × unique pulled players)`, with outward 2.2 horizontal velocity and 0.8 upward velocity.
- Cancel Nova by dying, losing the Heart, disconnecting, or changing dimensions. Verify the previous no-gravity state is restored in every case.
- Spam ability packets from a modified client. Verify server-side rate limiting, cooldown validation and Heart validation still hold.

## Pass-the-Crown checks

- Kill the Juggernaut with a direct player attack. Verify the Heart is absent from ordinary death drops and reaches the killer.
- Repeat with an arrow, trident or other player-owned projectile. Verify the responsible player receives the Heart.
- Repeat with a full killer inventory. Verify the protected Heart item spawns at the killer's feet.
- Verify Resistance III and Absorption II last 100 ticks, the broadcast is sent once, and every online player hears the Warden roar.
- Kill the Juggernaut with lava, fall damage, a mob, and self-damage. Verify the Heart appears at the death position and the announcement includes coordinates and dimension.
- Restart after an environmental death with the Heart item entity saved in the world. Verify the artifact remains unique and recoverable.

## What the offline verifier does not prove

`tools/verify_project.py` validates JSON, entrypoint paths, mixin class registration, common/client source separation, required module presence, build target strings, texture presence and ability key identifiers. It does **not** compile Java, validate Mixin injection points against a running game, simulate damage, or prove dedicated-server behavior. Those require the Gradle build and the in-game checks above.

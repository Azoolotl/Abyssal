# Abyssal Juggernaut

Fabric mod target: Minecraft 1.21.11, Fabric Loader 0.20.1, Yarn mappings, Java 21.

## Implemented so far

### Artifact foundation
- Registers the unique, epic, fireproof, glinting `heart_of_the_abyss` item.
- Assigns a world-persistent identity token to the legitimate Heart stack.
- Rejects untagged `/give` copies and duplicate tagged stacks during server reconciliation.
- Blocks normal menu insertion into container slots, hopper insertion, hopper extraction from inventories, hopper pickup of item entities, and manual player drops.
- Protects dropped Heart item entities from ordinary damage and despawning, rescues them from below the world's bottom Y, and emits portal/sculk particles.
- Uses separate common and client source sets so client-only classes are not loaded by a dedicated server.

### Admin command
- Adds OP-level-2 `/juggernaut spawn` to summon the artifact at the command source.
- Adds `/juggernaut spawn <player>` to give the artifact to an online player, or safely spawn it at their feet when inventory space is unavailable.
- A persistent world flag records that the artifact has been spawned, preventing a second Heart from being created while the original is in an unloaded chunk or an offline player's inventory. Existing canonical copies from an earlier build are also detected in loaded inventories, menus/cursors and item entities.

### Holder curse and Siege Plating
- Canonical Heart holders emit a subtle `SOUL_FIRE_FLAME` / `SCULK_SOUL` aura.
- Heart holders cannot start or maintain Elytra gliding.
- Heart holders cannot use Ender Pearls; the action is rejected on both logical sides and revalidated server-side.
- A holder wearing four armor pieces receives +0.60 additive knockback resistance and immunity to `IN_WALL` suffocation damage.
- While sprinting in a full armor set, the Juggernaut breaks fragile blocks intersecting a short forward collision sweep (glass, panes, leaves, wooden doors, fences, gates, cobwebs and torches). It respects the player's `canModifyAt` permission check, skips block entities, produces no drops, and caps the number of blocks broken per pass.

## Build and verification

Use JDK 21 and Gradle compatible with Fabric Loom 1.19.7. Run:

```sh
gradle build
```

The remapped mod JAR will be in `build/libs/`. This source archive has not yet had a Gradle build run in the current environment because no Gradle installation or wrapper is present; run the command above before treating it as a tested JAR.


### Juggernaut weapon empowerment
- The uploaded Heart texture is installed at `assets/abyssal_juggernaut/textures/item/heart_of_the_abyss.png` and the generated item model points to it.
- Heart carriers fire a two-projectile, ±10° crossbow scatter pair in addition to the vanilla shot (vanilla Multishot is retained). Scatter projectiles retain arrow data / firework payload and are tagged as crossbow-fired.
- Juggernaut crossbow arrows and rockets detonate on impact in a 7.5-block radius, dealing 9–28 explosion damage with heavy knockback. The vanilla projectile plus a ±10° scatter pair are explosive; up to 96 whitelisted soft blocks are removed without drops, while block entities and protected positions are skipped.
- Mace hits create a 9-block radius shockwave (up to 17 damage); mace landings from 4+ blocks create a 10.5-block ground slam (up to 22 damage). Both launch nearby entities and can remove a capped number of explicitly listed stone/brick blocks without drops.
- A fully charged axe hit against a player actively blocking with a shield breaks the guard before the vanilla hit resolves, adds 12 shield durability damage, disables shield use for 5 seconds, deals 6 follow-through damage, and triggers a 5.5-block knockback burst.
- The Mace and Axe passives require a charged attack to prevent rapid-click spam from repeatedly triggering their special effects.
- All combat effects run on the logical server and require the canonical Heart.

### Active abilities and networking
- Registers a compact C2S `CustomPayload` carrying only an ability ID. The server validates the sender's canonical Heart, alive/spectator state, active cast, request rate, and cooldown before accepting it.
- Adds client keybinds: `R` for Cataclysmic Fissure and `G` for Abyssal Nova. The controls are remappable in Minecraft's Controls screen.
- Persists cooldown end-times in overworld `PersistentState`: Fissure 18 seconds, Nova 25 seconds. Action-bar countdowns update once per second and announce when each ability is ready.
- `TectonicSlam` implements Cataclysmic Fissure: 15-tick (0.75-second) horizontal telegraph, 25-block by 5-block by 4-block trench, up to 12 launched falling-block debris pieces, up to 10 fire placements, and a 12-damage sonic-boom hit with upward launch and a 5-second shield cooldown.
- `OverdriveSurge` implements Abyssal Nova: 30-tick gravity-warp charge, 14-block pull radius, unique pulled-player counting, 8-block sphere terrain destruction, surface fire, outward launch, and sonic-boom damage of `min(24, 8 + 2.5 * pulledPlayerCount)`.
- Destruction skips bedrock, obsidian, block entities/containers, fluids, unbreakable blocks, out-of-height positions, and positions the caster is not permitted to modify. Block removal creates no item drops.
- Temporary no-gravity state is restored on ability completion, cancellation, dimension change, death/Heart loss, and disconnect. Packet requests are rate-limited server-side; clients never submit damage, direction, target, or cooldown values.

## Next milestone

- Dedicated-server compilation, in-game death-flow validation, and multiplayer balance testing.

## Known operational note

The artifact integrity sweep reconciles loaded player inventories, active container screens, cursor stacks, and loaded item entities. The persistent spawn flag prevents `/juggernaut spawn` from duplicating a Heart merely because its holder or item entity is temporarily unloaded. Vanilla inventory protections prevent ordinary insertion into closed containers; a malicious plugin or mod that directly mutates an unloaded or unopened inventory can still require an integration hook. If another mod deliberately deletes the canonical item, this build does not silently mint a replacement; that requires an explicit administrative recovery/reset policy.

### Pass-the-Crown death transfer
- Hooks the confirmed `ServerPlayerEntity.onDeath(DamageSource)` override at method entry and removes Heart stacks before vanilla death inventory drops are generated. It checks the player's inventory, open container slots, and cursor. Only the world-token-matching canonical Heart is retained for transfer; fake/duplicate Heart stacks are discarded.
- Uses Fabric `ServerLivingEntityEvents.AFTER_DEATH` for the authoritative handoff after death.
- When another `ServerPlayerEntity` is responsible for the fatal damage (including a player-owned projectile, represented by `DamageSource.getAttacker()`), the canonical Heart is inserted into that player's inventory, or spawned as an invulnerable, never-despawning item at their feet if the inventory is full. If the preferred dimension refuses the item spawn, a final recovery attempt is made at the Overworld spawn and the actual recovery location is announced.
- The new Juggernaut receives Resistance III and Absorption II for 100 ticks (5 seconds).
- Broadcasts `[JUGGERNAUT] <Player> has claimed the Heart of the Abyss!` to everyone online and sends a Warden roar sound packet to each online player.
- If the death is caused by environmental damage, a mob, or self-damage, the protected Heart is spawned at the death position and the server receives its exact block coordinates and dimension identifier. A fallback recovery location is announced if the original dimension refuses the spawn.
- Keeps the existing OP-level-2 `/juggernaut spawn` and `/juggernaut spawn <player>` administration commands intact.

## Latest milestone verification
- JSON parsing, configured mixin references, initializer references, and archive integrity are checked for this Part 6 package.
- The death hook target was checked against Yarn 1.21.11+build.6: `ServerPlayerEntity` declares a public `onDeath(DamageSource)` override. The Fabric `AFTER_DEATH` callback and the required status-effect/sound-packet constructors were also checked against the target API documentation.
- The source has not had a full Loom/Gradle compilation or in-game multiplayer test in this environment. Use JDK 21 and run `gradle build` before installing it on a live SMP.


## Part 7 — QA and release preparation
- Adds `tools/verify_project.py`, an offline structural verifier for JSON resources, main/client entrypoints, mixin registration, client-only references in common code, required gameplay modules, target versions, Heart texture, and R/G ability identifiers.
- Adds `TESTING.md` with a dedicated-server build gate and reproducible test matrices for artifact uniqueness, container exploits, armor, weapon passives, abilities, death transfer, disconnects and multiplayer packet validation.
- Bumps project version to `1.0.3`.
- Offline verification: 35 checks passed. This is not a Gradle compilation or an in-game test.

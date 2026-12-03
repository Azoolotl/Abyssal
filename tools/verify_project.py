#!/usr/bin/env python3
"""Offline structural checks for Abyssal Juggernaut (does not replace Gradle/game tests)."""
from __future__ import annotations
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
JAVA = ROOT / "src/main/java"
CLIENT = ROOT / "src/client/java"
errors: list[str] = []
checks: list[str] = []

def check(condition: bool, message: str) -> None:
    (checks if condition else errors).append(message)

# Parse every JSON resource.
json_files = sorted(RES.rglob("*.json"))
for path in json_files:
    try:
        json.loads(path.read_text(encoding="utf-8"))
    except Exception as exc:
        errors.append(f"Invalid JSON {path.relative_to(ROOT)}: {exc}")
    else:
        checks.append(f"JSON valid: {path.relative_to(ROOT)}")

mod = json.loads((RES / "fabric.mod.json").read_text(encoding="utf-8"))
mixins = json.loads((RES / "abyssal_juggernaut.mixins.json").read_text(encoding="utf-8"))

# Entrypoints must resolve to source files.
for entrypoint_group in ("main", "client"):
    for class_name in mod.get("entrypoints", {}).get(entrypoint_group, []):
        rel = Path(*class_name.split(".")) .with_suffix(".java")
        source_root = JAVA if entrypoint_group == "main" else CLIENT
        check((source_root / rel).is_file(), f"{entrypoint_group} entrypoint exists: {class_name}")

# Every configured mixin must exist, and every source mixin should be registered.
configured = set(mixins.get("mixins", []))
package = mixins.get("package", "")
package_path = Path(*package.split("."))
source_mixins = {p.stem for p in (JAVA / package_path).glob("*.java")}
for name in sorted(configured):
    check(name in source_mixins, f"Configured mixin exists: {name}")
for name in sorted(source_mixins - configured):
    errors.append(f"Mixin source is not registered: {name}")

# Client-only references must not leak into common source.
client_only = ("net.minecraft.client.", "net.fabricmc.fabric.api.client.")
for path in JAVA.rglob("*.java"):
    source = path.read_text(encoding="utf-8")
    for token in client_only:
        if token in source:
            errors.append(f"Client-only reference in common source: {path.relative_to(ROOT)} ({token})")

# Required gameplay anchors: these are structural assertions, not runtime proof.
anchors = {
    "artifact item": JAVA / "com/azoolotl/abyssal/item/HeartOfTheAbyssItem.java",
    "persistent Heart state": JAVA / "com/azoolotl/abyssal/util/HeartState.java",
    "Heart reconciliation": JAVA / "com/azoolotl/abyssal/util/HeartIntegrity.java",
    "admin command": JAVA / "com/azoolotl/abyssal/command/JuggernautCommands.java",
    "weapon passives": JAVA / "com/azoolotl/abyssal/combat/JuggernautWeaponEffects.java",
    "Fissure": JAVA / "com/azoolotl/abyssal/ability/TectonicSlam.java",
    "Nova": JAVA / "com/azoolotl/abyssal/ability/OverdriveSurge.java",
    "ability networking": JAVA / "com/azoolotl/abyssal/network/AbilityNetworking.java",
    "death transfer": JAVA / "com/azoolotl/abyssal/event/DeathTransferManager.java",
}
for label, path in anchors.items():
    check(path.is_file(), f"Gameplay module exists: {label}")

# Verify key settings and custom texture presence.
props = (ROOT / "gradle.properties").read_text(encoding="utf-8")
for token in ("minecraft_version=1.21.11", "loader_version=0.20.1", "yarn_mappings=1.21.11+build.6"):
    check(token in props, f"Build target contains {token}")
texture = RES / "assets/abyssal_juggernaut/textures/item/heart_of_the_abyss.png"
check(texture.is_file() and texture.stat().st_size > 1000, "Custom Heart texture exists")

# Ensure the two ability IDs and keybindings are represented in source.
network = (JAVA / "com/azoolotl/abyssal/network/AbilityRequestPayload.java").read_text(encoding="utf-8")
client_sources = "\n".join(p.read_text(encoding="utf-8") for p in CLIENT.rglob("*.java"))
check("CATACLYSMIC_FISSURE" in network and "ABYSSAL_NOVA" in network, "Both ability payload IDs exist")
check("GLFW_KEY_R" in client_sources and "GLFW_KEY_G" in client_sources, "R and G keybindings exist")

print(f"Abyssal Juggernaut offline verification: {len(checks)} passed, {len(errors)} failed")
for item in checks:
    print(f"[PASS] {item}")
for item in errors:
    print(f"[FAIL] {item}")
print("NOTE: This checks project structure and metadata only; it does not compile Java or launch Minecraft.")
sys.exit(1 if errors else 0)

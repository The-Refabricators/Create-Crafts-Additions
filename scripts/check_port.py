"""Verify the addon resources that Fabric sees, including generated data."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PACKS = [ROOT / f"src/{name}/resources" for name in ("main", "generated")]
BLOCKS = set("""
electric_motor electric_pump servo_motor alternator rolling_mill creative_energy
connector small_light_connector large_connector redstone_relay chocolate_cake
honey_cake barbed_wire tesla_coil modular_accumulator liquid_blaze_burner
portable_energy_interface biomass_pellet_block electrum_block digital_adapter
""".split())


def check_metadata():
    mod = PACKS[0] / "fabric.mod.json"
    assert mod.is_file(), "No Fabric entrypoints"
    meta = json.loads(mod.read_text())
    assert meta["id"] == "createaddition"
    assert {"main", "client"} <= meta["entrypoints"].keys()
    assert {"jei_mod_plugin", "emi"} <= meta["entrypoints"].keys()
    assert {"create", "fabric-api", "graft"} <= meta["depends"].keys()
    assert not ({"industrialforegoing", "jei", "emi", "computercraft"} & meta["depends"].keys())
    states = {p.stem for pack in PACKS for p in (pack / "assets/createaddition/blockstates").glob("*.json")}
    assert not BLOCKS - states, f"Missing blockstates: {BLOCKS - states}"
    print(f"Fabric metadata and {len(BLOCKS)} blockstates OK")


if __name__ == "__main__":
    check_metadata()

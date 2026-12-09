"""Convert the 1.12.2 language files to Minecraft JSON language files."""

import argparse
import json
from pathlib import Path


def convert(source: Path, destination: Path) -> None:
    entries = {}
    for number, line in enumerate(source.read_text(encoding="utf-8-sig").splitlines(), 1):
        if not line.strip() or line.lstrip().startswith("#"):
            continue
        key, separator, value = line.partition("=")
        key = key.strip()
        if key.startswith("item."):
            key = key.removesuffix(".name")
        if not separator or not key or key in entries:
            raise ValueError(f"{source}:{number}: invalid or duplicate language key {key!r}")
        entries[key] = value.replace("%d", "%s")
    destination.write_text(json.dumps(entries, indent=2, ensure_ascii=False, sort_keys=True) + "\n",
                           encoding="utf-8", newline="\n")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("destination", type=Path)
    args = parser.parse_args()
    files = sorted(args.source.glob("*.lang"))
    if not files:
        parser.error(f"No .lang files in {args.source}")
    args.destination.mkdir(parents=True, exist_ok=True)
    for file in files:
        convert(file, args.destination / file.with_suffix(".json").name)

#!/usr/bin/env python3
"""Download kaikki.org JSONL dumps."""

import argparse
import subprocess
import sys
from pathlib import Path

from config import DUMPS, DUMP_URL, DATA_DIR


def download(lang_name: str, dest: Path, force: bool = False) -> None:
    url = DUMP_URL.format(lang=lang_name)

    if dest.exists() and not force:
        size_mb = dest.stat().st_size / 1_000_000
        print(f"  SKIP {dest.name} ({size_mb:.0f} MB already present)")
        return

    tmp = dest.with_suffix(".tmp")
    print(f"  GET  {url}")

    # curl: resume (-C -), retry up to 10 times (--retry), progress bar
    cmd = [
        "curl", "-L", "-C", "-",
        "--retry", "10", "--retry-delay", "5",
        "--speed-limit", "1", "--speed-time", "30",  # fail if < 1 B/s for 30 s
        "-o", str(tmp), url,
    ]
    result = subprocess.run(cmd)
    if result.returncode != 0:
        print(f"  FAIL curl exit {result.returncode}", file=sys.stderr)
        sys.exit(result.returncode)

    tmp.rename(dest)
    print(f"  OK   {dest.name}  ({dest.stat().st_size / 1_000_000:.0f} MB)")


def main() -> None:
    parser = argparse.ArgumentParser(description="Download kaikki.org JSONL dumps")
    parser.add_argument("--langs", nargs="*", help="Language names to download (default: all)")
    parser.add_argument("--force", action="store_true", help="Re-download existing files")
    args = parser.parse_args()


    data_dir = Path(DATA_DIR)
    data_dir.mkdir(parents=True, exist_ok=True)

    wanted = set(args.langs) if args.langs else {lang for _, lang in DUMPS}

    for code, lang_name in DUMPS:
        if lang_name not in wanted:
            continue
        dest = data_dir / f"kaikki.org-dictionary-{lang_name}.jsonl"
        print(f"\n[{code}] {lang_name}")
        download(lang_name, dest, force=args.force)


if __name__ == "__main__":
    main()

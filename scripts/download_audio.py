#!/usr/bin/env python3
"""
Fetch audio files from Wikimedia Commons for entries in the audio_file table.

Uses the standard MD5-based URL pattern:
  https://upload.wikimedia.org/wikipedia/commons/{md5[0]}/{md5[0:2]}/{filename}

Usage:
    python download_audio.py [--limit N] [--lang-hint HINT]
"""

import argparse
import hashlib
import os
import re
import sys
from pathlib import Path

import psycopg2
import requests
from tqdm import tqdm

from config import DB_CONFIG, AUDIO_DIR

COMMONS_BASE = "https://upload.wikimedia.org/wikipedia/commons"


def commons_url(filename: str) -> str:
    """Compute the Wikimedia Commons URL for a given filename."""
    # Normalize: spaces → underscores, then MD5
    normalized = filename.replace(" ", "_")
    # Capitalize first letter (MediaWiki convention)
    normalized = normalized[0].upper() + normalized[1:] if normalized else normalized
    md5 = hashlib.md5(normalized.encode("utf-8")).hexdigest()
    return f"{COMMONS_BASE}/{md5[0]}/{md5[0:2]}/{normalized}"


def download_file(url: str, dest: Path) -> bool:
    try:
        with requests.get(url, stream=True, timeout=30) as r:
            if r.status_code == 404:
                return False
            r.raise_for_status()
            dest.parent.mkdir(parents=True, exist_ok=True)
            tmp = dest.with_suffix(dest.suffix + ".tmp")
            with open(tmp, "wb") as f:
                for chunk in r.iter_content(chunk_size=64 * 1024):
                    f.write(chunk)
            tmp.rename(dest)
            return True
    except requests.RequestException:
        return False


def main() -> None:
    parser = argparse.ArgumentParser(description="Download audio files from Wikimedia Commons")
    parser.add_argument("--limit",     type=int, default=0, help="Max files to download (0=all)")
    parser.add_argument("--lang-hint", help="Filter by lang_hint prefix (e.g. 'is', 'en')")
    parser.add_argument("--update-url-only", action="store_true",
                        help="Only update commons_url, do not download files")
    args = parser.parse_args()

    audio_dir = Path(AUDIO_DIR)
    audio_dir.mkdir(parents=True, exist_ok=True)

    conn = psycopg2.connect(**DB_CONFIG)
    cur = conn.cursor()

    query = "SELECT id, filename FROM audio_file WHERE local_path IS NULL"
    params = []
    if args.lang_hint:
        query += " AND lang_hint = %s"
        params.append(args.lang_hint)
    if args.limit:
        query += " LIMIT %s"
        params.append(args.limit)

    cur.execute(query, params)
    rows = cur.fetchall()

    print(f"Files to process: {len(rows)}")

    ok = 0
    fail = 0

    for row_id, filename in tqdm(rows, desc="audio", unit="file"):
        url  = commons_url(filename)
        dest = audio_dir / filename

        # Always update the commons_url
        cur.execute("UPDATE audio_file SET commons_url = %s WHERE id = %s", (url, row_id))

        if args.update_url_only:
            ok += 1
            continue

        if dest.exists():
            cur.execute("UPDATE audio_file SET local_path = %s WHERE id = %s",
                        (str(dest), row_id))
            ok += 1
            continue

        if download_file(url, dest):
            cur.execute("UPDATE audio_file SET local_path = %s WHERE id = %s",
                        (str(dest), row_id))
            ok += 1
        else:
            fail += 1

        if (ok + fail) % 100 == 0:
            conn.commit()

    conn.commit()
    cur.close()
    conn.close()

    print(f"\nDone. OK: {ok}, Failed/Not found: {fail}")


if __name__ == "__main__":
    main()

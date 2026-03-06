#!/usr/bin/env python3
"""
Parse a kaikki.org JSONL dictionary dump into PostgreSQL.

Usage:
    python parse_dump.py --dump ../data/kaikki.org-dictionary-Icelandic.jsonl --lang is
    python parse_dump.py --dump ../data/kaikki.org-dictionary-French.jsonl    --lang fr
    python parse_dump.py --dump ../data/kaikki.org-dictionary-Swedish.jsonl   --lang sv
"""

import argparse
import json
import sys
from pathlib import Path

import psycopg2
import psycopg2.extras
from tqdm import tqdm

from config import DB_CONFIG, TARGET_LANGS

# POS tags that are pure inflected forms with no standalone meaning — skip them
SKIP_POS = {"character"}


def is_form_of(sense: dict) -> bool:
    """True if this sense only describes an inflected form of another word."""
    return "form_of" in sense or "alt_of" in sense


def extract_ipa(sounds: list) -> str | None:
    for s in sounds:
        if "ipa" in s:
            return s["ipa"]
    return None


def extract_audio(sounds: list) -> list[str]:
    return [s["audio"] for s in sounds if "audio" in s]


def extract_definitions(senses: list) -> list[dict]:
    defs = []
    sense_num = 0
    for sense in senses:
        glosses = sense.get("glosses", [])
        if not glosses:
            continue
        if is_form_of(sense):
            continue
        sense_num += 1
        # kaikki nests glosses from general → specific; last is most precise
        gloss = glosses[-1].strip()
        if not gloss:
            continue
        example = None
        for ex in sense.get("examples", []):
            if ex.get("type") == "example" and ex.get("text"):
                example = ex["text"].strip()
                break
        defs.append({"sense_num": str(sense_num), "gloss": gloss, "example": example})
    return defs


def extract_translations(entry: dict, defs: list[dict]) -> list[dict]:
    """
    Use kaikki's translations[] array when present (common for French/Swedish).
    Fall back to the English glosses themselves as →en translations.
    """
    trans = []
    seen = set()  # (dest_lang, word) dedup

    for t in entry.get("translations", []):
        dest_lang = t.get("lang_code", "")
        word      = (t.get("word") or "").strip()
        if not dest_lang or not word or dest_lang not in TARGET_LANGS:
            continue
        key = (dest_lang, word.lower())
        if key in seen:
            continue
        seen.add(key)
        sense_raw = (t.get("sense") or "")[:16] or None
        trans.append({
            "dest_lang": dest_lang,
            "word":      word[:512],
            "romanized": (t.get("roman") or "")[:512] or None,
            "sense_ref": sense_raw,
        })

    # Always add English glosses as →en translations (kaikki glosses are in English)
    for d in defs:
        key = ("en", d["gloss"].lower())
        if key not in seen:
            seen.add(key)
            trans.append({
                "dest_lang": "en",
                "word":      d["gloss"][:512],
                "romanized": None,
                "sense_ref": d["sense_num"],
            })

    return trans


# ---------------------------------------------------------------------------
# DB helpers
# ---------------------------------------------------------------------------

def get_connection():
    return psycopg2.connect(**DB_CONFIG)


def upsert_entry(cur, lemma, src_lang, pos, ipa, etymology, dump_src) -> int | None:
    cur.execute("""
        INSERT INTO entry (lemma, src_lang, pos, ipa, etymology, dump_src)
        VALUES (%s, %s, %s, %s, %s, %s)
        ON CONFLICT (lower(lemma), src_lang, COALESCE(pos, ''), dump_src)
        DO UPDATE SET
            pos       = COALESCE(EXCLUDED.pos,       entry.pos),
            ipa       = COALESCE(EXCLUDED.ipa,       entry.ipa),
            etymology = COALESCE(EXCLUDED.etymology, entry.etymology)
        RETURNING id
    """, (lemma[:512], src_lang, pos, ipa, etymology, dump_src))
    row = cur.fetchone()
    return row[0] if row else None


def insert_definitions(cur, entry_id, defs):
    if not defs:
        return
    cur.execute("DELETE FROM definition WHERE entry_id = %s", (entry_id,))
    psycopg2.extras.execute_values(cur, """
        INSERT INTO definition (entry_id, sense_num, gloss, example) VALUES %s
    """, [(entry_id, d["sense_num"], d["gloss"][:4096], d["example"]) for d in defs])


def insert_translations(cur, entry_id, trans):
    if not trans:
        return
    cur.execute("DELETE FROM translation WHERE entry_id = %s", (entry_id,))
    psycopg2.extras.execute_values(cur, """
        INSERT INTO translation (entry_id, dest_lang, word, romanized, sense_ref) VALUES %s
    """, [(entry_id, t["dest_lang"], t["word"], t["romanized"], t["sense_ref"])
          for t in trans])


def insert_audio(cur, entry_id, filenames):
    if not filenames:
        return
    cur.execute("DELETE FROM audio_file WHERE entry_id = %s", (entry_id,))
    import re
    rows = []
    for fname in filenames:
        m = re.match(r'^([A-Z][a-z]?)-', fname)
        lang_hint = m.group(1).lower() if m else None
        rows.append((entry_id, fname[:512], lang_hint))
    psycopg2.extras.execute_values(cur, """
        INSERT INTO audio_file (entry_id, filename, lang_hint) VALUES %s
    """, rows)


# ---------------------------------------------------------------------------
# Main
# ---------------------------------------------------------------------------

def parse_dump(dump_path: str, src_lang: str, limit: int = 0) -> None:
    dump_src = f"kaikki-{src_lang}"
    conn = get_connection()
    conn.autocommit = False
    cur  = conn.cursor()

    print(f"Parsing {dump_path}  (lang={src_lang}, dump_src={dump_src})")

    written = skipped = 0
    batch   = 500

    try:
        with open(dump_path, "rt", encoding="utf-8") as f:
            for i, line in enumerate(tqdm(f, desc="entries", unit="ln")):
                if limit and i >= limit:
                    break
                line = line.strip()
                if not line:
                    continue
                try:
                    entry = json.loads(line)
                except json.JSONDecodeError:
                    continue

                # Skip entries from wrong language (shouldn't happen but be safe)
                if entry.get("lang_code") != src_lang:
                    continue

                pos = entry.get("pos")
                if pos in SKIP_POS:
                    skipped += 1
                    continue

                senses = entry.get("senses", [])
                defs   = extract_definitions(senses)
                if not defs:
                    skipped += 1
                    continue

                lemma     = entry.get("word", "").strip()
                ipa       = extract_ipa(entry.get("sounds", []))
                audio     = extract_audio(entry.get("sounds", []))
                etymology = (entry.get("etymology_text") or "")[:2000] or None
                trans     = extract_translations(entry, defs)

                entry_id = upsert_entry(cur, lemma, src_lang, pos, ipa, etymology, dump_src)
                if entry_id is None:
                    skipped += 1
                    continue

                insert_definitions(cur, entry_id, defs)
                insert_translations(cur, entry_id, trans)
                insert_audio(cur, entry_id, audio)

                written += 1
                if written % batch == 0:
                    conn.commit()

        conn.commit()
        print(f"\nDone. Written: {written:,}  Skipped: {skipped:,}")

    except Exception as e:
        conn.rollback()
        print(f"\nError: {e}", file=sys.stderr)
        raise
    finally:
        cur.close()
        conn.close()


def main():
    p = argparse.ArgumentParser(description="Parse kaikki.org JSONL into PostgreSQL")
    p.add_argument("--dump",  required=True, help="Path to .jsonl file")
    p.add_argument("--lang",  required=True, help="Source language code: is / fr / sv")
    p.add_argument("--limit", type=int, default=0, help="Stop after N lines (0=all)")
    args = p.parse_args()

    if not Path(args.dump).exists():
        print(f"File not found: {args.dump}", file=sys.stderr)
        sys.exit(1)

    parse_dump(args.dump, args.lang, limit=args.limit)


if __name__ == "__main__":
    main()

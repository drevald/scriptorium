import os
from pathlib import Path
from dotenv import load_dotenv

_ROOT = Path(__file__).parent.parent
load_dotenv(_ROOT / ".env")

# Kaikki.org machine-readable Wiktionary dumps (JSONL, from enwiktionary)
# Each entry is a word of that language with English glosses + translation tables
DUMPS = [
    ("is", "Icelandic"),
    ("fr", "French"),
    ("sv", "Swedish"),
    ("pl", "Polish"),
    ("de", "German"),
    ("da", "Danish"),
    ("es", "Spanish"),
]

DUMP_URL = "https://kaikki.org/dictionary/{lang}/kaikki.org-dictionary-{lang}.jsonl"
DATA_DIR = str(_ROOT / "data")

# Languages we care about for definitions and translations
TARGET_LANGS = {"en", "de", "fr", "es", "sv", "da", "pl", "ru", "is"}

DB_CONFIG = {
    "host":     os.getenv("DATABASE_HOST", "localhost"),
    "port":     int(os.getenv("DATABASE_PORT", "5436")),
    "dbname":   os.getenv("DATABASE_NAME", "scriptorium"),
    "user":     os.getenv("DATABASE_USER", "scriptorium"),
    "password": os.getenv("DATABASE_PASSWORD", "scriptorium"),
}

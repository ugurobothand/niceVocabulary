#!/usr/bin/env python3
import re
import sqlite3
import subprocess
import sys
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
PDF = ROOT / "JLPT_N1_Core_Adverbs_300_Master.pdf"
OUTPUT = ROOT / "jlpt_n1_core_adverbs_300.db"
ROOM_IDENTITY_HASH = "715ee0f744dd748ed0bb50c09fb4f99b"


def extract_pdf_text() -> str:
    try:
        result = subprocess.run(
            ["pdftotext", "-layout", str(PDF), "-"],
            check=True,
            capture_output=True,
            text=True,
        )
    except FileNotFoundError:
        sys.exit("pdftotext is required. Install poppler, then run this script again.")
    return result.stdout


def split_columns(text: str) -> list[str]:
    return [part.strip() for part in re.split(r"\s{2,}", text.strip()) if part.strip()]


def is_noise(line: str) -> bool:
    stripped = line.strip()
    return (
        not stripped
        or stripped.startswith("No.")
        or stripped == "Translation)"
        or stripped.startswith("JLPT N1")
    )


def parse_entries(text: str) -> list[tuple[int, str, str]]:
    entries: list[dict[str, object]] = []
    current: dict[str, object] | None = None

    for raw_line in text.splitlines():
        line = raw_line.rstrip("\n")
        match = re.match(r"^\s*(\d{1,3})\s+(.+)$", line)

        if match:
            if current:
                entries.append(current)

            number = int(match.group(1))
            columns = split_columns(match.group(2))
            if len(columns) < 2:
                raise ValueError(f"Could not parse entry {number}: {line!r}")

            current = {
                "number": number,
                "word": columns[0],
                "definition": [columns[1]],
                "english": columns[2:] if len(columns) > 2 else [],
                "example": [],
            }
            continue

        if current is None or is_noise(line):
            continue

        stripped = line.strip()
        indent = len(line) - len(line.lstrip())

        if "│" in line:
            after_bar = line.split("│", 1)[1]
            columns = split_columns(after_bar)
            if columns:
                current["example"].append(columns[0])
                current["english"].extend(columns[1:])
            continue

        if 0 < indent < 15 and not re.search(r"[。.;]$", stripped):
            current["word"] = str(current["word"]) + stripped
            continue

        columns = split_columns(line)
        if len(columns) >= 2:
            current["definition"].append(columns[0])
            current["english"].extend(columns[1:])
        elif columns:
            token = columns[0]
            if re.search(r"[ぁ-んァ-ン一-龯]", token) and not current["example"]:
                current["definition"].append(token)
            else:
                current["english"].append(token)

    if current:
        entries.append(current)

    parsed: list[tuple[int, str, str]] = []
    for entry in entries:
        number = int(entry["number"])
        word = re.sub(r"\s+", "", str(entry["word"]))
        definition = "".join(entry["definition"])
        english = " ".join(entry["english"])
        example = " ".join(entry["example"])

        meaning_parts = []
        if english:
            meaning_parts.append(english)
        if definition:
            meaning_parts.append(f"JP: {definition}")
        if example:
            meaning_parts.append(example)
        parsed.append((number, word, "\n".join(meaning_parts)))

    return parsed


def create_database(entries: list[tuple[int, str, str]]) -> None:
    if OUTPUT.exists():
        OUTPUT.unlink()

    connection = sqlite3.connect(OUTPUT)
    try:
        connection.execute("PRAGMA foreign_keys = ON")
        connection.execute("PRAGMA user_version = 3")
        connection.execute(
            "CREATE TABLE IF NOT EXISTS `CategoryEntity` "
            "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
            "`name` TEXT NOT NULL, `parentId` INTEGER)"
        )
        connection.execute(
            "CREATE TABLE IF NOT EXISTS `WordEntity` "
            "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
            "`categoryId` INTEGER NOT NULL, `japanese` TEXT NOT NULL, "
            "`meaning` TEXT NOT NULL, "
            "FOREIGN KEY(`categoryId`) REFERENCES `CategoryEntity`(`id`) "
            "ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        connection.execute(
            "CREATE INDEX IF NOT EXISTS `index_WordEntity_categoryId` "
            "ON `WordEntity` (`categoryId`)"
        )
        connection.execute(
            "CREATE TABLE IF NOT EXISTS room_master_table "
            "(id INTEGER PRIMARY KEY, identity_hash TEXT)"
        )
        connection.execute(
            "INSERT OR REPLACE INTO room_master_table (id, identity_hash) VALUES(42, ?)",
            (ROOM_IDENTITY_HASH,),
        )
        connection.execute(
            "INSERT INTO `CategoryEntity` (`id`, `name`, `parentId`) VALUES (1, ?, NULL)",
            ("JLPT N1",),
        )
        connection.execute(
            "INSERT INTO `CategoryEntity` (`id`, `name`, `parentId`) VALUES (2, ?, 1)",
            ("Core Adverbs 300",),
        )
        connection.executemany(
            "INSERT INTO `WordEntity` (`id`, `categoryId`, `japanese`, `meaning`) "
            "VALUES (?, 2, ?, ?)",
            [(number, word, meaning) for number, word, meaning in entries],
        )
        connection.commit()
    finally:
        connection.close()


def main() -> None:
    entries = parse_entries(extract_pdf_text())
    numbers = [number for number, _, _ in entries]
    if len(entries) != 300 or numbers != list(range(1, 301)):
        raise SystemExit(
            f"Expected entries 1-300, got {len(entries)} entries with range "
            f"{numbers[:3]}...{numbers[-3:] if numbers else []}"
        )

    create_database(entries)
    print(f"Created {OUTPUT}")
    print(f"Inserted {len(entries)} words")


if __name__ == "__main__":
    main()

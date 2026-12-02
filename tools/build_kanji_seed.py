"""Build the checked-in Ichiji kanji assets from pinned source data."""

import argparse
from collections import Counter
import gzip
import hashlib
import json
from pathlib import Path
import re
from unicodedata import name
import xml.etree.ElementTree as ET


ROOT = Path(__file__).resolve().parents[1]
SOURCE_DIR = ROOT / "data/sources"
ASSET_DIR = ROOT / "app/src/main/assets/kanji"
DICTIONARY = "kanjidic2-2026-336.jsonl"
DICTIONARY_XML = "kanjidic2.xml.gz"
KANJIVG = "kanjivg-20250816.xml.gz"
LEVELS = range(5, 0, -1)
GLYPH_ID = re.compile(r"kvg:kanji_([0-9a-f]{5,6})")
SVG_PATH = re.compile(r"[Mm][MmZzLlHhVvCcSsQqTtAaEe0-9.,+\s-]+")


def require(condition, message):
    if not condition:
        raise ValueError(message)


def checked_bytes(path, digest):
    data = path.read_bytes()
    require(hashlib.sha256(data).hexdigest() == digest, f"SHA-256 mismatch for {path}")
    return data


def kanji_literal(value):
    return (
        isinstance(value, str)
        and len(value) == 1
        and name(value, "").startswith(("CJK UNIFIED IDEOGRAPH", "CJK COMPATIBILITY IDEOGRAPH"))
    )


def json_lines(rows):
    return "".join(
        json.dumps(row, ensure_ascii=False, separators=(",", ":")) + "\n" for row in rows
    ).encode("utf-8")


def project_dictionary(xml):
    root = ET.fromstring(gzip.decompress(xml))
    require(root.tag == "kanjidic2", "Expected KANJIDIC2 XML")
    require(
        tuple(root.findtext(f"header/{key}") for key in
              ("file_version", "database_version", "date_of_creation"))
        == ("4", "2026-336", "2026-12-02"),
        "Unexpected KANJIDIC2 header",
    )
    rows = []
    for char in root.findall("character"):
        readings = char.findall("reading_meaning/rmgroup/reading")
        rows.append({
            "literal": char.findtext("literal"),
            "strokeCount": int(char.findtext("misc/stroke_count", "")),
            "meanings": [m.text for m in char.findall("reading_meaning/rmgroup/meaning")
                         if m.get("m_lang", "en") == "en"],
            "onReadings": [r.text for r in readings if r.get("r_type") == "ja_on"],
            "kunReadings": [r.text for r in readings if r.get("r_type") == "ja_kun"],
        })
    validated = dictionary_index(rows)
    return json_lines(validated[literal] for literal in sorted(validated))


def dictionary_index(rows):
    result = {}
    for row in rows:
        literal = row["literal"]
        require(kanji_literal(literal) and literal not in result, f"Invalid dictionary key {literal!r}")
        require(type(row["strokeCount"]) is int and row["strokeCount"] > 0, f"Invalid count for {literal}")
        for field in ("meanings", "onReadings", "kunReadings"):
            values = row[field]
            require(
                isinstance(values, list) and all(isinstance(v, str) and v.strip() for v in values),
                f"Invalid {field} for {literal}",
            )
        result[literal] = row
    require(result, "Empty dictionary")
    return result


def read_levels(files):
    levels = {}
    for level in LEVELS:
        rows = json.loads(files[level])
        require(isinstance(rows, list) and rows, f"Empty or invalid N{level} list")
        for row in rows:
            literal = row["front"]
            require(kanji_literal(literal), f"Invalid N{level} kanji {literal!r}")
            require(literal not in levels, f"Duplicate JLPT assignment for {literal}")
            levels[literal] = level
    return levels


def read_strokes(xml, literals):
    root = ET.fromstring(gzip.decompress(xml))
    require(root.tag == "kanjivg", "Expected KanjiVG XML")
    strokes = {}
    for glyph in root.findall("kanji"):
        match = GLYPH_ID.fullmatch(glyph.get("id", ""))
        if match is None:
            continue
        codepoint = match[1]
        literal = chr(int(codepoint, 16))
        if literal not in literals:
            continue
        require(literal not in strokes, f"Duplicate KanjiVG entry for {literal}")
        paths = []
        for index, path in enumerate(glyph.iter("path"), 1):
            data = path.get("d", "")
            require(path.get("id") == f"kvg:{codepoint}-s{index}", f"Bad stroke order for {literal}")
            require(SVG_PATH.fullmatch(data), f"Bad stroke path for {literal} stroke {index}")
            paths.append(data)
        require(paths, f"No stroke paths for {literal}")
        strokes[literal] = paths
    return strokes


def build_assets(dictionary, levels, strokes):
    for source, label in ((dictionary, "KANJIDIC2"), (strokes, "KanjiVG")):
        missing = levels.keys() - source.keys()
        require(not missing, f"{label} missing mapped kanji: {', '.join(sorted(missing))}")
    for literal in levels:
        require(dictionary[literal]["strokeCount"] == len(strokes[literal]),
                f"Sources disagree on stroke count for {literal}")
    catalog = [
        {"level": levels[literal], **dictionary[literal]} for literal in
        sorted(levels, key=lambda literal: (-levels[literal], dictionary[literal]["strokeCount"], literal))
    ]
    paths = [{"literal": literal, "paths": strokes[literal]} for literal in sorted(levels)]
    return {"catalog.jsonl": json_lines(catalog), "strokes.jsonl": json_lines(paths)}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, default=ASSET_DIR)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--check", action="store_true", help="Verify existing assets without writing")
    mode.add_argument("--project-dictionary", type=Path, metavar="XML_GZ",
                      help="Verify the archived projection against the original EDRDG gzip")
    args = parser.parse_args()

    try:
        digests = {
            filename: digest
            for digest, filename in (line.split() for line in
                                     (SOURCE_DIR / "SHA256SUMS").read_text(encoding="utf-8").splitlines())
        }
        if args.project_dictionary:
            xml = checked_bytes(args.project_dictionary, digests[DICTIONARY_XML])
            require(project_dictionary(xml) == checked_bytes(SOURCE_DIR / DICTIONARY, digests[DICTIONARY]),
                    "KANJIDIC2 projection differs from pinned snapshot")
            return
        dictionary = dictionary_index(
            json.loads(line) for line in checked_bytes(SOURCE_DIR / DICTIONARY, digests[DICTIONARY]).splitlines()
        )
        files = {}
        for level in LEVELS:
            filename = f"kanji-eng-n{level}.json"
            files[level] = checked_bytes(SOURCE_DIR / filename, digests[filename])
        levels = read_levels(files)
        strokes = read_strokes(checked_bytes(SOURCE_DIR / KANJIVG, digests[KANJIVG]), levels)
        assets = build_assets(dictionary, levels, strokes)
        if not args.check:
            args.output.mkdir(parents=True, exist_ok=True)
        for filename, data in assets.items():
            path = args.output / filename
            if args.check:
                require(path.read_bytes() == data, f"Generated asset differs: {path}")
            else:
                path.write_bytes(data)
        counts = Counter(levels.values())
        print(f"{len(levels)} kanji (" + ", ".join(f"N{level}: {counts[level]}" for level in LEVELS) + ")")
    except (OSError, ValueError, KeyError, TypeError, ET.ParseError) as error:
        parser.exit(1, f"{error}\n")


if __name__ == "__main__":
    main()

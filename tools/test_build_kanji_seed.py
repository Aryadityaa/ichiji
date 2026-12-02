import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

from tools import build_kanji_seed as seed


class BuildKanjiSeedTest(unittest.TestCase):
    def test_regenerates_both_bundled_assets_byte_for_byte(self):
        with tempfile.TemporaryDirectory() as directory:
            subprocess.run(
                [sys.executable, str(seed.ROOT / "tools/build_kanji_seed.py"), "--output", directory],
                check=True,
                capture_output=True,
            )
            for filename in ("catalog.jsonl", "strokes.jsonl"):
                self.assertEqual((seed.ASSET_DIR / filename).read_bytes(),
                                 (Path(directory) / filename).read_bytes())

        rows = [json.loads(line) for line in (seed.ASSET_DIR / "catalog.jsonl").read_bytes().splitlines()]
        strokes = [json.loads(line) for line in (seed.ASSET_DIR / "strokes.jsonl").read_bytes().splitlines()]
        self.assertEqual([79, 166, 367, 367, 1232],
                         [sum(row["level"] == level for row in rows) for level in seed.LEVELS])
        self.assertEqual(sorted(row["literal"] for row in rows), [row["literal"] for row in strokes])
        self.assertEqual({"level": 5, "literal": "一", "strokeCount": 1,
                          "meanings": ["one", "one radical (no.1)"], "onReadings": ["イチ", "イツ"],
                          "kunReadings": ["ひと-", "ひと.つ"]}, rows[0])

    def test_rejects_tampered_input(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "source.json"
            path.write_bytes(b"[]")
            with self.assertRaisesRegex(ValueError, "SHA-256 mismatch"):
                seed.checked_bytes(path, "0" * 64)

    def test_rejects_duplicate_level_assignment(self):
        files = {
            level: json.dumps([{"front": literal}])
            for level, literal in zip(seed.LEVELS, "一一三四五")
        }
        with self.assertRaisesRegex(ValueError, "Duplicate JLPT assignment"):
            seed.read_levels(files)

    def test_rejects_missing_dictionary_or_strokes(self):
        with self.assertRaisesRegex(ValueError, "KANJIDIC2 missing"):
            seed.build_assets({}, {"一": 5}, {"一": ["M1,1"]})
        with self.assertRaisesRegex(ValueError, "KanjiVG missing"):
            seed.build_assets({"一": {}}, {"一": 5}, {})


if __name__ == "__main__":
    unittest.main()

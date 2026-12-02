# Data sources and attribution

| Source | Pinned version and input | Use, attribution and redistribution |
| --- | --- | --- |
| [KANJIDIC2](https://www.edrdg.org/wiki/KANJIDIC_Project.html) | EDRDG XML format 4, database version 2026-336, created 2026-12-02. The repository archives a field projection as `kanjidic2-2026-336.jsonl`. | English meanings, Japanese on’yomi and kun’yomi, and primary stroke counts. Ichiji uses the KANJIDIC2 dictionary file. It is the property of the Electronic Dictionary Research and Development Group and is used in conformance with the Group’s license. The projection and combined catalog are distributed under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) and the [EDRDG attribution terms](https://www.edrdg.org/edrdg/licence.html). |
| [Jonathan Waller’s JLPT Resources](https://www.tanos.co.uk/jlpt/) via [OpenJLPT](https://github.com/evanclan/OpenJLPT/tree/0d1d3410bec90bd4098a7c72de820543cb4f707c/sources/waller) | OpenJLPT commit `0d1d3410bec90bd4098a7c72de820543cb4f707c`, five `kanji-eng-n{1–5}.json` files. | The pinned [OpenJLPT notice](https://github.com/evanclan/OpenJLPT/blob/0d1d3410bec90bd4098a7c72de820543cb4f707c/NOTICE.md) identifies these as verbatim snapshots of Waller’s lists and records Creative Commons Attribution (CC BY, version unspecified) for those lists. OpenJLPT publishes its derived dataset under CC BY-SA 4.0. Ichiji uses each card’s front to assign a level from its source file. |
| [KanjiVG](https://kanjivg.tagaini.net/) | [Release r20250816](https://github.com/KanjiVG/kanjivg/releases/tag/r20250816), `kanjivg-20250816.xml.gz`. | Canonical ordered SVG path data. Copyright Ulrich Apel and contributors. The source and the extracted stroke asset are distributed under [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/). |

The [source checksum manifest](../data/sources/SHA256SUMS) pins the SHA-256 of every input, including the [original EDRDG gzip](https://www.edrdg.org/kanjidic/kanjidic2.xml.gz) used to create the archived projection. EDRDG rotates the download at that URL. The archived projection preserves the fields needed to regenerate the app assets from a clean checkout. It excludes separately licensed query codes, including SKIP. Review EDRDG updates regularly under the upstream terms and repin the new version and checksums together.

The JLPT stopped publishing official kanji lists with the 2010 revision. Ichiji uses approximate assignments compiled by the learning community. [Official JLPT FAQ](https://jlpt.jp/sp/e/faq/index.html)

The app’s About screen credits all three sources and links to the upstream terms. The APK includes the EDRDG documentation and license, Creative Commons legal texts, and the OpenJLPT notice in [kanji/licenses](../app/src/main/assets/kanji/licenses/).

## Reproduce the bundled assets

From the repository root with Python 3.10 or newer, run:

```sh
python tools/build_kanji_seed.py
python tools/build_kanji_seed.py --check
```

`--output DIRECTORY` writes to an alternate directory. To independently verify the dictionary projection with a copy of the exact original gzip, run `python tools/build_kanji_seed.py --project-dictionary PATH_TO_GZIP`. That mode checks the gzip hash and XML header and compares the byte-for-byte field projection.

The script verifies source hashes, unique kanji and level assignments, and complete dictionary and canonical stroke coverage. It checks the KanjiVG path sequence and verifies that the number of paths agrees with the primary KANJIDIC2 stroke count. The catalog preserves the dictionary's English definitions and Japanese readings in upstream order. It uses each character’s first listed stroke count. The stroke asset preserves KanjiVG’s path data in stroke order and omits variants and grouping metadata.

Both assets are UTF-8 JSON Lines with LF endings. The catalog orders records by N5 through N1, then stroke count, then Unicode code point. The stroke asset is ordered by code point. Both assets cover the same 2,211 characters.

| Asset | SHA-256 |
| --- | --- |
| `catalog.jsonl` | `fb2a19da0a978bd24160a19dc078aed68b24463bbd679860e52293c9798f25fc` |
| `strokes.jsonl` | `8b92a0f62fa4f4bd3cf81d3bba3bcf8c214bcb0811a435c3727dd5637ee4948a` |

The catalog has no example vocabulary. Kanji details omit the examples section. See the Iteration 2 entry in [DECISIONS.md](DECISIONS.md).

## Display font

The APK includes the unmodified Noto Sans JP Regular OTF from the Japanese regional subset in Noto Sans CJK Sans2.004, commit `523d033d6cb47f4a80c58a35753646f5c3608a78`. The font is distributed under the SIL Open Font License 1.1 and the [license text](../app/src/main/assets/fonts/OFL-NotoSansJP.txt) ships with the app. SHA-256 of the font is `dff723ba59d57d136764a04b9b2d03205544f7cd785a711442d6d2d085ac5073`. [Upstream font](https://github.com/notofonts/noto-cjk/blob/523d033d6cb47f4a80c58a35753646f5c3608a78/Sans/SubsetOTF/JP/NotoSansJP-Regular.otf)

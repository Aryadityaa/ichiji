# Data sources and attribution

Iteration 0 displays 一 as a product sample. Its glyph is listed in the [KanjiVG character index](https://github.com/KanjiVG/kanjivg/blob/master/kvg-index.json). The app ships the character as text in a string resource.

## Planned sources

| Source | Use | Attribution and license |
| --- | --- | --- |
| [KANJIDIC2 project](https://www.edrdg.org/wiki/KANJIDIC_Project.html) | Kanji meanings, Japanese on and kun readings, and stroke counts | Electronic Dictionary Research and Development Group (EDRDG), [CC BY-SA 4.0 and EDRDG attribution terms](https://www.edrdg.org/edrdg/licence.html) |
| Community JLPT mapping | Approximate N5–N1 levels | Select a mapping with explicit redistribution terms in Iteration 1. Record its upstream link, version, author and license before bundling. |
| [KanjiVG](https://kanjivg.tagaini.net/) | Stroke geometry and order | Copyright Ulrich Apel, [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/) |
| Example vocabulary | Example words with readings and English meanings | Select and attribute a licensed source, such as [EDRDG JMdict](https://www.edrdg.org/edrdg/licence.html), before bundling vocabulary. |

The JLPT stopped publishing its vocabulary, kanji and grammar lists after the 2010 revision. Explain in About that Ichiji's level assignments are community approximations. [Official JLPT FAQ](https://jlpt.jp/sp/e/faq/index.html)

## Reproducible conversion

Iteration 1 will provide a Python script that runs from documented, versioned source files with recorded checksums. It will validate the records, join by kanji literal and emit deterministically ordered seed assets for Room. Record exact source versions, transformations and invocation here. Include upstream notices and license links in the app credits, and retain applicable share-alike terms for adapted data.

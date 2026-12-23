#!/usr/bin/env python3
"""Cut the CJK fallback fonts of the desktop app down to the common characters. Needs fontTools.

Put the static Noto Sans JP, SC and KR fonts from Google Fonts in one folder as JP-400.ttf, JP-500.ttf, ...,
KR-700.ttf, then run:

    python -I scripts/subset_cjk_fonts.py <folder>

The fonts carry no Latin, Greek or Cyrillic, so the app font keeps drawing those. Rare characters stay with the
system fonts.
"""

import sys
from pathlib import Path

from fontTools import subset

OUT = Path(__file__).resolve().parent.parent / "desktopApp/src/desktopMain/resources/fonts/cjk"
WEIGHTS = (400, 500, 700)


def span(first, last):
    return set(range(first, last + 1))


def encodable(codec, first, last):
    """The code points of a range that a national character set contains."""
    found = set()
    for code in range(first, last + 1):
        try:
            chr(code).encode(codec)
        except UnicodeEncodeError:
            continue
        found.add(code)
    return found


PUNCTUATION = span(0x3000, 0x303F) | span(0xFF00, 0xFF65)
CHARACTERS = {
    # Kana, the JIS X 0208 kanji (levels 1 and 2) and half-width kana.
    "JP": PUNCTUATION | span(0x3040, 0x30FF) | span(0x31F0, 0x31FF) | span(0xFF66, 0xFF9F) | encodable("shift_jis", 0x4E00, 0x9FFF),
    # The GB 2312 hanzi.
    "SC": PUNCTUATION | encodable("gb2312", 0x4E00, 0x9FFF),
    # Jamo and the KS X 1001 Hangul syllables.
    "KR": span(0x1100, 0x11FF) | span(0x3130, 0x318F) | span(0xFFA0, 0xFFDC) | encodable("euc_kr", 0xAC00, 0xD7A3),
}


def main(source):
    OUT.mkdir(parents=True, exist_ok=True)
    total = 0
    for language, characters in CHARACTERS.items():
        for weight in WEIGHTS:
            options = subset.Options()
            options.hinting = False
            options.name_IDs = ["*"]
            options.name_languages = ["*"]
            options.recalc_timestamp = False
            font = subset.load_font(str(source / f"{language}-{weight}.ttf"), options)
            subsetter = subset.Subsetter(options)
            subsetter.populate(unicodes=characters)
            subsetter.subset(font)
            target = OUT / f"NotoSans{language}-{weight}.ttf"
            subset.save_font(font, str(target), options)
            total += target.stat().st_size
            print(f"{target.name}: {target.stat().st_size // 1024} KB")
    print(f"total: {total / 1024 / 1024:.1f} MB")


if __name__ == "__main__":
    main(Path(sys.argv[1]))

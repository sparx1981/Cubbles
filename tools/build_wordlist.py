#!/usr/bin/env python3
"""Builds app/src/main/assets/words.txt from SCOWL word lists.

Usage: build_wordlist.py US_LARGE UK_LARGE US_COMMON UK_COMMON OUT

Inputs are the plain word lists in Debian's wamerican-large, wbritish-large,
wamerican and wbritish packages. Each output line is a word followed by one digit:
  bit 0 (1) = US spelling, bit 1 (2) = UK spelling, bit 2 (4) = everyday word.
Everyday words are what the game shows as hints and missed words.
"""
import codecs
import re
import sys

# Slurs are left out altogether. Stored as ROT13 so this file is not a list of them.
BLOCKED = {codecs.decode(w, "rot13") for w in """
avttre avttref avttn avttnf snttbg snttbgf snt sntf xvxr xvxrf fcvp fcvpf puvax puvaxf tbbx tbbxf
jrgonpx jrgonpxf pbba pbbaf qlxr qlxrf genaal genaavrf ergneq ergneqf cnxv cnxvf jbt jbtf qntb
qntbf jbc jbcf lvq lvqf fcnfgvp fcnfgvpf phag phagf
""".split()}


def read(path):
    with open(path, encoding="utf-8") as f:
        words = set(f.read().split())
    # No vowel (or y) means it is an abbreviation such as "mpg", not a word.
    return {w for w in words if re.fullmatch(r"(?=.*[aeiouy])[a-z]{3,17}", w) and w not in BLOCKED}


def main():
    us, uk, us_common, uk_common = (read(p) for p in sys.argv[1:5])
    us |= us_common
    uk |= uk_common
    common = us_common | uk_common
    with open(sys.argv[5], "w", encoding="ascii") as out:
        for w in sorted(us | uk):
            out.write(f"{w}{(w in us) + 2 * (w in uk) + 4 * (w in common)}\n")
    print(len(us | uk), "words;", len(us - uk), "US only;", len(uk - us), "UK only;", len(common), "everyday")


main()

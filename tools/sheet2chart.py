#!/usr/bin/env python3
"""Turn a letter-notation sheet into a four-lane Luna chart.

Usage: python tools/sheet2chart.py [BPM]   (reads sheet.txt, writes chart.csv)

sheet.txt syntax:
  a-z / 0-9        one step, pitch from ORDER (low to high)
  A-Z / shift-1..9 same, but a semitone up (sharp)
  [qwe]            a chord: every pitch inside sounds on one step
  -  or  space     one empty step
  newline          two empty steps

One step is an eighth note, so a bar of 4/4 is roughly 8 steps. Try BPM values
until the notes line up with the audio (70-90 is a good range for this song),
then copy chart.csv over assets/Charts/luna_phase1.csv.

Knobs: LEAD_MS shifts everything, MIN_GAP_MS thins the chart out.
"""
import os
import sys

# usage: python sheet2chart.py [BPM]   (reads sheet.txt, writes chart.csv)
BPM = float(sys.argv[1]) if len(sys.argv) > 1 else 80.0
MIN_GAP_MS = 110      # drops notes closer than this, to keep it calm and playable
LEAD_MS = 2000        # silence before the first note

ORDER = "1234567890qwertyuiopasdfghjklzxcvbnm"
SHIFT = {c: b for c, b in zip("!@#$%^&*(", "123456789")}


def rank(ch):
    if ch in ORDER:
        return float(ORDER.index(ch))
    if ch in SHIFT:                            # shifted digit = sharp
        return ORDER.index(SHIFT[ch]) + 0.5
    if ch.isupper() and ch.lower() in ORDER:   # capital letter = sharp
        return ORDER.index(ch.lower()) + 0.5
    return None


def main():
    if not os.path.exists("sheet.txt"):
        print("sheet.txt not found: paste your sheet next to where you run this "
              "(or run it from the folder that holds sheet.txt).")
        return 1

    unit = 60000.0 / BPM / 2          # one step = an eighth note
    text = open("sheet.txt", encoding="utf-8").read()
    events, step, i = [], 0.0, 0
    while i < len(text):
        c = text[i]
        if c == "[":
            j = text.index("]", i)
            rs = [r for r in map(rank, text[i + 1:j]) if r is not None]
            if rs:
                events.append((step, rs)); step += 1
            i = j
        elif c == "-" or c == " ":
            step += 1
        elif c == "\n":
            step += 2
        else:
            r = rank(c)
            if r is not None:
                events.append((step, [r])); step += 1
        i += 1

    if not events:
        print("sheet.txt has no playable notes.")
        return 1

    # split the song's pitch range into 4 lanes by quantile
    allr = sorted(r for _, rs in events for r in rs)
    cuts = [allr[len(allr) * k // 4] for k in (1, 2, 3)]

    def lane(r):
        return sum(r >= c for c in cuts)

    rows, last = [], -10**9
    for st, rs in events:
        t = int(LEAD_MS + st * unit)
        if t - last < MIN_GAP_MS:
            continue
        lo, hi = lane(min(rs)), lane(max(rs))
        if len(rs) == 1 or lo == hi:
            rows.append(f"{t},{lo},-1")
        else:
            rows.append(f"{t},{lo},{hi}")
        last = t

    end = int(LEAD_MS + events[-1][0] * unit) + 2000
    with open("chart.csv", "w") as f:
        f.write(f"# section,0,{end},IN THE POOL\n")
        f.write("\n".join(rows) + "\n")
    print(len(rows), "notes, ends at", end, "ms")
    return 0


if __name__ == "__main__":
    sys.exit(main())

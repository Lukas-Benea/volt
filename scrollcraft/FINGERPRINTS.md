# Fingerprints

Every site you build with **scroll-craft** gets one row here, appended after it
ships. The registry exists so your next build can prove it is a different page
rather than a re-skin of one you already made.

This file is **yours**. It starts empty on purpose: the gate is about not
repeating *yourself*, so it has nothing to say until you have built something.

The rules and the gate live in the skill's
`references/uniqueness.md`. Short version:

**A new build must differ from EVERY row below on at least 4 of the 6
dimensions.** Four against each row individually, not four on average across the
table. If a planned build fails, change the plan. Never edit a row to make room
for it.

The six dimensions are: **grammar**, **nav treatment**, **hero device**,
**act-sequence shape**, **close pattern**, **signature move**.

Dimension 6 is free, because a signature move is unique by definition. So the
gate really asks for three more out of the remaining five, and a build that
changes only grammar and world will fail it.

---

## The registry

| Build | Grammar | Nav treatment | Hero device | Act-sequence shape | Close pattern | Signature move | World | Port |
|---|---|---|---|---|---|---|---|---|
| volt-landing (2026-11-17) | Route log (new): one real trip told leg by leg | Fixed route strip: origin, stops, destination as jump buttons, live battery readout, car dot follows the drive | Layered photo, 5 planes (plate, haze, car driving off along the road, copy, rising guardrail), copy on a sign plate | 6 acts, ~10.4 vh: parallax hero, pin argument with range bar and silence, long bespoke peak (3.4), scrub macro (dark), flow reveal, scrub held close | Arrival scrub with one hold cue, single CTA, footer inside the stage | Scroll drives the car along the real elevation profile; battery drains on climbs, stops at the reserve, refills along the real charging curve | High-key alpine editorial with hard light, emerald on mint | Angular lazy route `/` |

---

## What is taken

Add a bullet here whenever a build claims something a later build should avoid
reusing: a grammar, a nav treatment, a close pattern, a signature move, an
act-count-and-length band. The shared columns are what the next build inherits
as a constraint, so writing them down is the whole point.

- **Route log** grammar and the **route strip with live battery** nav (volt-landing).
- **Scroll-as-vehicle-position along a real data profile** as a signature move (volt-landing).
- Close: arrival scrub with in-stage footer (volt-landing).

---

## Appending a row

After shipping, add one line to the table and one bullet to **What is taken** if
the build claimed something new. Fill every column. Say what the build shares
with existing rows.

Rows are append-only. A build that has been superseded stays in the table,
because the space it occupies is still occupied.

---

## Worked example

The skill's author kept a registry of twelve builds across eight page grammars.
If you want to see what a filled-in table looks like, and which shapes tend to
collide, read `EXAMPLES.md` in the scroll-craft repository. Treat it as
illustration only: those rows are somebody else's builds and they do **not**
constrain yours.

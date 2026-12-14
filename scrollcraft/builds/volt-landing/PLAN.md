# Volt³ landing page: plan

## Grammar: Route log (new)

The page is one real trip told leg by leg, like a printed route sheet.

- **Nav:** a route strip pinned to the top: Linz to Venice as a line with the two charging stops and
  a live battery readout. It shows where you are on the trip and jumps between legs when clicked.
- **Hero:** a layered photograph (not a video), the car on a road in a valley.
- **Sequence:** six legs, each with its own device; hard cuts between them are allowed.
- **Close:** arrival. The route strip completes at the destination, then one line and one button.
- **Forbids:** card rails, spotlight, magnetic buttons, centred copy in every act, counters with
  invented numbers, a second hero claim.

Why not the eight defined grammars: filmic one-shot forbids visible sequence, but the route is the
point. Continuous world needs one unbroken camera flight (fragile and costly) and bans acts.
Chaptered editorial forbids media above the fold, against the layered hero the brief requires.
Live surface bans photography. Split stage, gallery, typographic poster and cutlist do not match a
journey.

## Signature move: the battery drives with your scroll

In act 3 the route strip opens into the real elevation profile of Linz to Venice (from the Volt³
API, stored as sample JSON). Scroll position is the car's position. The battery gauge drains with
the real energy per kilometre (steeper on climbs, using the planner's energy model), approaches the
first stop at Golling (a short top-up, 40 to 73 %), then over the Alps until it reaches exactly the 15 %
reserve at Fella. The stop marker lands, and while the visitor keeps scrolling the battery refills
along the real charging curve (15 to 64 % in 11 minutes). Arrival in Venice with 15 %.
(Changed after the real plan came in: the near-miss is at Fella, not Golling. See D-049.)

Built in the page with `--sc-p` and inline code. The engine is not edited.

## Score

| Act | Beat | Device | Span (vh) | Why |
|---|---|---|---|---|
| 1 | Anticipation | layered `parallax` hero (5 planes) | 1.4 | Depth from separate planes is the brief's hero requirement |
| 2 | Unease | `pin` + kinetic lines + bespoke range bar | 1.3 | Copy assembles while one bar shrinks, then a quiet line |
| 3 | Relief, awe (peak) | signature: scroll-driven drive along the elevation profile | 3.2 | Largest span; the page's reason to exist |
| 4 | Trust | `scrub` macro clip (plug seating) | 1.3 | Texture at a scale a shop never shows |
| 5 | Ease | `reveal` wipe into the stop's town | 1.0 | A change of state: from driving to a break |
| 6 | Arrival | `scrub` gentle push-in on the coast, held close | 1.4 | Arrives somewhere and stops |

Total about 9.6 viewport-heights over 6 acts (outside the 13.6 to 13.8 band). Device families:
parallax, pin and kinetic, bespoke, scrub, reveal. Two scrubs maximum, never adjacent.

## Fingerprint gate

Registry is empty (first build in this workspace), so the gate passes. The row is appended after
shipping.

## Assets (need KIE_AI_API_KEY)

| # | Asset | Type | Used in |
|---|---|---|---|
| 1 | Alpine valley motorway, car on the road, midday hard light, 16:9 | still | hero (reference frame) |
| 2 | Same scene with the car removed (clean plate), image to image from 1 | still | hero back plane |
| 3 | Car cut out from 1 (local background removal, alpha checked) | derived | hero subject plane |
| 4 | Roadside foreground: meadow grass and guardrail on plain backdrop, cut out | still | hero front plane |
| 5 | Portrait version of the scene, 9:16, for the phone composition | still | hero on mobile |
| 6 | Macro: CCS plug seating into a car's charge port, still, then 5 s clip | still + clip | act 4 |
| 7 | Small alpine town square with a café and an old castle wall, morning | still | act 5 |
| 8 | Lagoon coast at late light, still, then 5 s slow push-in | still + clip | act 6 |

That is 7 generated stills and 2 clips, plus up to about 50 % rerolls for frames that do not pass
inspection. Each clip's poster is its own first frame (ffmpeg), not a separate generation.

## Integration

Built as the Angular route `/` (lazy feature `features/landing`) with the scroll-craft engine
files copied into it unchanged. Logged-in visitors still see the landing page; the nav shows
"Open planner" instead of "Plan a route" for them.

## Verification plan

Desktop, phone (390 px) and reduced-motion runs with the skill's shoot script; contact sheet read by
eye; contrast measured on the composited frames; keyboard pass through the route strip.

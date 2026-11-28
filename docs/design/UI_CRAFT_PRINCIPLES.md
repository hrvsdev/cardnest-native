# UI Craft Principles: Making Software Feel Like Art

This guide defines our bar for making CardNest feel like an unforgettable, showcase-worthy piece of craft rather than generic, forgettable software. Read it before designing or building any screen, card shader, control, or transition.

---

## 1. The Compounding Truth: Greatness Is Never One Trick

When you move from a decent app to an unforgettable one, you feel the difference immediately, even before you can name it. It is almost never one flashy gimmick. It is **dozens of small, obsessive decisions compounding together**: optical alignment, concentric radii, believable light, touch response during the press, crisp haptics, typographic rhythm, and calm negative space.

In an era where anyone can prompt a working screen in 30 seconds, merely shipping functional UI is invisible. What lasts and makes people stop and stare is **intent and extraordinary care**.

---

## 2. Why Most Interfaces Feel Boring

Generic UI fails because it has **no point of view and no physical presence**:
- Uniform neutral boxes with identical corner radii stacked at safe, timid spacing.
- Stock button ripples with zero press physics, zero morphing, and zero haptic confirmation.
- Flat, fixed-duration opacity crossfades where screens teleport instead of moving with mass and continuity.
- Copy-pasted boilerplate templates (centered icon box + title + subtitle + two full-width buttons) used for onboarding, lock, empty, and error states.
- Cluttered chrome (labels, badges, dividers, helper paragraphs) competing with the actual centerpiece.

Restraint is **never** sterility. Restraint means subtracting noise so **one unmistakable craft decision commands the whole screen**.

---

## 3. Give Interactions Physical Consequence

The most memorable interfaces treat controls as **tactile mechanisms governed by physics and optics**, not flat rectangles changing color:
- **Sensory cause and effect**: Every meaningful action should produce a believable physical consequence. Clearing obscured sensitive data can feel like wiping condensation or lifting a veil; toggling a state can feel like a weighted mechanical detent or liquid surface tension snapping across; dragging past a limit should feel elastic resistance; settling into place should carry real weight and micro-haptic confirmation.
- **Coherent light and surface**: Every surface should obey a single believable light model: directional specular rim highlights, fine anodized grain, brushed metal anisotropy, vertical fluted glass refraction, layered cast shadows, or backlit numerals. Flat gradients and muddy translucent boxes immediately look cheap by comparison.
- **Functional delight**: Physical craft must sharpen clarity, never obscure it. When done right, state is legible at a glance and routine daily tasks (unlocking a vault, picking a card, copying a number at checkout) become small moments you genuinely enjoy repeating.

---

## 4. Commit to Atmosphere & Let Content Color the Room

Great apps feel like stepping into a cohesive world rather than a default UI kit:
- **Atmospheric extraction**: Let the focal artifact set the temperature and mood of its surroundings. Pull tonal depth, subtle ambient glow, and surface tint from the active object so the screen breathes together instead of trapping rich objects inside sterile grey containers.
- **Zero aesthetic hedging**: Never paste half-hearted glassmorphism onto flat stock cards. Commit completely to a clear pairing: bespoke, physically honest payment card slabs framed by authentic, lively **Material 3 Expressive** native Android chrome.
- **Treat overlooked overlays as art**: Search bars, lock gates, empty states, confirmation sheets, and copy feedback are where ordinary apps give up. Putting unexpected care into one "boring" moment (a tactile unlock transition, a sculpted search reveal, an expressive copy-to-checkmark morph) elevates the entire product.

---

## 5. Geometry, Proportion & Optical Precision

A screen feels "off" long before a user consciously spots why. Sweat the geometry:
- **Concentric corner radii**: Whenever a rounded element sits inside a rounded container, maintain optical concentricity (`outerRadius = innerRadius + padding`). Mismatched nested radii immediately look amateurish.
- **Shape contrast creates rhythm**: Uniform rectangles put the eye to sleep. Pair circles, pills, and bold rounded-rectangle anchors inside connected control groups (for example, a prominent squircle primary action flanked by softer circular or pill companion buttons) so hierarchy is felt spatially, not just through color.
- **Scale tension & editorial voice**: Pair monumental focal elements (full-bleed cards, sculptural display type, generous swatch strips) against whisper-quiet micro-metadata (`10-12sp` tabular or mono labels, razor-thin hairlines).
- **Balanced typography**: Avoid ragged single-word orphans in headlines, keep line lengths disciplined, and always use crisp **tabular numerals** (clean open zeros, aligned digit widths) for numbers, timers, dates, and card digits so values never jitter when they change.

---

## 6. Motion Engineering: Fast, Spatial & Alive

Motion is how software proves it has mass and responsiveness:
- **Respond while the finger is down**: Primary interactive controls should react *during* touch (subtle spring press-scale, shape morphing on press/selection, specular light tilt, haptic tick), not just with a generic ripple after release.
- **Animate transforms, not layout**: Drive micro-interactions with GPU transforms (`scale`, `translation`, `rotation`, `alpha`, shader uniforms) instead of jittery layout-size animations, and keep snappy feedback cues crisp (typically under 200ms for immediate micro-responses, spring-settled for spatial moves).
- **Continuous spatial continuity**: Screens and cards should expand from where you tapped, fan open with staggered momentum, flip in 3D perspective with real `cameraDistance`, or morph icons smoothly (`Copy` -> animated checkmark) instead of snapping or fading blindly.
- **Interruptible springs everywhere**: Use M3 Expressive spatial springs (`MotionScheme.expressive()`) with genuine momentum and subtle bounce for movement, and crisp non-bouncy transitions strictly for color and opacity. Every gesture must remain interruptible mid-flight.
- **Craft 1-to-2 second signature moments**: Identify the handful of recurring actions users do every week (opening the wallet, flipping a card, revealing CVV/PIN, copying a field, customizing a card surface) and engineer each into a crisp, repeatable signature moment.

---

## 7. Quiet Frame, Loud Craft

The richer the focal piece, the quieter its frame must be:
- Give hero objects generous negative space and minimal peripheral chrome.
- Strip out helper sentences, redundant text rows, decorative dividers, and unnecessary card borders.
- When a screen is purely typographic or list-based (such as Settings or search results), let spacing precision, hairline discipline, segmented grouping, and tactile press feedback carry the sense of craft.

---

## 8. The Showcase Gate (Check Before Calling Any UI Done)

Before presenting any screen, component, or animation for review, verify all six:
1. **Show-off test**: Would you genuinely want to hand your phone to a friend on this screen?
2. **Compounding-detail test**: Are nested corner radii concentric, numerals tabular, alignment optically balanced, and chrome stripped of clutter?
3. **Touch test**: Does pressing, dragging, flipping, or toggling every primary control respond *during* touch with spring physics, shape/icon morphing, and haptics?
4. **Transition test**: Do state and screen transitions move with continuous spatial spring physics (zero flat linear crossfades or abrupt teleports)?
5. **Atmosphere test**: Does the screen feel like a cohesive, tonal world shaped around its focal object rather than generic stacked boxes?
6. **Overlooked-moment test**: Did the lock screen, welcome screen, empty state, search, or reveal interaction get the same care as the hero screen?

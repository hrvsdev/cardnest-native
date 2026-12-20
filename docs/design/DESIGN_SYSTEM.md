# Design System & Card Aesthetics (Early Exploratory Draft)

> **Important**: Read `docs/design/UI_CRAFT_PRINCIPLES.md` first for our core bar on non-boring, showcase-worthy UI craft and physics. Everything below is a **rough initial starting point**, NOT a fixed specification. Expect heavy iteration and even complete redesigns once we see and refine things on real Android hardware.

---

## Core Taste Principles & References

- **Taste references** (shared by owner):
  - `ui-feed.dev`: Material honesty, coherent single light source, physical depth, zero generic web layouts forced onto objects.
  - `mkdir.directory`: Extreme typographic discipline, clean hairlines, subtraction over clutter.
  - `kshv.me`: Quiet dark restraint paired with deliberate, bespoke tactile craft.
  - `gradii.kshv.me`: Organic shader gradients (Mesh, Silk, Orbs, Fluid) and intuitive palette mixing.
- **Hard design guardrails**:
  - **Craft showpiece, not a dry utility**: CardNest should feel fun, alive, tactile, and worth showing off to people. Never ship generic boilerplate layouts (like a centered icon box + two text lines + flat stock buttons + linear crossfades) on any screen, including Welcome, Lock, and Settings.
  - **No generic internet/Dribbble card templates** (owner explicitly noted online card templates are weak; design from first principles).
  - **Think like Apple**: Strictly curated choices (e.g. curated swatch palette, zero raw custom hex/color-wheel pickers that produce ugly results).
  - **Modern and soft, not vintage accurate**: Cards should feel like sleek, weighted modern physical slabs (not flat paper, and not skeuomorphic 1990s embossed plastic or white paper signature stickers).
  - **Mobile-first UX**: Never translate a web prototype into a responsive mobile layout. All mobile screens (including the Card Designer / Studio) must be designed natively for Android thumb ergonomics.
  - **No AI slop**: Ban rounded SaaS status pills, frosted form boxes, meaningless `<hr>` dividers, and tutorial copy ("Tap to reveal") on physical card faces.

---

## Confirmed Decisions So Far

- **App Chrome**: **Material 3 Expressive (`1.5.0+`)** supporting `System` / `Dark` / `Light` themes with **Material You Dynamic Color** enabled by default (plus a curated fallback brand seed palette if Dynamic Color is turned off).
- **Motion & Feel (App-Wide)**: Snappy, responsive, subtly bouncy physics-driven spring animations (iOS-caliber fluidity, never janky, sluggish, or robotic fixed-duration tweens). Use M3 Expressive spatial springs (`MotionScheme.expressive()`) for movement (card flips, wallet stack expansion, sheet transitions, button feedback) and crisp non-bouncy transitions for color/opacity effects, with interruptible gestures throughout.
- **Custom Payment Cards**: Cards themselves are 100% custom Compose + AGSL `RuntimeShader` (never stock M3 card boxes).
- **Card Data Model Fields**:
  - **Required**: Card Number (network-aware length), Expiry (`MM/YY`), Cardholder Name, Payment Network (auto-detected via BIN, overridable: Visa, Mastercard, Amex, RuPay, Discover, Diners, Other).
  - **Optional**: CVV/CID, Issuer/Bank, Nickname/Variant, Card Type (`Credit` / `Debit` / `Prepaid`), Notes, Card PIN.
  - **Intentionally excluded**: `Pinned / Favorite` (dropped; rely on recency sorting instead).
- **Typography**: Bundled OFL 1.1 variable fonts with the typeface boundary at the card edge:
  - **App UI Chrome (`CardFonts.appUi` + `CardNestTypography`)**: **Host Grotesk (Calibrated)** (`wght` 300..800, uniwidth across weights with natively tabular digits), locked by owner. Cap titles at `SemiBold` (`600`) with `0.sp` tracking (never negative tracking), body at `Normal` (`400`) with `+0.005.em`, and active tabs/buttons at `FontWeight(550)` with `+0.015.em` so uniwidth sidebearings never feel cramped.
  - **Physical Card Face (`CardFonts.cardFace`)**: **Sora** (`wght` 100..800) provisionally across the entire physical card face (to be re-evaluated after Card Front and Back UI refactors), calibrated lighter to offset OLED halation (`FontWeight(420)` for card numbers/expiry/CVV/PIN, `FontWeight(550)` for issuer, `Normal` (`400`) for nickname/type, `Medium` (`500`) for micro-labels), with `fontFeatureSettings = "tnum"`, tight `FixedSlotCardNumber` slot buffer (`+0.2.dp`, `11.dp` group gap), and clean open zeros (zero slashes/dots).
- **Card Face Marking Physics**:
  - **Never low-toner/faded ink, no cheap drop shadows, and zero 2012 bevel-and-emboss**: Any depth/shadow must look realistic (never ugly fake white or black drop halos, never dated 2012 bevel stripes).
  - **Light cards (`Engraved`)**: Restored the grounded interior-engraved mineral-charcoal look (zero whitish outer halo) with thin-stroke relief attenuation, authentic 4-arc `19.dp` EMVCo contactless mark, and refined cap-height-centered precision mask pips.
  - **Dark cards (parked as acceptable for now)**: 3D height-field normal-map laser engraving over a smooth dark-slab luminance shoulder (`H = 1` on slab, `H = 0` inside cut). Good enough to move forward; revisitable later once final shaders/finishes and 3D thickness land.
- **Tilt-Responsive Specular Lighting**: Subtle, smoothly damped gravity/tilt sensor specular sheen sweep across metallic/glass card surfaces (active only while screen is resumed, zero jitter).
- **Card Back CVV & PIN Reveal**: Hidden CVV and PIN render as bare crisp fixed-width dots (`•••` / `••••`) directly on the card surface (zero glass boxes or pills) and reveal character-by-character in-place with haptic feedback, auto-re-hiding after 15 seconds or on flip.
- **Explicit Card Front Rules (Layout 3 confirmed)**:
  - **No EMV chip** on the front face.
  - **No Cardholder Name** on the front face (redundant for a personal vault; kept in data model for checkout copy and quietly on the back / Detail screen for shared/family cards).
  - **Top-left**: Editorial `HDFC · Millennia` single-baseline lockup with the crisp engraved `2.6.dp` (`0.58f` alpha) dot between issuer and variant (matching the bottom `09/29 · Credit` dot; vertical bar `|` rejected after live device inspection).
    - *Saved future considerations*: (a) **No-separator space lockup** (`HDFC  Millennia` separated cleanly by `9.dp` space using weight/case/tone contrast alone), and (b) **Tight stacked editorial lockup** (`HDFC` `14.5sp` over `Millennia` `12.5sp` with `1.5.dp` gap and top-aligned contactless mark, especially strong for long issuer/variant names).
  - **Top-right**: Authentic 4-arc EMVCo contactless mark (`19.dp`) only (do NOT put `Credit`/`Debit` text in the top-right corner).
  - **Card Number**: Lower-middle optical placement, left-aligned on the same vertical axis with cap-height-centered precision mask pips and crisp tabular numerals (never stretched full-width with `justify-between`). Standard masking: last 4 for 16-digit (`•••• •••• •••• 4821`), last 5 for 15-digit Amex (`•••• •••••• 18431`), never a lone dot glued to digits.
  - **Bottom-left (zero `"EXPIRES"` label noise)**: Clean inline `09/29 · Credit` (expiry + subtle crisp `2.6.dp` engraved dot + card type when present, intentionally subordinating card type as quiet secondary metadata; omit `"EXPIRES"` and `"Valid Thru"`).
  - **Bottom-right**: Standalone monochrome network vector mark inside a fixed-height container so switching networks never shifts layout.
- **Card Number Reveal & Motion Discipline**:
  - **Fixed character slots**: Every digit and mask dot must occupy the exact same tabular width so masking/unmasking never shifts width or nudges the visible trailing digits (`4821` / `18431`).
  - **Animate only what changes**: Only the masked characters transition on reveal/mask; already-visible trailing digits remain completely motionless.
  - **No bouncy or unnatural text transitions**: Headlines and preset titles must never bounce vertically or clip during transitions. Use calm, critically-damped transitions.
  - **Locked 120fps fluid surface transitions**: Shader, finish, and color morphs must run strictly in the GPU draw phase without recomposing the screen tree, keeping transitions genuinely liquid and stutter-free.
  - **Live Material accents with restraint**: Dynamic accents derived from the active card make the screen feel alive and should be kept, but chroma/contrast must be clamped so accents stay harmonious and calm (never noisy or clashing). Tonal button containers (`tonalContainer`) must stay translucent and hue-tinted (never flattened into opaque desaturated gray by mixing `deepInk` or heavy white into the dock surface); when a custom light card's secondary stop is too bright relative to the dock, deepen the tint in OKLCH while preserving the card's hue and pastel chroma.
- **Card Color Selection UX**:
  - **Chosen instrument**: **2D Color Pad** (owner confirmed Pad looks and feels best; drop Lathe and Ribbons prototypes).
  - **Expanded workspace**: The Colors tab needs a generous vertical workspace (not cramped into an 84dp strip inside a 184dp dock) so the 2D Pad has real thumb precision and breathing room.
  - **Multi-color editing**: Must support intentional multi-color card combinations (e.g. Red + Purplish Red + Teal) in addition to whole-card harmony tinting, while remaining cohesive and mobile-native (never a generic hex picker or raw swatch grid).
  - **Live atmospheric chrome**: Background, ambient glow, dock surface, and active chrome accents must respond live *while dragging* colors, never waiting for finger release.
  - **Refined flagship haptics**: On Oppo Find X9 / ColorOS (`CPH2797`), `SEGMENT_FREQUENT_TICK` and `TOGGLE_OFF` are silently dropped, `SEGMENT_TICK` / `TOGGLE_ON` fall back to a heavy 10ms buzz, and `CLOCK_TICK` (4) / `TEXT_HANDLE_MOVE` (9) map to a 35ms `OplusPrebakedSegment{mEffectId=0}` that feels too strong when repeated during drags. Continuous/slider haptics use Android's `VibratorManager` + `VibrationEffect.Composition` `PRIMITIVE_LOW_TICK` scaled gently at `0.06f..0.26f` (with distinct soft `PRIMITIVE_CLICK` lower/upper bookends and `VibrationAttributes.USAGE_TOUCH`), and on Android 15+ ColorOS/Oplus devices where `VibratorInfo` hides primitives and amplitude control, fall back to standard `VibrationEffect.createOneShot(4L, amp)` (`amp 82..136`, verified on Find X9 `CPH2797` to map to `OplusPrebakedSegment{mEffectId=68, mWaveformId=7, mDuration=30}` scaled at `mEffectStrength 800..1280`), always feel-verified on real hardware.
  - **Strict Material 3 Expressive (`1.5.0`) craft on Pad & chrome**:
    - Use **sentence case** across all UI controls and labels (never all-caps like `"PIGMENT"` or cryptic inspector strings like `"H 187° · D 88%"`).
    - Use genuine **Material 3 Expressive Medium `Slider`** anatomy for Pigment (`26dp` rounded track with an inset chroma droplet icon inside the track that switches sides instantaneously at the narrow-cap threshold so it never ghosts on both sides, `6dp` `thumbTrackGapSize` cutout, tonal `activeContainer` vertical pill handle that narrows on press instead of a harsh pure-white bar, subtle end-stop dot, and uniform-lightness neutral-to-vivid OKLCH chroma active fill). Do NOT put an orphaned floating `"Pigment"` text header above the slider, and do NOT ramp the active track from dark grayish/black charcoal on the left.
    - Never nest `AnimatedVisibility(expandHorizontally)` inside M3 Expressive `ButtonGroup` (it fights `animateWidth` neighbor-push physics and causes janky transitions); keep Harmony `ToggleButton`s stable with icon + sentence-case label and native M3 `ButtonGroup` spring physics.
    - Keep Hue, Depth, and Pigment readouts out of permanent cramped chrome rows; show them on-demand in one unified stationary centered floating HUD pill (`Hue · Depth` / `Pigment XX%` with tabular numerals `tnum`) anchored cleanly above the controls panel below the card, avoiding thumb-tracking `Popup` lag and Pad-border collisions.
  - **Hard rejections**: Never replace the custom color instrument with a list/grid of color swatch circles, a generic palette picker, or the cramped 168dp 3-dot orbital wheel.
- **Presets & Customization**:
  - Presets must cover a wide range of colors and color combinations (well beyond 32 curated presets), organized cleanly so exploring never feels daunting.
  - Presets should support light customization without forcing the user into full manual mode.
  - **Hard rejection (Presets Selector v1 layout)**: Do NOT polish or keep the old `Presets` tab architecture (the 7-dot chromatic filter strip + inline Quick Tint ribbon + grid modal button + single cramped 132dp horizontal thumbnail rail + card-occluding `PresetGallerySheet`). Rethink the entire Presets Selector from scratch with genuine M3 Expressive mobile ergonomics.
  - **Hard rejection (Finish selector hollow/wireframe borders)**: Never wrap `Finish` swatches in floating hollow borders (outer stroke + 4dp gap around an inner rectangle) or fake thick selection outline rings.
  - **Hard rejections (Finish & Shader selector prototypes)**:
    - **Reject ALL 2x4 mini-thumbnail grids for Finish** (`Sample Book`, `Dual Material Bands`, and `Single-Caption Material Deck` with unlabeled tiles + pill morph are ALL hard rejections). Stop iterating on 2x4 thumbnail grids for Finish.
    - **Reject floating `28x4dp` indicator bars under labels**: Never use a detached black/white bar underneath labels as a selection cue on `Finish` or `Shader`.
    - **Unselected tile borders must NOT look loud or muddy**: `20-24%` `onStage` strokes around unselected tiles look way too bright/wireframe-heavy on dark and colorful themes (`Obsidian`, `Velvet Dusk`) and dingy/muddy on light cards (`Champagne`).
    - **Unified `Shader` & `Finish` direction**: Use one cohesive **Calibrated Specimen Ruler** across BOTH `Shader` and `Finish`: `72dp` resting rounded squares scaling smoothly to `1.13x` when centered with paired `MaterialShapes` morphing (`Cookie9Sided` on `Shader`, `Cookie12Sided` on `Finish`) riding 1:1 over a **minimalist** scale rail (delicate short ticks, slender themed center needle, never tall/heavy comb bars). Keep subtle `0.75dp` adaptive inset hairlines (`white @ 10%` dark / `black @ 7%` light) and a **card-themed OKLCH selected border** (`L ~ 0.80` luminous tint on dark, `L ~ 0.52` burnished mid-tone on light; never harsh solid black on light themes or raw desaturated white). Use **one single continuous gliding label per detent** (scaled smoothly from resting `0.79x` to crisp `1.0x` active size as it enters center and fading out cleanly before screen edges) rather than a stationary crossfading `AnimatedContent` fighting gliding neighbor labels.
- **Shaders & Finishes**:
  - Keep Material 3 Expressive (`1.5.0`) visual language and atmospheric dock from `v2-card-engine-draft`.
  - Rethink `Fluid` shader: avoid blotchy FBM domain-warp camo; aim for clean, sculptural laminar liquid flow.
  - Rebuild `Fluted Glass` (previous 28-rib scanline look was too weak) and expand physical finishes well beyond 3 (test Anodized, Satin Matte, Brushed, Fluted Glass, Liquid Glass/Crystal, Frosted Pearl, and Micro-Weave on real OLED hardware and trim later if needed).
  - Card-face refinements from Astra's blind critique are deferred for selective review later rather than bundled automatically.
- **Explicit Card Back Rules**:
  - **Magnetic stripe (Locked: Spatial OKLab Tonal Satin)**: Must be present, ISO-proportioned (~19.4% height, 9.8%..29.2%), rendered directly in the unified AGSL shader from the card's spatial OKLab color field (`fieldLab`, pre-highlight) on both dark and light cards so multi-color presets (`Porcelain Pearl`, `Lavender Pearl`, `Velvet Dusk`, `Amethyst Flow`) flow visibly through the stripe with restrained brushed horizontal texture, subtle recessed channel depth, and flat diagonal grazing tilt sheen (never a cold blue-steel sheen, never desaturated grey mud, never a center vertical spotlight).
  - **CVV & PIN format (Locked: Left-Aligned Inline Row, vertically centered)**: Bare AGSL-engraved inline row (`CVV  •••    PIN  ••••`) left-aligned on the `24.dp` rail and vertically centered between the magnetic stripe and the bottom footer, with precision cap-height-centered mask pips, zero vertical divider (`|`), zero stacked tiny web-form labels, and zero etched countdown progress bar (quiet 15s auto-hide + haptic tap-to-reveal).
  - **No duplicate network logo on the back**: Drop the redundant `VISA`/network mark from the back face (already shown on the front; cleaner modern metal-card rear).
  - **No vertical divider (`|`) between CVV and PIN**: Rejected as jarring/web-widget-like. Separate security fields cleanly with space or layout, never a floating vertical stick.
  - **No countdown progress bar on the card face**: Rejected as breaking the physical card illusion. Auto-hide should happen cleanly without an etched loading bar under the digits.
  - **No cramped stacked web-form `CVV`/`PIN` labels**: Tiny all-caps micro-labels stacked above dots feel like cheap HTML inputs; security fields need genuine physical card typography and placement.
  - **Footer identity**: Keep `Issuer · Variant` (with the locked engraved dot) and emphasize the Cardholder Name more strongly.
  - **No security globe/emblem gimmick on the back**: Dropped to keep the back face focused on pure typography and the magnetic stripe.
  - **Zero glassmorphism or web-style boxes on Android**: Never put translucent frosted plates, bordered tables, or grey pill boxes on the back face. Material 3 Expressive is physical and solid, not fake CSS glass. All back text sits bare and AGSL-engraved directly on the card surface.
  - **No white paper signature strip**, **no Notes box**, **no glassmorphism form boxes**, **no filler `<hr>` dividers**.
  - Notes belong in the Detail screen below the card, never on the physical card face.
- **Shader & Surface Guardrails (Learned on OLED Hardware)**:
  - **Impossible to make ugly**: Every preset, shader, finish, and palette choice must stay smooth, continuous, and refined. Never allow arbitrary raw color-slot clashes or aggressive filters that destroy legibility.
  - **Zero smoky/cloudy FBM artifacts**: Never use high-amplitude FBM domain warping or sharp Gaussian cutoffs that make shaders like `Silk` (`Crimson`, `Midnight`) look low-resolution, muddy, or abruptly cut off. Keep color fields silky and continuous in OKLab space.
  - **Preserve `Pearl` & bold Metallic sheen**: Keep `Pearl` (`Lavender Pearl`, `Porcelain Pearl`) completely untouched from `02406ac`. Never apply a heavy low-knee highlight rolloff (like `knee = 0.78`) across light cards. Metallic sheen must keep its bright, punchy identity from `02406ac`, only slightly refining/narrowing overly wide white clipping without losing metallic punch.
  - **Finishes curation & honesty bar (Learned on Find X9)**:
    - Each finish must look genuinely pretty, realistic, and distinct across *arbitrary* cards in the Finish tab, not just when hidden inside one hand-tuned preset.
    - **`Weave` is the realism & identity benchmark**: It works everywhere because it acts as a true physical micro-surface texture reacting naturally to tilt, without painting fake graphic overlays or shifting card brightness.
    - **Avoid fake overlay traps**:
      - Never put ruler-straight sharp Photoshop gloss stripes on `Crystal` (looks fake on clean Mesh/Metallic cards).
      - Never put a wide bright white CSS inner-glow border on `Frosted` (the `26px` white frame is way too wide/heavy).
      - Never darken the card on `Satin Matte` (velvety smoothness should come from removing specular hotspots/grain, not dimming base brightness or heavy vignette).
      - Keep `Sunburst` subtle and refined (no harsh bright-white geometric pinwheel/propeller pinch behind the numbers on light or metallic cards).
    - Drop `Fluted` permanently; do not bring back vertical corrugated stripes.
  - **Shader differentiation bar (Learned on Find X9)**:
    - **Restraint over busy procedural CGI**: A payment card carries foreground typography and must feel quiet, refined, and materially honest (like `gradii.kshv.me` and Apple hardware). Reject busy, synthetic, "too much happening" effects like heavy folded `Silk` pleats, vertical `Aurora` light pillars, and busy marbled `Liquid` vortex swirls.
    - `Orbs` must read as soft, calm, diffused ambient color clouds, never bright reflective spotlights (no hot specular center core, gentler tilt drift so it doesn't feel like `Metallic`).
    - Earlier calm `02406ac` `Liquid` (`Crimson Liquid`) worked specifically because it was soft, low-frequency, and restrained, not high-contrast swirling marble.

---

## Rough / Open Areas (Expect Heavy Rework)

The following items are **strictly exploratory first drafts** and need substantial design and iteration directly on Android:

- **Card Surface, Shaders & Finishes**: OKLab AGSL shaders (`Mesh`, `Silk`, `Orbs`, `Fluid`, `Metallic`) and finishes (`Anodized Grain`, `Fluted Glass`, `Satin Matte`) need deep tuning on real OLED screens for physical slab weight, lighting, and contrast.
- **Presets & 24-Color Curated Palette**: Initial 24 swatches (4 groups: Neutrals & Metals, Deep Bases, Rich Mid-Tones, Luminous Highlights) and 10 presets are unvalidated on mobile; owner must inspect and tune them in practice.
- **Card Back Layout**: Current draft (`CVV | PIN` vertical-hairline lockup + micro-engraved holder/issuer + muted network mark) is a rough starting point and open to full rethinking.
- **Mobile Card Designer / Studio UX**: **TBD**. Must be designed natively for mobile Android from scratch (do NOT reuse the desktop prototype's split layout). Will be a signature highlight feature of the app.
- **Phase 2 Card Artworks**: Brand-inspired artworks for popular Indian card variants (stored cleanly via a sealed `CardAppearance` type so Phase 2 plugs in without refactoring).

---

## Active Overhaul Queue (Owner Review Before Color Stop Bar)

These 10 major areas must be addressed piece by piece (with zero regressions) before continuing to the Multi-Color Stop Bar and subsequent minor nitpicks:

1. **Typography refresh (#10)** *(Done: Host Grotesk Calibrated UI + Sora full Card Face)*: Replace overused `Plus Jakarta Sans` + `Inter` with a distinctive, non-generic variable font pairing (keeping clean open zeros and `tnum` tabular numerals on card faces).
2. **Card Front redesign (#2)** *(Done: Layout 3, Light `Engraved`, 3D height-field Dark engraving parked for now, 4-arc `19.dp` contactless mark, precision mask pips, crisp engraved `·` dot for both brand lockup and expiry-type)*: Elevate front face components (typography hierarchy, spacing, surface integration, metadata) beyond flat evenly-spaced flexbox bands.
3. **Card Back complete redesign (#1)** *(Done: unified AGSL face shader, Spatial OKLab Tonal magnetic stripe across dark/light cards, vertically centered left-aligned inline `CVV` & `PIN` with precision pips and silent 15s auto-hide, `12.5sp` cardholder name + `HDFC · Millennia` footer, zero duplicate network logo)*: Replace the current web-UI-feeling back layout with a solid, physical, tactile card rear face.
4. **Card Network Marks full rework** *(Done: 8 global + Indian authentic single-line horizontal vector logos including new `JCB` and `UnionPay` with `16..19` digit detection and unified reveal-stable grouping, crisp `-0.43u` miter-inset `RuPay` + `-1.35u` exact parallel-offset fused `AMEX`, Astra `networkFloor` local contrast AGSL engraving (`pow(textRatio, 0.77)` with a `3.6:1` soft floor capped at `pow(textRatio, 0.90)` and zero 2012 bevels), dual-tone overlapping depth on `Mastercard` and `RuPay`, per-network optical sizing + baseline alignment, and non-occluding M3E `ToggleButton` network picker rail collapsed by default)*: Rework all 8 global + Indian payment network logos (`Visa`, `Mastercard`, `RuPay`, `Amex`, `Diners Club`, `Discover`, `JCB`, `UnionPay`) using authentic official single-line horizontal vector logos only (never fake or substitute custom UI fonts for real brand marks).
5. **3D physical card thickness (#3)** *(Done: authentic `3.0.dp` ISO metal-card slab thickness via `48`-segment/corner `ConvexHull` extrusion with active face locked to `RenderNode.getMatrix()` and opposite face displaced by true per-vertex 3D perspective depth calibrated from `RenderNode`, shaded by `CARD_SLAB_EDGE_AGSL` high-contrast anisotropic studio reflections + clipped CNC 90-degree chamfer crease, cast shadow cleanly beneath the back-most plane, and livelier gyroscope/drag inspection tilt)*: Give the card visible slab edge thickness during flips and finger drag/tilt interactions instead of a zero-thickness 2D plane.
6. **Shader & Finish engine overhaul (#5, #6, #8)** *(Done: 8 curated physical finishes including new `Sunburst` and `Frosted` replacing `Fluted`, untouched `02406ac` `Pearl`, refined punchy light metallic sheen, 5 restrained shaders replacing `Silk` with architectural `Horizon`, calm diffused `Orbs`, and C-infinity chroma-preserving `mixOklab` / Bezier `paletteSample` for seamless `Liquid` blending)*:
   - Replaced `Fluted` with `Sunburst` (watch-dial radial micro-brushing + smooth rotating sheen) and added `Frosted` (multi-tap optical frost diffusion + acid-etched micro-frost texture) for 8 distinct finishes (`Anodized`, `Satin Matte`, `Brushed`, `Sunburst`, `Crystal`, `Frosted`, `Pearl`, `Weave`).
   - Kept `Pearl` 100% untouched from `02406ac` and kept light metallic sheen bold and punchy while slightly tightening the overly wide white core on light metals.
   - Replaced busy `Silk` with ultra-minimal architectural `Horizon`, kept quiet `Liquid` with C-infinity Bezier OKLab + shortest-arc chroma preservation (eliminating muddy dark boundaries on `Split` harmonies), softened `Orbs` into calm diffused color clouds, and kept taut 4-corner `Mesh` + sculptural `Metallic`.
7. **Material 3 Expressive compliance (#4)** *(Done: `MaterialTheme.motionScheme` helpers, Find X9 ColorOS O-Haptics micro-ticks on discrete taps, M3E `ToggleButton`s & `ButtonGroup` chrome in `StudioTopBar`/`HeroActionCluster`, `Colors` tab motion alignment, and the unified `160.dp` Calibrated Specimen Ruler for both `Shader` (`Cookie9Sided`) and `Finish` (`Cookie12Sided`) with OKLCH card-themed accents, minimal focal-wave ticks, bezel detent torque, single-layer gliding labels, and preview-calibrated AGSL finish specimens; `Presets` tab deferred to ground-up redesign in Step 8)*: Fix non-M3E controls across the studio, especially `Presets` and `Finish` tabs (replace hand-rolled pill rows and raw bordered boxes with genuine M3 Expressive components and motion).
8. **Presets expansion & Quick Remix rethink (#7, #9)**:
   - Expand preset coverage dramatically beyond 32 presets to span all 15 v1 hues, neutrals/metals, and rich multi-color combinations.
   - Completely rethink the Presets tab browsing architecture and replace the weak Quick Hue Remix bar with a far better approach.
9. **App-wide Text & Numeral Transitions Overhaul**:
   - Rework all text transform transitions across the entire app (e.g., finish/shader/preset title changes like `Crystal` -> `Pearl`, masked-to-revealed card numbers, CVV/PIN reveals, and action button labels) to replace current clunky text swaps with cohesive, fluid, showcase-worthy typography transitions.

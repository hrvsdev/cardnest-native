# Design Direction

Card Studio is being built first specifically to discover and crystallize CardNest's visual language, material physics, motion, and haptics on real OLED hardware. Once settled, that craft carries across Vault Lock, Wallet, Detail, Editor, and Settings.

## Taste & References

- `ui-feed.dev`: Material honesty, coherent single light source, physical depth.
- `mkdir.directory`: Typographic discipline, crisp hairlines, subtraction over clutter.
- `kshv.me`: Quiet dark restraint paired with deliberate tactile craft.
- `gradii.kshv.me`: Organic shader gradients and intuitive palette mixing.

Aim for Apple-level curation: make it hard to create an ugly card, and let restraint serve calm clarity. Prefer native Material 3 Expressive chrome where standard Android controls fit, and build bespoke tactile instruments where the interaction deserves it. Let the active card color its ambient surroundings subtly while keeping utility screens (like Settings) quiet and un-ornamented.

## Settled Card Choices

- **Custom slabs**: Cards render via Compose + AGSL shaders with real 3D slab depth and tilt-responsive lighting. Finishes act as physical surfaces reacting to light, not flat graphic overlays.
- **Clean front face**: Omit EMV chip and cardholder name on the front (cardholder lives on the back and Detail screen); keep notes off the card face entirely.
- **Stable digit slots**: Card numbers, expiry, CVV, and PIN use tabular numerals in fixed-width slots so masking/unmasking animates only the hidden characters without shifting trailing digits.
- **No outlines**: Never mark a selected card or stack with a border or rim. Show selection through size, spread, and position.
- **Preset strip and grid**: Swiping up opens the strip into a page of eight. The thumbnail fades to a trace that marks where the hero will land.
- **Hold-to-Fold**: Holding the strip, grid, or rail folds every family into a stack. The pointed stack grows upward from the shared baseline while its back cards swing across; the others keep their resting shape.
- **Light cards**: One soft shadow that ends before the buttons, plus a faint sheen on the lower edge.
- **Preset families**: Eight families of eight, each running light cards first and then dark. Dark cards avoid pale color stops, which the slab dims to gray or olive.
- **Card-colored chrome**: The room, dock, and buttons are computed from the card's colors, never picked per card, and grow stronger as the card does. Light cards with two clearly different colors carry both across the room and dock, while the dock tabs share one color between them.
- **Light card ink**: Text stays dark on light cards, tinted with one deep shade of the card when the card is colorful.
- **Hardware haptics**: Use `CardNestHaptics` (not stock `HapticFeedbackType.TextHandleMove`) and feel-test on the Oppo Find X9. ColorOS hides `VibratorInfo` primitives and amplitude control, so `CardNestHaptics.kt` routes short `createOneShot` pulses to O-Haptics micro-ticks. Pulses up to about 10 ms play a small tick and 20 ms ones a deeper knock, both scaled by amplitude. Picking and passing cards use the tick; entering a group, folding, flipping, reaching an end and resetting use the knock, in that rough order of strength. The system click is audible, so it is avoided. Read back what played with `adb shell dumpsys vibrator_manager`, but strength across the two kinds can only be compared by hand.

## Settled Wallet Choices

- **Stack**: One card is open in a fixed place. Older cards show as strips above it, newer ones as strips below, newest at the bottom near the thumb. The oldest recede at the top, smaller and fainter. A resting strip above the search pill is whole, never cutting a name in half.
- **Swipe**: Anywhere on the stack, a small swipe opens exactly the next card and a harder flick passes more. It works on the stack, not on the card under the finger. Tapping a strip opens that card, and the cards between move as one block.
- **Motion**: The whole stack flows at one speed, with opening eased in on top. When one card starts or stops much faster than the rest, the stack feels unnatural whatever the spring. Long flicks share the opening between neighbors. One card settles without a bounce, and any give at a stop or an end moves the stack as one piece.
- **Room**: It stays dark or light with the phone's theme and takes hue and colorfulness from the open card, never lightness. Studio still follows the card's own lightness.
- **Shadows**: Each card is shaded only where the next one rests on it, plus one soft shadow under the open card. A shadow around every card adds up to a dirty halo.
- **Search pill**: One centered floating pill with Add set into its end. It never hides, both parts change shape together when either is pressed, and a swipe may begin on it. A card behind it shows a little above it, so their edges never line up. Lock and Settings live in the header.
- **Bottom edge**: Cards blur mildly and sink into a veil that leans towards the pill's own color, about equally strong in light and dark, so the pill suits any card behind it. Never a dark band.
- **Search**: Opens in place: the pill widens and rises with the keyboard, Add turns into Close, and the open card folds into the stack. Cards that do not match tuck behind the ones that do or sink behind the pill, and a single match shows its whole face. A card already moving never stops when another letter is typed. Tapping a result opens it in its usual place and clears the search. With nothing typed, a swipe leaves the search and moves the stack.
- **Empty Wallet**: A blank card stands in a pocket and is pulled out to add the first one. A tap only makes it hop and fall back in. Obsidian in the dark, Rose Gold in the light, with "Add Card" set in the card's own type. Import Backup is quiet text on the pocket, and the headline says why there is no sign-up.
- **Pulling the card**: It is heavy and follows the finger from the first moment, never in steps, which read as lag. One flick is not enough: it lets go only when it is all the way out, and falls back in if it is released before that. Every tick that is felt also gives the card a small shudder. Constant shaking looks unnatural.
- **The card's flight**: Out of the pocket it bursts with light, spins once and comes to rest at the top to be written on. Once saved it spins again and lands in its place in the Wallet, on cards that rise from below, oldest first. Light needs something darker behind it to be seen, so the room takes on a deep tone of the card under the pull, and the wave of light from the landing clears it. A card opened with + deepens a light room briefly as it flies, for the same reason. The wave is there the moment the card lands and loses speed all the way through the room. The first card has the room to itself, so there it takes longer, with the same look. It has a front in light and dark alike: the card's sheen in the dark, white in the light. The cards it lands on are knocked down a little one after the other, wearing off up the stack. In a dark room the wave itself is lit in the card's sheen.
- **Pull hint**: Left alone, the card tugs itself up a little a few times until it is touched. No label, and no vibration while nobody holds it.
- **Writing on the card**: Details are typed straight onto a full-size card, which shows its own caret. It is never smaller than that, and small print is held 1.5 times nearer. The CVV turns it over, slowly and with a gentle start, and a turn once begun is always finished. It can also be turned by hand with a swipe either way, and typing goes on where it was on that side. The caret cuts what is typed into the card: it glides over a place, and what it leaves behind is there at once, bright for a moment like bare metal. With quick keys or a held backspace it flows on without stopping at each one. Digits keep one size however long the number is, and glide when a network groups them differently. When a long bank name reaches the edge of the screen, the card moves along under the caret. Characters never move, grow or fade, as an engraving cannot. Rolling them in is for showing a hidden number or CVV; with every key it is too much. There is no line of instructions; only a real problem shows a red line.
- **Dock under the card**: One solid piece that waits behind the keyboard, with one page at a time. Look is the Studio's own strip of presets. Details has what is left: what is printed on the card is written there after a tap, and only notes are written in the dock. The type is chosen in its row: all choices are shown until one is picked, which then stands alone until tapped. The dock is only as high as each page needs, and the card stays centered above it.
- **Adding with cards there**: The search pill itself flies up, grows and turns into the new card, whose surface spreads from the Add button. It is solid all the way, and takes on the card's color ahead of its surface, as a white pill reads as a second sheen. The others close up behind the new card while it is on its way: those above come down to it, and by half the way it covers all of them and goes on alone. None of them ever shows below it, and none waits at the top. Closing is one calm glide in which all of them fan out together. Setting them down one by one is a rush. Cards that fade over each other look ghostly, and cards dropping away or a second pocket coming up is too much.
- **Press feedback**: Buttons keep Material's own ripple and press shapes. Animating a button's shape by hand loses the ripple.

## Open Design Areas

- Detail checkout layout, and Vault Lock / Welcome screens.
- Confirming or revisiting `Sora` as the physical card-face typeface (`Host Grotesk` is settled for app UI chrome).

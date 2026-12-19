# AestheticDialogs — architecture

AestheticDialogs is a dialog design system built on the three-layer UI
architecture: **Component → Variant → Primitive → Tokens**. This document
explains what each layer owns, why the boundaries sit where they do, and which
decisions were made deliberately against the obvious alternative.

## 1. The layers

```
              ┌─────────────────────────────────────────┐
  your app    │  state  →  UI model  →  Component       │   public
              └───────────────────────────┬─────────────┘
                                          │  callbacks ↑
              ┌───────────────────────────▼─────────────┐
   library    │  Variant   (internal)                   │
              │  Primitive (internal)                   │
              │  Tokens / Theme                         │   public
              └─────────────────────────────────────────┘
```

### Component — the public API

One per dialog family, named `Aesthetic` + what it is:
`AestheticConfirmationDialog`, `AestheticAlertDialog`, `AestheticSelectionDialog`,
`AestheticContentDialog`, `AestheticInputDialog`, `AestheticFeedbackDialog`,
`AestheticProgressDialog`, `AestheticHeaderDialog`, `AestheticSheetDialog`,
`AestheticNotification` / `AestheticNotificationHost`.

Ten families, twenty variants — every one of them in a file of its own.

A component does three things and nothing else:

1. accepts a UI model,
2. dispatches exhaustively on it to pick a variant,
3. passes callbacks through.

Every component body in this library is a single `when`. If one grows a
condition, that condition belongs in a variant.

> **Naming note.** The article's convention is `DesignSystemName` +
> `ComponentName`, which would give `AestheticDialogsConfirmationDialog`. The
> prefix is shortened to `Aesthetic` because the full name stutters against the
> word "Dialog" that every component already ends with. The rule is kept, the
> stutter is not.

### Variant — the visual forms

Internal. A variant receives one subclass of a UI model, resolves its semantics
(a `DialogTone`, a `DialogActionEmphasis`) into raw values, and **initialises one
primitive**. Examples: `ConfirmationDialogDestructive`, `NotificationFilled`,
`SelectionDialogMultiple`.

**A variant initialises; it does not assemble.** It resolves two or three values
and calls a single primitive with them. It does not compose four primitives, does
not build slot lambdas, and does not carry a bag of resolved styles from one call
to the next — the moment it does, the drawing has moved up a layer and the same
decision starts being taken in several places. The shape to copy is
`ButtonPrimary` in the reference article: resolve colours, call the primitive,
stop.

**One variant, one file**, named after it: `NotificationFilled.kt`,
`FeedbackDialogGradient.kt`. Grouping siblings into a `…Variants.kt` file is how
`private` helpers appear that nobody decided to abstract — the two that are
genuinely shared, `SelectionSurface` and the presence/live-region lookups, have
files and names of their own.

Colour resolution lives beside the variants — `ActionColors`, `ToneStyling` —
never in the models and never in the primitives. That is what makes "the confirm
button is green in a success dialog" one rule instead of six. A lookup that no
variant owns — the presence dot's hue, the progress ring's — is not a variant and
does not sit in a `variants` package: those live in `utils/ColorExtensions.kt`.

**A variant is a form, not a paint.** `Filled` and `Gradient` are variants rather
than a `style` parameter, because the reference architecture selects a variant
from the UI model subclass and its own flagship example does exactly this for
`ButtonPrimary` / `ButtonSecondary`. What is *not* a variant is content: an emoji
in the leading slot and a timestamp at the trailing edge are fields, which is why
2.0's `Emoji` and `Emotion` collapsed into `Default` and `Gradient`.

### Primitive — the visual building blocks

Internal, stateless, raw parameters only: `Color`, `Dp`, `Shape`, `String`,
lambdas. A primitive never sees a UI model and never knows what it is rendering.

**A primitive draws, and may contain other primitives.** It is designed to be
usable on its own, so it takes however many parameters that requires — parameter
count is not a smell here, a hidden assembly in the layer above is. Each family
has one primitive that draws its whole surface and nests the shared ones:

| Family primitive | Draws |
|---|---|
| `ConfirmationPrimitive` | Mark, question, two answers |
| `AlertPrimitive` | Mark or caller icon, title, message, one or two actions |
| `ContentPrimitive` | Header, caller-owned content slot, action row |
| `InputPrimitive` | Title, text field, two answers |
| `SelectionPrimitive` | Title, search field, rows, the way out |
| `FeedbackPrimitive` / `FeedbackCompactPrimitive` | Centred mark, copy, single action; and the same in one row |
| `ProgressPrimitive` | The ring — spinning or filling — the copy, and at most a way to give up |
| `HeaderPrimitive` | Full-bleed band, then title, message and actions |
| `SheetPrimitive` | Docked on compact widths, centred once there is room; handle, copy, actions |
| `BannerPrimitive` | The banner card: mark, emoji, avatar, presence dot, copy, action, timestamp, close, edge bar |

They rest on the shared ones:

| Primitive | Owns |
|---|---|
| `DialogFramePrimitive` | The window, the scrim, the outside-tap layer, the adaptive width, the enter transition, the accessibility pane, and the "header and actions stay, content scrolls" layout |
| `DialogButtonPrimitive` / `DialogActionsPrimitive` / `DialogActionsRowPrimitive` | Buttons and the action row |
| `DialogHeaderPrimitive` / `DialogMessagePrimitive` | Title, mark, close affordance, body copy |
| `StatusBadgePrimitive` / `AestheticGlyph` | The drawn marks |
| `SelectionRowPrimitive` / `TextFieldPrimitive` | List rows and text entry |
| `BannerEdgeBarPrimitive` / `PresenceDotPrimitive` | The bar bonded to a banner's edge, and the availability dot |

**Where this deviates from the reference architecture:** the proof of concept puts
*every* primitive under its component. Here the family primitives do live there —
`components/confirmation/primitives/ConfirmationPrimitive.kt` — but the ones every
dialog shares stay in one `primitives` package. Duplicating `DialogFramePrimitive`
per component would reintroduce exactly the bug 1.x had: eight slightly different
dismiss behaviours.

### Tokens and theme — public, no exceptions

`AestheticPalette` (raw hues) is internal. Everything a component reads is
semantic: `AestheticDialogsTheme.colors.status.error.accent`, never `Red500`.
Spacing, radius, dimensions, elevation, typography, shapes and motion are all
tokens; a raw `dp` or `Color` literal inside `primitives/` or `variants/` is a
review failure.

## 2. Enforcement

The boundary is a compiler rule, not a convention:

1. `explicitApi()` on the library module — every public declaration is deliberate
   and every visibility is written down.
2. `internal` on every variant, every primitive and every styling resolver, so a
   consumer *cannot* import one.
3. The folder structure mirrors the layers 1:1, so a review can spot a violation
   by reading an import.
4. The binary-compatibility validator tracks the public API in `api/*.api`; a
   change to it shows up in the diff.

## 3. UI models

Sealed hierarchies of `@Immutable` data classes, one subclass per variant, no
lambdas, no `Dp`, no `Color`, no `FontWeight`. One rendering type is admitted:
`AlertDialogUiModel.Default.icon` takes an `ImageVector`, because an icon the
caller owns cannot be expressed any other way.

```kotlin
ConfirmationDialogUiModel.Destructive(
    title = "Delete this album?",
    message = "The 24 photos inside it will be deleted too.",
    confirmLabel = "Delete album",
    cancelLabel = "Keep it",
    isConfirming = uiState.isDeleting,
)
```

**Why no lambdas.** A model with a lambda in it is a new object on every
recomposition, cannot be compared, cannot be built in a mapper you unit-test, and
cannot be dropped into a preview. Callbacks are parameters.

**Where models were *not* used.** `AestheticContentDialog` takes a content slot as
a parameter, because a composable slot is not data. `AestheticInputDialog` takes
`onValueChange` alongside its confirm and cancel callbacks, because a text
field's edit callback is idiomatic Compose and folding it into anything else
would make the common case worse.

**Two shapes of action API, on purpose.** A confirmation encodes its two buttons
as `confirmLabel` and `cancelLabel`, because their roles are fixed and a caller
should not be able to make "cancel" the primary action. An alert and a content
dialog take `DialogAction` objects, because their actions genuinely vary
("Retry"/"Cancel", "Update now"/"Later", a single "Got it"). That is the design
system being opinionated where the answer is known and flexible where it is not —
not an inconsistency.

**One deliberate absence of `@Immutable`.** `SelectionDialogUiModel` holds a
`List`, which Compose cannot prove is immutable. It is not annotated, because
annotating it would be a promise the type system does not back. The cost is one
recomposition of the dialog when its parent recomposes; the rows are keyed by id
and skip individually. The library does not lie to the compiler to win a
benchmark.

## 4. Callbacks

A component exposes one callback per interaction, named after it:

```kotlin
@Composable
public fun AestheticConfirmationDialog(
    uiModel: ConfirmationDialogUiModel,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
)
```

`onCancel` (a decision) and `onDismiss` (a retreat) are separate because
analytics and "are you sure you want to leave" flows care about the difference.
Neither carries a default: callers that treat them alike pass the same lambda
twice, which is a choice on the page rather than one the library made for them.

**Why not a single typed signal.** 2.0 shipped one `onSignal: (Signal) -> Unit`
per component and an exhaustive `when` at every call site. It reads well in
isolation and it ages badly in a published library: adding an interaction means
adding a case to a public sealed hierarchy, which stops every consumer's `when`
from compiling. The same addition as a new parameter with a default costs them
nothing. Exhaustiveness was the argument for signals, and a parameter without a
default buys the same guarantee.

The rule stays what it always was underneath: the library reports what happened,
the caller decides what it means.

## 5. State ownership

| The library owns | You own |
|---|---|
| Rendering, layout, colour, motion | Whether the dialog is on screen |
| Accessibility semantics | What it says |
| The password reveal toggle (`rememberSaveable`) | The selected values, the text being typed |
| Retaining a banner for the length of its exit transition | Whether a tap changes the selection |
| The offset of a banner under a swiping finger | What a banner's action means |
| The auto-dismiss delay, and banners queued behind the one showing | Which banner comes next |

Every dialog is stateless. `AestheticConfirmationDialog` never dismisses itself;
it calls `onDismiss` and you remove it. The only state the library holds is
presentation state with no meaning outside the component, and each instance is
named in the table above.

**The consequence: modal dialogs have no exit transition of their own.** One
requires the library to keep the dialog composed after you have decided it is
gone, which means owning its visibility — the thing this architecture is built to
avoid. Removing a modal ends with the platform's short window fade, which the
library neither adds nor choreographs. Banners are different:
`AestheticNotificationHost` retains the last banner purely to draw it while it
slides away, which is presentation state and nothing more. `AestheticSheetHost`
makes the same bargain for a sheet, and draws its own scrim so the dim leaves with
the surface instead of lingering after it. That is why the loud motion lives on
banners and sheets, where it is honest.

`AestheticNotificationHost` owns one more thing: under
`NotificationQueuePolicy.Enqueue` it holds banners your state no longer names,
until the one on screen has finished leaving. That is the furthest the library
goes into caller territory, and it is deliberate — the alternative is what 2.0
did, which was to drop the second banner without telling anybody. The queue is
capped and the callbacks still reach you. Because your state can no longer take
a held banner away, the host retires it itself on the callback that ends it —
close, timer, swipe, body or action. `Replace` (the default) holds nothing: a
newcomer swaps in place, so a banner whose copy or progress changes updates
rather than leaving and arriving again.

## 6. Theming

```
library defaults  →  AestheticDialogsTheme(...)  →  the component's UI model
```

Three levels, each owning something different: the library owns defaults, the
theme owns the brand, the UI model owns the semantics of one dialog. There is no
per-instance colour or typography parameter — a dialog that needs its own palette
is a design decision, and design decisions belong in the theme.

Branding is done by copying a scheme, not implementing one:

```kotlin
AestheticDialogsTheme(
    colors = aestheticLightColors().copy(
        action = aestheticLightColors().action.copy(primary = BrandBlue),
    ),
    shapes = AestheticShapes(dialog = RoundedCornerShape(4.dp)),
) { … }
```

**Colour, type, shape and motion are themeable; spacing and dimensions are not.**
The first four express a brand. The last two express the structure of the
components themselves, and letting callers rewrite them would turn every dialog
into an untestable layout.

**No dynamic colour.** A design system exists so that a warning looks like a
warning; a wallpaper-derived palette cannot make that promise.

**The theme is optional.** Components resolve the light or dark scheme from the
system setting when no theme is present. Nothing crashes and nothing renders
light-on-light — but wrapping is still the only place branding can be applied.

## 7. Motion

Five duration and easing tokens on `AestheticMotion`, one enter transition for
modal dialogs, five `AestheticNotificationAnimation` values for banners. 1.x had
sixteen window animations including spin, windmill and split.

`AestheticMotion.enabled` is resolved from the platform animator duration scale,
so a user who turned animations off in accessibility settings gets instant
dialogs in every app that uses the library, without any of those apps plumbing
the setting through. When it is false, transitions collapse to a **cut**, not to
a shorter animation — that is what the setting actually asks for.

### The choreography

On top of the tokens sits one house style, the same in every dialog:

- **Cascade.** The surface fades and scales in; its parts follow in reading
  order — mark, title, body, actions — one 30ms beat apart, each fading in as it
  rises 8dp. `Modifier.revealOnEnter` does it from a layer, so an entrance never
  recomposes what it moves. Reveals must not nest: their fades multiply.
- **The written mark.** A status mark is drawn into its disc once the disc has
  arrived, by a pen moving at constant speed along the glyph's strokes in writing
  order. Banners get the same, so a banner that changes status in place writes
  its new mark.
- **The band.** A header band with no caller content draws a family of fine lines
  across itself, start edge first, then holds still.
- **Live fields.** A field entering an error shakes once, damped. Its helper line
  leaves before the error arrives — crossfaded, two sentences of different length
  overlap and read as neither — and the error is a polite live region. A button
  eases into its new colours when it becomes available, and its label leaves
  before its spinner arrives.

Nothing loops and nothing blocks input: the parts are in place within about
300ms, the last stroke is drawn within about 650ms, and every control takes
touches from its first frame. Every timing is
derived from `AestheticMotion` — durations, easing, the switch — so a theme that
changes the tokens changes the choreography with them. The beat, the rise and the
delay before a mark is written live in the internal `AestheticChoreography`:
`AestheticMotion` is a public data class, and a field added to it is a binary
break.

What the caller passes in — a band image, a rich content slot — is moved as one
block and never animated from the inside. The design system owns how its own
parts arrive, not how yours do.

## 8. Adaptive layout

`DialogFramePrimitive` measures the window it was given and picks a width bucket:

| Available width | Dialog width |
|---|---|
| < 600dp | fill, minus a 24dp margin each side |
| 600–840dp | 480dp |
| ≥ 840dp | 560dp |

The question asked is "how much space is there", never "is this a tablet". A
phone in landscape, a half-open foldable and a freeform desktop window all answer
the first question correctly and the second one wrong. The rule is a pure
function and is unit-tested in `AdaptiveWidthTest`.

Height is bounded by the window; the header and action row stay pinned while the
content region scrolls, so a 200% font scale never pushes the confirm button off
screen. A hairline marks each edge of the region while there is content beyond
it, so a line cut off above the actions does not read as the end of the text.

The dialog window covers the whole screen and lays the surface out inside the
safe-drawing insets — system bars, cutout and keyboard. A window the size of the
surface would cut its shadow off along the bottom edge. The cost is that the
platform never sees a tap outside the surface, so the frame catches its own with
a layer behind it.

The two actions sit side by side in equal halves while both labels fit their
half on one line, and stack at full width — confirming action on top — as soon
as one would wrap. Large font sizes and long translations reach that point
first; a label broken across two lines inside a pill reads as two buttons.

In the dark scheme a shadow disappears into the scrim, so surfaces carry a
hairline border instead.

## 9. Accessibility

Built in, not bolted on:

- every modal dialog sets `paneTitle` and `isTraversalGroup`, so screen readers
  announce it and keep traversal inside it;
- titles are marked as headings;
- banners are live regions — `Assertive` for errors, `Polite` for everything
  else, which is the one accessibility decision the library makes for you,
  because getting it wrong is invisible to a sighted developer;
- selection rows carry the selection semantics for the whole row
  (`selectable`/`toggleable` with `Role`), so TalkBack announces
  "Français, radio button, selected" once instead of an unlabelled control next
  to unrelated text;
- every interactive target is at least 48dp;
- all type is in `sp` and all layouts survive a 200% font scale;
- the input dialog moves focus to its field on open, so the keyboard and the
  accessibility focus both land where the user needs them;
- status colour is never the only carrier of meaning: every tone has a distinct
  drawn mark as well as a hue.

**Contrast.** In both shipped schemes every `Tone.accent` clears 4.5:1 against its
surface, so accent-coloured banner titles are readable. Modal dialog titles still
use `content.primary`: a caller who overrides an accent should not be able to
make a title unreadable, and the modal already carries its tone in a large badge.

## 10. Testing

Three layers, each answering a different question:

| Kind | Question | Where |
|---|---|---|
| Unit | Is the rule right? | `AdaptiveWidthTest`, `TokenSemanticsTest` |
| Interaction | Does the gesture reach the right callback, and is the semantics tree correct? | `ConfirmationDialogTest`, `SelectionDialogTest`, `InputDialogTest`, `NotificationHostTest` |
| Screenshot | Did it stop looking right? | `DialogScreenshotTest` |

The screenshot suite is deliberately narrow: one representative state per
component, in both themes, plus the states that break layouts. Every variant
times every tone times every theme times every font scale is four hundred images
nobody reviews and a diff everybody approves without looking.

## 11. Dependencies

`api` is reserved for types that appear in a public signature: the Compose
runtime, `ui`, `ui-graphics`, `ui-text` and `foundation`. **Material 3 is
`implementation`** — it powers the internal primitives but never appears in an
AestheticDialogs signature, so nothing forces you to write Material code to use
this library. It remains a transitive runtime dependency: it takes part in
version resolution and it ships in your APK, like any other `implementation`
dependency. `AestheticColors.withBrand` takes plain `Color`s for
exactly that reason: taking a Material `ColorScheme` would have been one line
shorter at the call site and would have dragged Material 3 into the public API.

### The library does not install a `MaterialTheme`

`AestheticDialogsTheme` provides four CompositionLocals and nothing else.

An earlier revision bridged the Aesthetic palette into a `MaterialTheme` there,
so the internal Material primitives would inherit the right colours. It worked,
and it was wrong: the composable is documented as something you wrap around an
application, so it was replacing the host's colour scheme and type scale for that
entire subtree — including the host's own components, and including whatever a
caller passed into `AestheticContentDialog`. A library may style what it draws;
it may not restyle the application that embeds it.

The three Material components that actually need colours — `OutlinedTextField`,
`Checkbox`, `RadioButton` — are passed them explicitly, and both `Surface`s state
their `contentColor` rather than deriving it from a scheme. The guarantee is
covered by `ThemeIsolationTest`.

The library ships **no icon dependency and no drawable resources**. Every mark is
geometry on a unit square (`AestheticGlyph`), which is why a consumer does not
inherit a few thousand vector assets for the four marks a dialog needs, and why
the marks scale to any size without a density bucket.

## 12. Adding something

A new variant of an existing component:

1. add a subclass to the sealed UI model,
2. write the internal variant **in its own file**, named after it — it resolves
   the model into values and initialises the family primitive,
3. add the branch to the component's `when` — the compiler will insist,
4. add previews, a catalog entry and a gallery case,
5. run `./gradlew apiDump` and commit the API change.

If the variant needs the family primitive to draw something new, the parameter
goes on the primitive. If it needs to *assemble* something the primitive cannot
draw, that is the signal the primitive is missing a parameter — not that the
variant should compose.

A new component: copy the shape of `components/alert` (the smallest complete
example) — a model, one variant per form, one primitive under
`primitives/`, and a component whose body is a single `when`.

## 13. Trade-offs, taken knowingly

**Boilerplate.** Four artifacts per component — model, variant, component,
previews — for what a single composable could express. Paid because the four are
what let a visual change stop at the variant and a behavioural change stop at the
screen.

**No exit transition of its own on a modal dialog.** Explained in §5. The
alternative is the library owning visibility, which costs more than the animation
is worth; the platform's window fade is what remains.

**At most two actions per dialog.** Three-button dialogs force a stacking decision
at every width, and a dialog with three choices is usually a menu wearing a
dialog's clothes.

**`AestheticContentDialog` is an escape hatch.** Someone will use it to bypass the
design system. It is still the right call: without it they would reach for a raw
`Dialog {}` and lose the frame, the insets, the adaptive width and the
accessibility pane as well.

**No Material You.** Explained in §6. Some teams will want it; they can pass their
own scheme to `AestheticDialogsTheme`.

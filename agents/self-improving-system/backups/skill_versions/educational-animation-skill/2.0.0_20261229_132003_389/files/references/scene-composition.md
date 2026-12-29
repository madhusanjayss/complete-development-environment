# Scene Composition & Spatial Layout Rules

All scenes render on a logical **`1280×720` (16:9)** coordinate system inside `#000000` black space with a `48px` outer safe margin (`x: 48..1232`, `y: 48..672`). Reserve the top band (`y: 36..108`) for Level-1/Level-2 titles so diagrams stay cleanly anchored within `y: 120..660`.

## The 5 Core Layout Archetypes

Select the archetype that matches each scene's teaching objective:

### 1. Single-Focus Center Stage
- **Use for:** Hooks, isolated entity assembly, taxonomy collapse, iconic pivots, formula/URL/bit-field dissection, closing card.
- **Coordinates:** Focal diagram centered at `(640, 390)`; title centered at `(640, 68)`.
- **Density Rule:** Maximum 1 primary focal assembly + up to 3–4 callout annotations visible simultaneously.

### 2. 50/50 Comparative Split
- **Use for:** Binary taxonomies (`Independent` vs. `Cooperating`) and introducing competing models (`Model A` vs. `Model B`).
- **Coordinates:**
  - Centered Level-1 Gold Title at `(640, 64)`.
  - Dashed vertical divider `#555555` (`stroke-dasharray: 8 8`) from `(640, 125)` to `(640, 650)`.
  - Left column center `x = 340`; Right column center `x = 940`.
- **Signature Collapse:** Fade out the non-target side and translate the surviving side smoothly toward center when narrowing focus.

### 3. 38/62 Dual-View Mental Model
- **Use for:** Binding an abstract logical topology to its underlying physical/internal data structure in real time.
- **Coordinates:**
  - Dashed vertical divider `#555555` at `x = 486` (`38%` of `1280`), spanning `y: 115..665`.
  - Left zone (`x: 48..466`): Scaled logical node/link diagram (`scale ~0.72`).
  - Right zone (`x: 510..1232`): Vertical memory/resource column (`x ≈ 600..820`) + dynamic curly braces (`x ≈ 840`) + ownership labels (`x ≈ 875..1210`).

### 4. Swimlane Architecture
- **Use for:** Privilege boundaries, mediator interception, access control, syscall/API mediation, shared-region attachment.
- **Coordinates:**
  - Left actor icons/circles at `x = 135`, evenly spaced vertically (`y = 225, 420, 575`).
  - Horizontal gradient swimlanes spanning `x = 135` to `x = 760`.
  - Center vertical mediator/barrier pill (`Operating System`, `Firewall`, `MMU`) at `x = 420..495` (can expand into a live call display box during active mediation).
  - Right vertical resource column at `x = 760..920`, curly braces at `x = 935`, labels at `x = 965..1230`.

### 5. 33/67 Icon + Sequence Comparison
- **Use for:** Final performance/overhead trade-off proofs comparing 2+ mechanisms via identical timeline metrics.
- **Coordinates:**
  - Left zone (`x: 48..420`): Model title + iconic geometric glyph established earlier in the video.
  - Right zone (`x: 440..1232`): 3-column UML sequence diagram:
    - Actor headers (`y = 140..185`) at `x = 540` (Actor A), `x = 830` (Actor B), `x = 1120` (Mediator/System).
    - Vertical white lifelines from `y = 185` to `y = 655`.
    - Sequential horizontal call arrows descending in `58–68px` vertical steps with synced labels positioned `10px` above each shaft.

## Information Density & Placement Rules

- **Whitespace Target:** Keep at least `40%` of the `1280×720` stage pure `#000000` black at all times.
- **No Overlapping Text:** Every annotation must have a dedicated clearance lane. When zooming or reframing, scale labels proportionally or cross-fade concise abbreviations.
- **Caption Separation:** Render spoken narration captions in a dedicated fixed HTML bar *below* the `16:9` SVG stage—never overlaid on top of diagrams where they might collide with bottom curly brackets or actor pills.
- **Transition Selection Matrix:**
  - Same entities, deeper detail → **Camera Zoom / Reframe** or **FLIP Morph**.
  - Same layout, evolved concept → **Highlight + Label Cross-Fade**.
  - Scope jump (local → distributed, abstract → hardware) → **3D Y-Axis Card Flip**.
  - Distinct chapter boundary → **Clean Opacity Fade (`350ms`) through `#000000`**.

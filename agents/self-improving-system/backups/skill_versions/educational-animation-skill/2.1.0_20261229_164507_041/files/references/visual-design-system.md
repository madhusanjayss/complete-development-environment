# Visual Design System

This specification encodes the exact permanent visual language extracted from the reference educational animation. Every new project must implement these tokens verbatim.

## 1. Canvas & Surface Tokens

| Token | Value | Usage |
| :--- | :--- | :--- |
| `--bg-canvas` | `#000000` | Primary full-bleed animation stage background (mandatory across all instructional scenes). |
| `--bg-surface` | `#1d1d1d` (range `#1C1C1C`–`#262626`) | Flat charcoal interiors for unallocated memory slots, register panels, and dark component wells. |
| `--bg-surface-border` | `#ffffff` | Crisp wireframes for memory columns, array cell borders, curly braces, and UML lifelines. |
| `--divider-muted` | `#555555` | Dashed vertical split-screen dividers (`stroke-dasharray: 8 8`) and subtle lane separators. |

**Strict Flatness Rule:** Never apply `box-shadow`, `drop-shadow()`, `feGaussianBlur` glow filters, textured backgrounds, or decorative gradients. Visual depth is created solely via translucent fills and directional ownership swimlanes.

## 2. Semantic Color Palette

Colors communicate **functional roles**, not aesthetic variety. Assign domain entities to roles at storyboard start and preserve assignments across every scene.

| Semantic Role | CSS Token (Stroke / Fill) | Exact Value | Reference Usage & Generalization |
| :--- | :--- | :--- | :--- |
| **Actor A / Primary Context** | `--role-primary-stroke` / `--role-primary-fill` | `#D93838` / `rgba(185, 28, 28, 0.24)` | Process 1 / Process B / active execution boundary / error or termination highlight. |
| **Actor B / Peer Entity** | `--role-secondary-stroke` / `--role-secondary-fill` | `#6E8FB8` / `rgba(74, 120, 180, 0.22)` | Process 2 / Process A / peer node / secondary address space. |
| **Mediator / System / Major Anchor** | `--role-system-stroke` / `--role-system-fill` / `--role-title-gold` | `#E2A829` / `rgba(175, 125, 15, 0.28)` / `#F5A623` | OS / Kernel / Syscall arrows / Logic links / Focus callouts / Level-1 uppercase titles. |
| **Category / Entity C / Success** | `--role-tertiary-stroke` / `--role-tertiary-fill` | `#8DC63F` (alt `#A0C868`) / `rgba(110, 165, 45, 0.20)` | Taxonomy headers (`Independent`, `Cooperating`), third peer node (`C`), valid/matched states. |
| **Composite Zone A** | `--role-blend-a` | `#3E3BB8` | First entity's mapped physical memory/resource block. |
| **Composite Zone B** | `--role-blend-b` | `#A4249C` | Second entity's mapped physical memory/resource block. |
| **Overlap / Shared Zone** | `--role-blend-overlap` | `#5D2EA6` (with `#FFFFFF` border) | Intersecting resource region shared by Zone A and Zone B. |
| **Active Segment / Barrier** | `--role-accent-orange` | `#D96B27` (dark alt `#9C4A1A`) | `TEXT`/`DATA` blocks, OS enforcement barrier pill, renderer cards, URL/bit brackets. |
| **Host Container Accent** | `--role-container-teal` | `#0B465A` | Outer host/browser/parent subsystem container wrapping child modules. |
| **Text Hierarchy** | `--text-primary` / `--text-secondary` / `--text-muted` | `#FFFFFF` / `#CFCFCF` / `#8A8A8A` | Primary labels, supporting bullets/captions, subtle annotations. |

## 3. Typography & 4-Tier Hierarchy

- **Primary Font Stack:** `'JetBrains Mono', 'Fira Code', 'Consolas', 'Courier New', monospace` for all stage titles, diagram nodes, code blocks, binary values, memory segments, and syscall labels.
- **Secondary Font Stack:** `'Inter', system-ui, -apple-system, sans-serif` permitted *only* for the external narration caption bar and playback HUD controls.
- **Exclude Channel Branding Fonts:** Do not reproduce the reference video's retro pixel-art intro sting font (`Core Dumped`) in educational scenes.

| Tier | Logical Size (`1280×720`) | Weight & Case | Color | Placement & Role |
| :--- | :--- | :--- | :--- | :--- |
| **Level 1 (Section Anchor)** | `48–56px` | `700` Bold, UPPERCASE | `#F5A623` (Amber Gold) | Centered top (`y ≈ 64px`), anchors major conceptual sections. |
| **Level 2 (Topic / Category Header)** | `32–38px` | `600` SemiBold, Title Case | `#FFFFFF` or `#8DC63F` | Centered top (`y ≈ 60px`) or split-column header. |
| **Level 3 (Node & Block Labels)** | `20–26px` | `600` SemiBold | `#FFFFFF` | Dead-centered inside circles, memory blocks, or sequence headers. |
| **Level 4 (Annotations, Calls & Bits)** | `14–18px` | `400–500` Regular | `#FFFFFF` / `#CFCFCF` | Arrow labels (`connect(B)`), brace captions, binary strings (`01100100`), code tokens. |

## 4. Geometry, Strokes & Radii

- **Stroke Widths:**
  - `1.5px`: Curly braces (`}`), dashed lane dividers, minor structural guides, thought-cloud outlines.
  - `2.0px`: Standard entity circles, memory columns, pills, sequence lifelines, container frames.
  - `2.5px`: Active call arrows, focus highlight boxes, emphasized shared-region borders.
- **Corner Radii (`rx` / `ry`):**
  - `0px`: Strict hardware/memory partitions, horizontal byte/array cells, register rows.
  - `8px`: System mediator pills (`Operating System`), UML actor header boxes, code highlight frames.
  - `14–20px`: Large context enclosures (process boundary, computer/host chassis, subsystem cards).

## 5. Signature Visual Metaphors

1. **Vertical Resource Column + Curly Braces:** Tall rectangular column segmented horizontally with flat blocks; crisp white SVG curly braces (`}`) along the right margin dynamically span ownership ranges.
2. **Horizontal Ownership Swimlanes:** Horizontal linear gradients (`rgba(roleColor, 0.22)` at actor icon → `rgba(roleColor, 0.02)` at column edge) visually linking an entity on the left directly to its allocated slice on the right.
3. **Abstract Circle ↔ Concrete Icon Swap:** Use clean labeled circles (`P1`, `A`, `S`) while teaching structural rules; swap to recognizable domain icons only when grounding real-world examples.
4. **Pastel Thought Clouds:** Soft low-contrast cloud callouts holding type signatures or internal assumptions (e.g., `i8[]`, `u32[]`) to contrast *what an entity assumes* against *raw underlying state*.
5. **Iconic Dual Glyphs:** Minimal 2-node emblems (overlapping Venn circles vs. separated arrow-linked nodes) established early and reused in later scenes as visual anchors.
6. **UML Sequence Lifelines:** Top color-coded actor headers, vertical white dashed/solid lifelines, narrow activation bars, solid amber call arrows, dashed return arrows, and white local self-call loops.

## 6. Spacing & Grid Discipline

- Operate on an explicit `1280×720` SVG coordinate grid with `48px` outer safe margins (`x: 48..1232`, `y: 48..672`).
- Maintain a minimum `16px` gap between any label and adjacent stroke/brace so text never intersects vector geometry.
- Center all node labels with `text-anchor="middle"` and `dominant-baseline="central"`.

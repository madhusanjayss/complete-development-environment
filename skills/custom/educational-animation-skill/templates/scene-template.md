# Scene Specification Template

## Scene Header
- **Scene ID:** `sXX-kebab-name`
- **Scene Title:** `[Title Displayed in HUD]`
- **Layout Archetype:** `[Center Stage | 50/50 Split | 38/62 Dual-View | Swimlane | 33/67 Icon + Sequence]`
- **Background:** `#000000` (Fixed)
- **Total Duration:** `[e.g., 14500ms]`
- **Transition to Next Scene:** `[fade | morph | camera | flipY]`

## Content & Coordinates (`1280×720`)
- **Displayed Text:**
  - L1/L2 Title: `"[Text]"` at `(640, 64)`
  - Node / Block Labels: `...`
  - Call / Bracket Annotations: `...`
- **Visual Objects & Initial Positions:**
  - `objA`: `[Component type, semantic role, initial x/y/w/h or cx/cy/r, initial opacity]`
  - `objB`: `[...]`

## Narration & Animation Cue Sheet

| Timestamp | Duration | Easing | Target | Action / Visual Behavior | Synced Narration Caption |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `0ms` | `350ms` | `enter` | `titleEl` | Fade in L2 header | "[Opening sentence]" |
| `500ms` | `600ms` | `enter` | `arrowAB` | Stroke-trace + synced label clip-reveal | "[Action sentence]" |
| `1300ms` | `900ms` | `camera` | `stageSvg` | Reframe viewBox to reveal right column | "[Dual-view reveal]" |
| `2200ms` | `2500ms` | `static` | `stage` | Comprehension hold (zero motion) | "[Elaboration]" |

## Exit Behavior
- [Specify which elements dissolve, cross-fade, or remain anchored for continuity into the next scene.]

---

## JavaScript Scene Module Skeleton

```javascript
// scenes/sXX-kebab-name.js (or registered inside script.js)
export function createSceneXX({ AnimOps, DiagramKit, EASING }) {
  return {
    id: 'sXX-kebab-name',
    title: 'Scene Title',
    duration: 14500,
    transition: 'fade', // 'fade' | 'flipY' | 'morph'
    setup(ctx) {
      const { layers, svg, setCaption } = ctx;

      // 1. Construct initial hidden/resting SVG geometry via DiagramKit
      const title = DiagramKit.createText(layers.ui, {
        x: 640, y: 64, text: 'Topic Header', cls: 'text-l2', opacity: 0
      });

      // 2. Return deterministic timeline cues + optional per-frame physics hook
      return {
        cues: [
          { at: 0, duration: 0, onStart: () => setCaption('Opening narration beat.') },
          AnimOps.fadeElement(title, 0, 1, 0, 350),
          // Additional AnimOps cues...
        ],
        onFrame: null, // Optional: (dtMs, elapsedMs) => {}
        onExit: () => {} // Optional custom cleanup
      };
    }
  };
}
```

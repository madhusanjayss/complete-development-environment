# Example Scene: Synchronized Dual-View (CPU Instruction Pipelining — Data Hazard)

This example applies the extracted **38/62 Dual-View Mental Model** and **Failure-First** rules to a completely new topic: **CPU Instruction Pipelining (RAW Data Hazard)**.

## Scene Specification
- **Scene ID:** `s04-raw-hazard-dual-view`
- **Scene Title:** `4. Why Pipelines Stall: Read-After-Write (RAW) Hazard`
- **Layout Archetype:** `38/62 Dual-View Mental Model` (Left: Assembly program stream; Right: Live 5-stage pipeline stages + Register File column with curly brace).
- **Color-Role Assignment:**
  - Crimson Red (`--role-primary`): Instruction `I1` (`ADD R1, R2, R3`) — Producer writing `R1`.
  - Slate Blue (`--role-secondary`): Instruction `I2` (`SUB R4, R1, R5`) — Consumer reading `R1`.
  - Amber Gold (`--role-system`): Pipeline stages (`IF | ID | EX | MEM | WB`) & hazard warning box.
- **Teaching Objective:** Visually prove *why* `I2` reads a stale value from `R1` when `I1` has not yet reached the `WB` (Write-Back) stage.
- **Duration:** `13000ms` | **Transition Out:** `morph` (adds amber forwarding bypass wire in Scene 5).

## Working JavaScript Implementation (`createScene`)

```javascript
function createScene04RawHazard({ AnimOps, DiagramKit, EASING }) {
  return {
    id: 's04-raw-hazard-dual-view',
    title: '4. RAW Data Hazard',
    duration: 13000,
    transition: 'fade',
    setup(ctx) {
      const { layers, setCaption } = ctx;

      // L2 Section Header
      const title = DiagramKit.createText(layers.ui, {
        x: 640, y: 58, text: 'Data Hazard: Read-After-Write (RAW)', cls: 'text-l2', opacity: 0
      });

      // 38/62 Vertical Dashed Split Divider (x = 486)
      const divider = DiagramKit.createLine(layers.bg, {
        x1: 486, y1: 112, x2: 486, y2: 660, cls: 'divider-dashed', opacity: 0
      });

      // LEFT ZONE (38%): Logical Assembly Instructions
      const codeHeader = DiagramKit.createText(layers.main, {
        x: 265, y: 150, text: 'Program Order', cls: 'text-l3', opacity: 0
      });
      const inst1 = DiagramKit.createPill(layers.main, {
        x: 80, y: 205, w: 370, h: 64, label: 'I1: ADD R1, R2, R3', role: 'primary', opacity: 0
      });
      const inst2 = DiagramKit.createPill(layers.main, {
        x: 80, y: 315, w: 370, h: 64, label: 'I2: SUB R4, R1, R5', role: 'secondary', opacity: 0
      });

      // Dependency arrow linking R1 write -> R1 read
      const depPath = DiagramKit.createPath(layers.fx, {
        d: 'M 205 269 L 205 315', stroke: 'var(--role-system-stroke)',
        strokeWidth: 2.5, markerEnd: 'url(#arrow-gold)'
      });
      const depLabel = DiagramKit.createText(layers.fx, {
        x: 288, y: 294, text: 'depends on R1', cls: 'text-l4', fill: 'var(--role-title-gold)', opacity: 0
      });

      // RIGHT ZONE (62%): 5-Stage Pipeline + Register File Column
      const stages = ['IF', 'ID', 'EX', 'MEM', 'WB'];
      const stageBoxes = stages.map((st, i) =>
        DiagramKit.createRectBox(layers.main, {
          x: 525 + i * 136, y: 185, w: 118, h: 72, label: st, role: 'system', rx: 8, opacity: 0
        })
      );

      // Register File Memory Column below pipeline
      const regCol = DiagramKit.createMemoryColumn(layers.main, {
        x: 760, y: 390, w: 190, h: 210, title: 'Register File',
        segments: [
          { label: 'R1 = 10 (OLD)', height: 70, role: 'surface' },
          { label: 'R2 = 25',       height: 70, role: 'surface' },
          { label: 'R3 = 15',       height: 70, role: 'surface' }
        ],
        opacity: 0
      });

      // Moving Instruction Tokens inside Pipeline
      const tok1 = DiagramKit.createPill(layers.fx, {
        x: 540, y: 278, w: 88, h: 38, label: 'I1', role: 'primary', opacity: 0
      });
      const tok2 = DiagramKit.createPill(layers.fx, {
        x: 540, y: 278, w: 88, h: 38, label: 'I2', role: 'secondary', opacity: 0
      });

      // Stale Read Arrow from Register File R1 up to ID stage (where I2 decodes)
      const readPath = DiagramKit.createPath(layers.fx, {
        d: 'M 760 425 L 720 425 L 720 318', stroke: 'var(--role-primary-stroke)',
        strokeWidth: 2.5, markerEnd: 'url(#arrow-red)'
      });

      // Thought Bubble showing I2's broken assumption
      const thought = DiagramKit.createThoughtBubble(layers.fx, {
        x: 615, y: 495, text: 'Reads R1=10 (Expected 40!)', tint: 'primary', opacity: 0
      });

      // Focus Highlight Box around I1 still in EX (not WB yet)
      const hazardBox = DiagramKit.createFocusBox(layers.fx, {
        x: 787, y: 175, w: 138, h: 152, color: 'var(--role-primary-stroke)'
      });

      return {
        cues: [
          { at: 0, duration: 0, onStart: () => setCaption('Watch what happens when two back-to-back instructions share register R1.') },
          AnimOps.fadeElement(title, 0, 1, 0, 350),
          AnimOps.fadeElement(divider, 0, 1, 200, 400),
          AnimOps.fadeElement(codeHeader, 0, 1, 300, 350),
          AnimOps.fadeElement(inst1, 0, 1, 500, 350),
          AnimOps.fadeElement(inst2, 0, 1, 800, 350),
          AnimOps.drawLine(depPath, 1200, 500, { labelEl: depLabel }),

          // Reveal right-side physical pipeline & register file progressively
          { at: 2000, duration: 0, onStart: () => setCaption('I1 calculates the new R1 = 40 in EX, but does not save it until Write-Back (WB).') },
          ...stageBoxes.map((box, i) => AnimOps.fadeElement(box, 0, 1, 2000 + i * 120, 350)),
          AnimOps.fadeElement(regCol.group, 0, 1, 2700, 400),

          // Cycle 1 -> 2 -> 3 synchronized token advance
          AnimOps.fadeElement(tok1, 0, 1, 3400, 300),
          AnimOps.moveObject(tok1, { x: 0, y: 0 }, { x: 136, y: 0 }, 3900, 650, EASING.camera),
          AnimOps.fadeElement(tok2, 0, 1, 4100, 300),

          // Cycle 3: I1 enters EX while I2 enters ID (the exact collision cycle)
          { at: 4800, duration: 0, onStart: () => setCaption('On Cycle 3, I1 is still in EX while I2 enters ID to read R1 from the Register File.') },
          AnimOps.moveObject(tok1, { x: 136, y: 0 }, { x: 272, y: 0 }, 4800, 750, EASING.camera),
          AnimOps.moveObject(tok2, { x: 0, y: 0 }, { x: 136, y: 0 }, 4800, 750, EASING.camera),

          // Failure-First visual proof: I2 pulls stale R1 = 10
          { at: 6000, duration: 0, onStart: () => setCaption('Because I1 has not reached WB yet, I2 reads the stale value 10 instead of 40—corrupting the result.') },
          AnimOps.drawLine(hazardBox, 6000, 500),
          AnimOps.drawLine(readPath, 6600, 600),
          AnimOps.fadeElement(thought, 0, 1, 7300, 400)
          // 7700ms -> 13000ms: Clean comprehension hold (zero idle motion)
        ]
      };
    }
  };
}
```

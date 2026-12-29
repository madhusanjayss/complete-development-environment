# TabVault — Selective Tab Session Manager

A Chrome Manifest V3 extension that lets you save selected open tabs as named sessions (for example, **1. Education**, **2. Entertainment**), reopen any session in a new Chrome window with one click, and review/save newly opened tabs when closing windows or restarting Chrome.

## Features

- **Numbered Sessions List** — Displays saved sessions like `1. Education`, `2. Entertainment`, etc. Click any session to open its tabs in a **new Chrome window** (preserving pinned tabs, active tab, and tab groups).
- **Selective Session Creation** — Click **+ New Session**, enter a name (or pick a quick chip like `Education`, `Entertainment`, `Work`), choose a color tag, and check only the open tabs you want to save.
- **Session Management** — Rename sessions, change colors, open individual tabs, remove tabs, add newly opened tabs, link an open window to a session, or delete sessions.
- **Live New-Tab Detection** — When a window is linked to a saved session, any new tab opened inside it is automatically tracked with a toolbar badge (`+1`, `+2`) and a prompt banner in the popup.
- **Close & Chrome Restart Review Prompt**:
  - **Window close**: When you close a window with unsaved changes or newly opened tabs (while Chrome stays open), TabVault immediately opens a review dialog asking whether to save the state and add the new tabs.
  - **Full Chrome quit**: Chrome does not allow extensions to block the OS quit button directly. TabVault continuously snapshots your tabs in the background and, on the next Chrome startup, automatically opens the review prompt asking whether to save your previous state and add any newly opened tabs.
  - **Before closing**: Use the **Save & Close Window** button inside the popup to review and save right before closing a window.
- **Settings & Backup** — Toggle prompts, tab group/pinned restoration, badge counter, and export/import JSON backups.
- **Light & Dark Mode** — Follows your system appearance automatically.

## How to Install (Developer Mode)

1. Open Google Chrome and navigate to `chrome://extensions/`.
2. Enable **Developer mode** using the toggle in the top-right corner.
3. Click **Load unpacked**.
4. Select the folder: `c:\Env Antigravity\tab-vault`.
5. Pin **TabVault** to the Chrome toolbar (click the puzzle-piece icon → pin icon).

## Project Structure

```text
tab-vault/
├── manifest.json                 # Manifest V3 config (tabs, tabGroups, storage)
├── icons/
│   ├── icon-16.png               # 16×16 toolbar icon
│   ├── icon-48.png               # 48×48 management icon
│   └── icon-128.png              # 128×128 store/detail icon
├── shared/
│   ├── storage.js                # Storage schema, diffing, CRUD & DOM helpers
│   └── theme.css                 # Shared Light/Dark design tokens & controls
├── background/
│   └── service-worker.js         # Live tab snapshotting, close/startup triggers
├── popup/
│   ├── popup.html / .css / .js   # Sessions list, create/edit session & settings UI
└── prompt/
    ├── prompt.html / .css / .js  # Save-state & new-tab review dialog window
```

// TabVault MV3 Background Service Worker
// Tracks open windows and session-linked tabs in chrome.storage.local (no persistent in-memory state).

import {
  appendTabsToSession,
  buildTabsSignature,
  computeTabDiff,
  createSession,
  generateId,
  getStore,
  getTabGroupsMap,
  isExtensionUrl,
  isIgnorableUrl,
  isRestorableUrl,
  normalizeUrl,
  serializeTab,
  updateSession,
} from '../shared/storage.js';

// Ephemeral in-process promise chain purely to prevent concurrent read-modify-write races
// during rapid bursts of tab events. All actual state is always read from chrome.storage.local.
let writeQueue = Promise.resolve();
function enqueue(task) {
  const next = writeQueue.then(task, task);
  writeQueue = next.catch((err) => console.error('TabVault queue error:', err));
  return next;
}

// ---------- Event Registrations (synchronous, top-level) ----------

chrome.runtime.onInstalled.addListener(() => {
  enqueue(async () => {
    const store = await getStore();
    await chrome.storage.local.set({ settings: store.settings });
    await rescanAllOpenWindows();
    await updateBadge();
  });
});

chrome.runtime.onStartup.addListener(() => {
  enqueue(handleBrowserStartup);
});

chrome.tabs.onCreated.addListener((tab) => {
  if (typeof tab.windowId === 'number') {
    enqueue(() => syncWindowSnapshot(tab.windowId));
  }
});

chrome.tabs.onUpdated.addListener((_tabId, changeInfo, tab) => {
  if (typeof tab.windowId !== 'number') return;
  if (
    changeInfo.url !== undefined ||
    changeInfo.title !== undefined ||
    changeInfo.favIconUrl !== undefined ||
    changeInfo.pinned !== undefined ||
    changeInfo.groupId !== undefined ||
    changeInfo.status === 'complete'
  ) {
    enqueue(() => syncWindowSnapshot(tab.windowId));
  }
});

chrome.tabs.onRemoved.addListener((_tabId, removeInfo) => {
  // CRITICAL: When a window is closing, DO NOT re-snapshot it — keep the full
  // pre-close tab snapshot intact so windows.onRemoved can prompt with every tab!
  if (removeInfo.isWindowClosing) return;
  if (typeof removeInfo.windowId === 'number') {
    enqueue(() => syncWindowSnapshot(removeInfo.windowId));
  }
});

chrome.tabs.onMoved.addListener((_tabId, moveInfo) => {
  enqueue(() => syncWindowSnapshot(moveInfo.windowId));
});

chrome.tabs.onAttached.addListener((_tabId, attachInfo) => {
  enqueue(() => syncWindowSnapshot(attachInfo.newWindowId));
});

chrome.tabs.onDetached.addListener((_tabId, detachInfo) => {
  enqueue(() => syncWindowSnapshot(detachInfo.oldWindowId));
});

chrome.tabs.onActivated.addListener(({ windowId }) => {
  enqueue(() => syncWindowSnapshot(windowId));
});

if (chrome.tabGroups?.onUpdated) {
  chrome.tabGroups.onUpdated.addListener((group) => {
    if (typeof group.windowId === 'number') {
      enqueue(() => syncWindowSnapshot(group.windowId));
    }
  });
}

if (chrome.tabGroups?.onRemoved) {
  chrome.tabGroups.onRemoved.addListener((group) => {
    if (typeof group.windowId === 'number') {
      enqueue(() => syncWindowSnapshot(group.windowId));
    }
  });
}

chrome.windows.onCreated.addListener((win) => {
  if (win.type === 'normal' && typeof win.id === 'number') {
    enqueue(() => syncWindowSnapshot(win.id));
  }
});

chrome.windows.onRemoved.addListener((windowId) => {
  enqueue(() => handleWindowRemoved(windowId));
});

chrome.runtime.onMessage.addListener((message, _sender, sendResponse) => {
  handleMessage(message)
    .then((result) => sendResponse({ ok: true, ...result }))
    .catch((err) => {
      console.error('TabVault message error:', message?.type, err);
      sendResponse({ ok: false, error: err?.message || String(err) });
    });
  return true; // keep channel open for async response
});

// ---------- Core Snapshot & Tracking Logic ----------

async function buildWindowSnapshot(windowId) {
  let win;
  try {
    win = await chrome.windows.get(windowId, { populate: true });
  } catch {
    return null;
  }
  if (!win || win.type !== 'normal') return null;

  const groupMap = await getTabGroupsMap(windowId);
  const rawTabs = (win.tabs || []).filter((t) => !isExtensionUrl(t.pendingUrl || t.url || ''));
  const serialized = rawTabs.map((t) => serializeTab(t, groupMap));
  return {
    windowId: win.id,
    windowState: win.state === 'maximized' ? 'maximized' : 'normal',
    tabs: serialized,
  };
}

async function syncWindowSnapshot(windowId) {
  const snap = await buildWindowSnapshot(windowId);
  const store = await getStore();
  const key = String(windowId);

  if (!snap) {
    // Window no longer exists or is non-normal
    return;
  }

  const prev = store.trackedWindows[key];
  let sessionId = prev?.sessionId || null;
  let sessionName = prev?.sessionName || null;
  let baselineTabs = Array.isArray(prev?.baselineTabs) ? prev.baselineTabs : [];

  if (sessionId) {
    const linkedSession = store.sessions.find((s) => s.id === sessionId);
    if (!linkedSession) {
      sessionId = null;
      sessionName = null;
      baselineTabs = [];
    } else {
      sessionName = linkedSession.name;
      baselineTabs = linkedSession.tabs || [];
    }
  }

  const diff = sessionId ? computeTabDiff(baselineTabs, snap.tabs) : { newTabs: [], closedTabs: [] };

  store.trackedWindows[key] = {
    windowId: snap.windowId,
    sessionId,
    sessionName,
    baselineTabs,
    tabs: snap.tabs,
    windowState: snap.windowState,
    newTabs: diff.newTabs,
    closedTabs: diff.closedTabs,
    updatedAt: Date.now(),
  };

  await chrome.storage.local.set({ trackedWindows: store.trackedWindows });
  await updateBadge(store);
}

async function rescanAllOpenWindows() {
  const windows = await chrome.windows.getAll({ populate: true, windowTypes: ['normal'] });
  const store = await getStore();
  const groupMap = await getTabGroupsMap();

  const nextTracked = {};
  for (const win of windows) {
    const key = String(win.id);
    const prev = store.trackedWindows[key];
    const tabs = (win.tabs || [])
      .filter((t) => !isExtensionUrl(t.pendingUrl || t.url || ''))
      .map((t) => serializeTab(t, groupMap));

    let sessionId = prev?.sessionId || null;
    let sessionName = prev?.sessionName || null;
    let baselineTabs = Array.isArray(prev?.baselineTabs) ? prev.baselineTabs : [];

    if (sessionId) {
      const linkedSession = store.sessions.find((s) => s.id === sessionId);
      if (linkedSession) {
        sessionName = linkedSession.name;
        baselineTabs = linkedSession.tabs || [];
      } else {
        sessionId = null;
        sessionName = null;
        baselineTabs = [];
      }
    }

    const diff = sessionId ? computeTabDiff(baselineTabs, tabs) : { newTabs: [], closedTabs: [] };
    nextTracked[key] = {
      windowId: win.id,
      sessionId,
      sessionName,
      baselineTabs,
      tabs,
      windowState: win.state === 'maximized' ? 'maximized' : 'normal',
      newTabs: diff.newTabs,
      closedTabs: diff.closedTabs,
      updatedAt: Date.now(),
    };
  }

  store.trackedWindows = nextTracked;
  await chrome.storage.local.set({ trackedWindows: nextTracked });
  await updateBadge(store);
}

function doesMatchAnySession(tabs, sessions) {
  const sig = buildTabsSignature(tabs);
  if (!sig) return true;
  return sessions.some((s) => buildTabsSignature(s.tabs) === sig);
}

function buildReviewFromEntry(entry, reason, sessions, { force = false, closeWindowAfter = false } = {}) {
  if (!entry) return null;
  const meaningfulCurrentTabs = (entry.tabs || []).filter(
    (t) => t && isRestorableUrl(t.url) && !isIgnorableUrl(t.url)
  );

  if (entry.sessionId) {
    const linked = sessions.find((s) => s.id === entry.sessionId);
    if (linked) {
      const diff = computeTabDiff(linked.tabs || [], meaningfulCurrentTabs);
      const hasChanges = diff.newTabs.length > 0 || diff.closedTabs.length > 0;
      if (!hasChanges && !force) return null;
      return {
        id: generateId('rev'),
        reason,
        windowId: entry.windowId,
        closeWindowAfter,
        sessionId: linked.id,
        sessionName: linked.name,
        baselineTabs: linked.tabs || [],
        currentTabs: meaningfulCurrentTabs,
        newTabs: diff.newTabs,
        closedTabs: diff.closedTabs,
        windowState: entry.windowState || 'normal',
        createdAt: Date.now(),
      };
    }
  }

  // Untracked normal window
  if (meaningfulCurrentTabs.length === 0) return null;
  if (!force && doesMatchAnySession(meaningfulCurrentTabs, sessions)) return null;

  return {
    id: generateId('rev'),
    reason,
    windowId: entry.windowId,
    closeWindowAfter,
    sessionId: null,
    sessionName: null,
    baselineTabs: [],
    currentTabs: meaningfulCurrentTabs,
    newTabs: meaningfulCurrentTabs,
    closedTabs: [],
    windowState: entry.windowState || 'normal',
    createdAt: Date.now(),
  };
}

function addReviewIfUnique(reviews, candidate) {
  if (!candidate) return false;
  const candSig = `${candidate.sessionId || 'none'}::${buildTabsSignature(candidate.currentTabs)}`;
  const exists = reviews.some((r) => {
    const sig = `${r.sessionId || 'none'}::${buildTabsSignature(r.currentTabs)}`;
    return sig === candSig;
  });
  if (exists) return false;
  reviews.unshift(candidate);
  // Cap history of pending reviews to prevent unbounded growth
  if (reviews.length > 15) {
    reviews.length = 15;
  }
  return true;
}

// ---------- Startup & Window Close Handlers ----------

async function handleBrowserStartup() {
  const store = await getStore();
  const prevEntries = Object.values(store.trackedWindows || {});
  const reviews = [...store.pendingReviews];
  let added = 0;

  if (store.settings.promptOnStartup) {
    for (const entry of prevEntries) {
      if (!entry.sessionId && !store.settings.promptForUntrackedWindows) continue;
      const review = buildReviewFromEntry(entry, 'chrome-restart', store.sessions);
      if (addReviewIfUnique(reviews, review)) added++;
    }
  }

  // Reset trackedWindows for the new browser session, then scan newly opened windows
  await chrome.storage.local.set({
    pendingReviews: reviews,
    trackedWindows: {},
    promptWindowId: null,
  });

  await rescanAllOpenWindows();

  if (store.settings.promptOnStartup && (added > 0 || reviews.length > 0)) {
    await openOrFocusPromptWindow();
  }
}

async function handleWindowRemoved(windowId) {
  const store = await getStore();
  if (store.promptWindowId === windowId) {
    await chrome.storage.local.set({ promptWindowId: null });
    return;
  }

  const key = String(windowId);
  const entry = store.trackedWindows[key];
  if (!entry) return;

  delete store.trackedWindows[key];
  const reviews = [...store.pendingReviews];

  let added = false;
  if (store.settings.promptOnWindowClose) {
    const shouldInspect = Boolean(entry.sessionId) || store.settings.promptForUntrackedWindows;
    if (shouldInspect) {
      const review = buildReviewFromEntry(entry, 'window-close', store.sessions);
      added = addReviewIfUnique(reviews, review);
    }
  }

  await chrome.storage.local.set({
    trackedWindows: store.trackedWindows,
    pendingReviews: reviews,
  });

  await updateBadge({ ...store, pendingReviews: reviews });

  if (!added) return;

  // Check if any normal window is still open. If yes, pop up the review window immediately!
  // If Chrome is exiting (0 normal windows left), pendingReviews is safely saved for onStartup.
  const remaining = await chrome.windows.getAll({ windowTypes: ['normal'] });
  if (remaining.length > 0) {
    await openOrFocusPromptWindow();
  }
}

// ---------- Prompt Window & Badge ----------

async function openOrFocusPromptWindow() {
  const { promptWindowId = null } = await chrome.storage.local.get({ promptWindowId: null });
  if (typeof promptWindowId === 'number') {
    try {
      await chrome.windows.get(promptWindowId);
      await chrome.windows.update(promptWindowId, { focused: true });
      return promptWindowId;
    } catch {
      await chrome.storage.local.set({ promptWindowId: null });
    }
  }

  const url = chrome.runtime.getURL('prompt/prompt.html');
  const win = await chrome.windows.create({
    url,
    type: 'popup',
    width: 480,
    height: 620,
    focused: true,
  });
  await chrome.storage.local.set({ promptWindowId: win.id });
  return win.id;
}

async function updateBadge(providedStore) {
  const store = providedStore || (await getStore());
  const pendingCount = store.pendingReviews.length;

  if (pendingCount > 0) {
    await chrome.action.setBadgeText({ text: String(pendingCount) });
    await chrome.action.setBadgeBackgroundColor({ color: '#d97706' });
    return;
  }

  if (store.settings.showNewTabBadge) {
    let newTabTotal = 0;
    for (const entry of Object.values(store.trackedWindows || {})) {
      if (entry.sessionId && Array.isArray(entry.newTabs)) {
        newTabTotal += entry.newTabs.length;
      }
    }
    if (newTabTotal > 0) {
      await chrome.action.setBadgeText({ text: `+${newTabTotal}` });
      await chrome.action.setBadgeBackgroundColor({ color: '#4f46e5' });
      return;
    }
  }

  await chrome.action.setBadgeText({ text: '' });
}

// ---------- Session Launch ----------

async function openSessionInNewWindow(sessionId) {
  const store = await getStore();
  const session = store.sessions.find((s) => s.id === sessionId);
  if (!session) throw new Error('Session not found.');

  const restorable = (session.tabs || []).filter((t) => isRestorableUrl(t.url));
  if (restorable.length === 0) {
    throw new Error(`"${session.name}" has no saved tabs yet.`);
  }

  const first = restorable[0];
  const win = await chrome.windows.create({
    url: first.url,
    focused: true,
    type: 'normal',
  });

  if (session.windowState === 'maximized') {
    try {
      await chrome.windows.update(win.id, { state: 'maximized' });
    } catch {
      // Ignore if platform rejects maximize immediately
    }
  }

  const createdTabs = [];
  if (win.tabs && win.tabs[0]) {
    createdTabs.push({ tab: win.tabs[0], saved: first });
    if (first.pinned) {
      try {
        await chrome.tabs.update(win.tabs[0].id, { pinned: true });
      } catch (err) {
        console.warn('Could not pin first tab:', err);
      }
    }
  }

  let activeTabId = first.active ? win.tabs?.[0]?.id : null;

  for (let i = 1; i < restorable.length; i++) {
    const saved = restorable[i];
    try {
      const created = await chrome.tabs.create({
        windowId: win.id,
        url: saved.url,
        pinned: Boolean(saved.pinned),
        active: false,
      });
      createdTabs.push({ tab: created, saved });
      if (saved.active) activeTabId = created.id;
    } catch (err) {
      console.warn('Skipping tab that could not open:', saved.url, err);
    }
  }

  // Restore active tab
  if (typeof activeTabId === 'number') {
    try {
      await chrome.tabs.update(activeTabId, { active: true });
    } catch {
      // Ignore
    }
  }

  // Restore tab groups (non-pinned tabs only — Chrome forbids pinning grouped tabs)
  if (store.settings.restoreTabGroups && chrome.tabs.group && chrome.tabGroups?.update) {
    const groupsByKey = new Map();
    for (const item of createdTabs) {
      if (item.saved.pinned) continue;
      const gTitle = (item.saved.groupTitle || '').trim();
      if (!gTitle) continue;
      const gColor = item.saved.groupColor || 'blue';
      const gKey = `${gTitle}::${gColor}`;
      if (!groupsByKey.has(gKey)) {
        groupsByKey.set(gKey, { title: gTitle, color: gColor, tabIds: [] });
      }
      groupsByKey.get(gKey).tabIds.push(item.tab.id);
    }
    for (const group of groupsByKey.values()) {
      if (group.tabIds.length === 0) continue;
      try {
        const groupId = await chrome.tabs.group({
          createProperties: { windowId: win.id },
          tabIds: group.tabIds,
        });
        await chrome.tabGroups.update(groupId, {
          title: group.title,
          color: group.color,
          collapsed: false,
        });
      } catch (err) {
        console.warn('Could not restore tab group:', group.title, err);
      }
    }
  }

  // Immediately link this window to the session in trackedWindows
  const freshStore = await getStore();
  freshStore.trackedWindows[String(win.id)] = {
    windowId: win.id,
    sessionId: session.id,
    sessionName: session.name,
    baselineTabs: session.tabs || [],
    tabs: session.tabs || [],
    windowState: session.windowState || 'normal',
    newTabs: [],
    closedTabs: [],
    updatedAt: Date.now(),
  };
  await chrome.storage.local.set({ trackedWindows: freshStore.trackedWindows });
  await updateSession(session.id, { lastOpenedAt: Date.now() });
  await updateBadge(freshStore);

  return { windowId: win.id };
}

// ---------- Message Router ----------

async function handleMessage(message) {
  switch (message?.type) {
    case 'OPEN_SESSION': {
      return enqueue(() => openSessionInNewWindow(message.sessionId));
    }

    case 'FOCUS_SESSION_WINDOW': {
      const { windowId } = message;
      await chrome.windows.update(windowId, { focused: true });
      return { focused: true };
    }

    case 'LINK_WINDOW_TO_SESSION': {
      return enqueue(async () => {
        const { windowId, sessionId } = message;
        const store = await getStore();
        const session = store.sessions.find((s) => s.id === sessionId);
        if (!session) throw new Error('Session not found.');

        const snap = await buildWindowSnapshot(windowId);
        const tabs = snap?.tabs || [];
        const diff = computeTabDiff(session.tabs || [], tabs);
        store.trackedWindows[String(windowId)] = {
          windowId,
          sessionId: session.id,
          sessionName: session.name,
          baselineTabs: session.tabs || [],
          tabs,
          windowState: snap?.windowState || 'normal',
          newTabs: diff.newTabs,
          closedTabs: diff.closedTabs,
          updatedAt: Date.now(),
        };
        await chrome.storage.local.set({ trackedWindows: store.trackedWindows });
        await updateBadge(store);
        return { linked: true };
      });
    }

    case 'REFRESH_SNAPSHOTS': {
      await enqueue(rescanAllOpenWindows);
      return { refreshed: true };
    }

    case 'SAVE_AND_CLOSE_WINDOW': {
      return enqueue(async () => {
        const windowId = message.windowId;
        await syncWindowSnapshot(windowId);
        const store = await getStore();
        const entry = store.trackedWindows[String(windowId)];
        if (!entry) throw new Error('Could not read tabs from current window.');

        const review = buildReviewFromEntry(entry, 'manual-save-close', store.sessions, {
          force: true,
          closeWindowAfter: Boolean(message.closeWindowAfter),
        });
        if (!review) throw new Error('No restorable tabs found in this window.');

        const reviews = [review, ...store.pendingReviews.filter((r) => r.windowId !== windowId)];
        await chrome.storage.local.set({ pendingReviews: reviews });
        await updateBadge({ ...store, pendingReviews: reviews });
        await openOrFocusPromptWindow();
        return { reviewId: review.id };
      });
    }

    case 'OPEN_PROMPT_WINDOW': {
      const id = await enqueue(openOrFocusPromptWindow);
      return { windowId: id };
    }

    case 'APPLY_REVIEW_DECISION': {
      return enqueue(async () => {
        const {
          reviewId,
          mode, // 'update' | 'new-session' | 'append-to-existing'
          targetSessionId,
          newSessionName,
          newSessionColor,
          selectedNewTabUrls = [],
          keptClosedTabUrls = [],
          selectedCurrentTabUrls = [],
          closeWindowAfter = false,
        } = message;

        const store = await getStore();
        const review = store.pendingReviews.find((r) => r.id === reviewId);
        if (!review) throw new Error('Review item no longer exists.');

        let savedSession = null;

        if (mode === 'update' && review.sessionId) {
          const existing = store.sessions.find((s) => s.id === review.sessionId);
          if (existing) {
            const newSet = new Set(selectedNewTabUrls.map(normalizeUrl));
            const keptClosedSet = new Set(keptClosedTabUrls.map(normalizeUrl));
            const closedUrlSet = new Set((review.closedTabs || []).map((t) => normalizeUrl(t.url)));

            // Start with baseline tabs that are still open OR explicitly kept by user
            const nextTabs = [];
            const seen = new Set();
            for (const tab of existing.tabs || []) {
              const norm = normalizeUrl(tab.url);
              if (!norm || seen.has(norm)) continue;
              if (closedUrlSet.has(norm) && !keptClosedSet.has(norm)) {
                continue; // user chose to drop closed tab
              }
              seen.add(norm);
              nextTabs.push(tab);
            }
            // Append newly opened tabs the user chose to add
            for (const tab of review.newTabs || []) {
              const norm = normalizeUrl(tab.url);
              if (!norm || seen.has(norm) || !newSet.has(norm)) continue;
              seen.add(norm);
              nextTabs.push(tab);
            }
            savedSession = await updateSession(existing.id, {
              tabs: nextTabs,
              windowState: review.windowState || existing.windowState || 'normal',
            });
          }
        } else if (mode === 'append-to-existing' && targetSessionId) {
          const selectedSet = new Set(
            (selectedCurrentTabUrls.length > 0 ? selectedCurrentTabUrls : selectedNewTabUrls).map(normalizeUrl)
          );
          const tabsToAdd = (review.currentTabs || []).filter((t) => selectedSet.has(normalizeUrl(t.url)));
          savedSession = await appendTabsToSession(targetSessionId, tabsToAdd);
        } else if (mode === 'new-session') {
          const selectedSet = new Set(selectedCurrentTabUrls.map(normalizeUrl));
          const tabsToSave = (review.currentTabs || []).filter((t) => selectedSet.has(normalizeUrl(t.url)));
          savedSession = await createSession({
            name: newSessionName || 'Saved Session',
            color: newSessionColor || 'indigo',
            tabs: tabsToSave,
            windowState: review.windowState || 'normal',
          });
        }

        // Remove processed review
        const freshStore = await getStore();
        freshStore.pendingReviews = freshStore.pendingReviews.filter((r) => r.id !== reviewId);

        // If the window is still open and we saved/updated a session, refresh its baseline
        if (savedSession && typeof review.windowId === 'number' && !closeWindowAfter) {
          const entry = freshStore.trackedWindows[String(review.windowId)];
          if (entry) {
            entry.sessionId = savedSession.id;
            entry.sessionName = savedSession.name;
            entry.baselineTabs = savedSession.tabs || [];
            const diff = computeTabDiff(entry.baselineTabs, entry.tabs || []);
            entry.newTabs = diff.newTabs;
            entry.closedTabs = diff.closedTabs;
          }
        }

        // If we are about to close the window programmatically, untrack it first
        // so windows.onRemoved does NOT re-trigger a duplicate review prompt.
        if (closeWindowAfter && typeof review.windowId === 'number') {
          delete freshStore.trackedWindows[String(review.windowId)];
        }

        await chrome.storage.local.set({
          pendingReviews: freshStore.pendingReviews,
          trackedWindows: freshStore.trackedWindows,
        });
        await updateBadge(freshStore);

        if (closeWindowAfter && typeof review.windowId === 'number') {
          try {
            await chrome.windows.remove(review.windowId);
          } catch {
            // Window may already be closed
          }
        }

        return {
          savedSession,
          remainingReviews: freshStore.pendingReviews.length,
        };
      });
    }

    case 'DISMISS_REVIEW': {
      return enqueue(async () => {
        const { reviewId, dismissAll = false, closeWindowAfter = false } = message;
        const store = await getStore();
        const target = store.pendingReviews.find((r) => r.id === reviewId);
        store.pendingReviews = dismissAll
          ? []
          : store.pendingReviews.filter((r) => r.id !== reviewId);
        if (closeWindowAfter && target && typeof target.windowId === 'number') {
          // Untrack before closing so windows.onRemoved does not re-trigger the prompt
          delete store.trackedWindows[String(target.windowId)];
        }

        await chrome.storage.local.set({
          pendingReviews: store.pendingReviews,
          trackedWindows: store.trackedWindows,
        });
        await updateBadge(store);

        if (closeWindowAfter && target && typeof target.windowId === 'number') {
          try {
            await chrome.windows.remove(target.windowId);
          } catch {
            // Already closed
          }
        }
        return { remainingReviews: store.pendingReviews.length };
      });
    }

    case 'ADD_NEW_TABS_FROM_POPUP': {
      return enqueue(async () => {
        const { sessionId, windowId, tabUrls } = message;
        const store = await getStore();
        const entry = store.trackedWindows[String(windowId)];
        if (!entry) throw new Error('Window not tracked.');
        const urlSet = new Set((tabUrls || []).map(normalizeUrl));
        const toAdd = (entry.newTabs || []).filter((t) => urlSet.has(normalizeUrl(t.url)));
        const updated = await appendTabsToSession(sessionId, toAdd);
        if (updated) {
          await syncWindowSnapshot(windowId);
        }
        return { session: updated };
      });
    }

    case 'UPDATE_BADGE': {
      await enqueue(() => updateBadge());
      return { updated: true };
    }

    case 'GET_STATE': {
      const store = await getStore();
      return { store };
    }

    default:
      throw new Error(`Unknown message type: ${message?.type}`);
  }
}

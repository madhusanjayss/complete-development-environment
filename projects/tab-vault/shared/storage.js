// Shared storage schema, helpers, and CRUD utilities for TabVault (MV3 ES module)

export const DEFAULT_SETTINGS = {
  promptOnWindowClose: true,
  promptOnStartup: true,
  promptForUntrackedWindows: true,
  restoreTabGroups: true,
  showNewTabBadge: true,
};

export const SESSION_COLORS = [
  { id: 'indigo', label: 'Indigo', hex: '#4f46e5' },
  { id: 'sky', label: 'Sky', hex: '#0284c7' },
  { id: 'emerald', label: 'Emerald', hex: '#059669' },
  { id: 'amber', label: 'Amber', hex: '#d97706' },
  { id: 'rose', label: 'Rose', hex: '#e11d48' },
  { id: 'violet', label: 'Violet', hex: '#7c3aed' },
];

export const QUICK_SESSION_NAMES = [
  'Education',
  'Entertainment',
  'Work',
  'Research',
  'Shopping',
  'Reading',
];

const IGNORED_EXACT_URLS = new Set([
  '',
  'about:blank',
  'about:newtab',
  'chrome://newtab/',
  'chrome://newtab',
  'chrome://new-tab-page/',
  'chrome://new-tab-page',
  'edge://newtab/',
  'brave://newtab/',
]);

export function getColorHex(colorId) {
  return SESSION_COLORS.find((c) => c.id === colorId)?.hex ?? SESSION_COLORS[0].hex;
}

export function generateId(prefix = 'id') {
  return `${prefix}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 8)}`;
}

export function isExtensionUrl(url) {
  if (!url) return false;
  try {
    const extBase = chrome.runtime.getURL('');
    return url.startsWith(extBase);
  } catch {
    return url.startsWith('chrome-extension://');
  }
}

export function isIgnorableUrl(url) {
  if (!url) return true;
  const trimmed = url.trim();
  if (IGNORED_EXACT_URLS.has(trimmed.toLowerCase())) return true;
  if (isExtensionUrl(trimmed)) return true;
  return false;
}

export function isRestorableUrl(url) {
  if (!url) return false;
  const trimmed = url.trim();
  if (!trimmed || isExtensionUrl(trimmed)) return false;
  return (
    trimmed.startsWith('http://') ||
    trimmed.startsWith('https://') ||
    trimmed.startsWith('file://') ||
    trimmed.startsWith('chrome://') ||
    trimmed.startsWith('edge://') ||
    trimmed.startsWith('about:')
  );
}

export function normalizeUrl(url) {
  if (!url) return '';
  try {
    const parsed = new URL(url.trim());
    // Keep hash (for SPAs), drop trailing slash only for bare root paths
    if (parsed.pathname === '/' && !parsed.search && !parsed.hash) {
      return `${parsed.origin}/`;
    }
    return parsed.href;
  } catch {
    return url.trim();
  }
}

export function getDomainLabel(url) {
  if (!url) return '';
  try {
    const u = new URL(url);
    if (u.protocol === 'chrome:' || u.protocol === 'edge:') return `${u.protocol}//${u.hostname}`;
    if (u.protocol === 'file:') return 'Local file';
    return u.hostname.replace(/^www\./, '') || u.protocol.replace(':', '');
  } catch {
    return url.slice(0, 32);
  }
}

export function getDomainInitial(url, title) {
  const domain = getDomainLabel(url);
  if (domain && /^[a-z0-9]/i.test(domain)) {
    return domain[0].toUpperCase();
  }
  if (title && title.trim()) {
    return title.trim()[0].toUpperCase();
  }
  return '•';
}

export function formatRelativeTime(timestamp) {
  if (!timestamp) return '';
  const diffMs = Date.now() - timestamp;
  const sec = Math.round(diffMs / 1000);
  if (sec < 45) return 'Just now';
  const min = Math.round(sec / 60);
  if (min < 60) return `${min}m ago`;
  const hr = Math.round(min / 60);
  if (hr < 24) return `${hr}h ago`;
  const day = Math.round(hr / 24);
  if (day < 30) return `${day}d ago`;
  return new Date(timestamp).toLocaleDateString();
}

export function serializeTab(tab, groupMap = new Map()) {
  const url = tab.pendingUrl || tab.url || '';
  const group =
    typeof tab.groupId === 'number' && tab.groupId >= 0 ? groupMap.get(tab.groupId) : null;
  return {
    url: normalizeUrl(url),
    title: (tab.title || getDomainLabel(url) || url).trim(),
    favIconUrl: tab.favIconUrl || '',
    pinned: Boolean(tab.pinned),
    active: Boolean(tab.active),
    muted: Boolean(tab.mutedInfo?.muted),
    groupTitle: group?.title || '',
    groupColor: group?.color || 'blue',
  };
}

export function computeTabDiff(baselineTabs, currentTabs) {
  const baseCounts = new Map();
  for (const tab of baselineTabs || []) {
    const key = normalizeUrl(tab.url);
    if (!key || isIgnorableUrl(key)) continue;
    baseCounts.set(key, (baseCounts.get(key) || 0) + 1);
  }

  const currCounts = new Map();
  for (const tab of currentTabs || []) {
    const key = normalizeUrl(tab.url);
    if (!key || isIgnorableUrl(key)) continue;
    currCounts.set(key, (currCounts.get(key) || 0) + 1);
  }

  const newTabs = [];
  const usedBase = new Map();
  for (const tab of currentTabs || []) {
    const key = normalizeUrl(tab.url);
    if (!key || isIgnorableUrl(key)) continue;
    const seen = usedBase.get(key) || 0;
    const allowed = baseCounts.get(key) || 0;
    if (seen < allowed) {
      usedBase.set(key, seen + 1);
    } else {
      newTabs.push(tab);
    }
  }

  const closedTabs = [];
  const usedCurr = new Map();
  for (const tab of baselineTabs || []) {
    const key = normalizeUrl(tab.url);
    if (!key || isIgnorableUrl(key)) continue;
    const seen = usedCurr.get(key) || 0;
    const allowed = currCounts.get(key) || 0;
    if (seen < allowed) {
      usedCurr.set(key, seen + 1);
    } else {
      closedTabs.push(tab);
    }
  }

  return { newTabs, closedTabs };
}

export function buildTabsSignature(tabs) {
  return (tabs || [])
    .map((t) => normalizeUrl(t.url))
    .filter((u) => u && !isIgnorableUrl(u))
    .sort()
    .join('|');
}

export async function getStore() {
  const data = await chrome.storage.local.get({
    sessions: [],
    settings: DEFAULT_SETTINGS,
    trackedWindows: {},
    pendingReviews: [],
    promptWindowId: null,
  });
  return {
    sessions: Array.isArray(data.sessions) ? data.sessions : [],
    settings: { ...DEFAULT_SETTINGS, ...(data.settings || {}) },
    trackedWindows: data.trackedWindows && typeof data.trackedWindows === 'object' ? data.trackedWindows : {},
    pendingReviews: Array.isArray(data.pendingReviews) ? data.pendingReviews : [],
    promptWindowId: data.promptWindowId ?? null,
  };
}

export async function getSessions() {
  const { sessions } = await chrome.storage.local.get({ sessions: [] });
  return Array.isArray(sessions) ? sessions : [];
}

export async function saveSessions(sessions) {
  await chrome.storage.local.set({ sessions });
}

export async function getSettings() {
  const { settings } = await chrome.storage.local.get({ settings: DEFAULT_SETTINGS });
  return { ...DEFAULT_SETTINGS, ...(settings || {}) };
}

export async function updateSettings(partial) {
  const current = await getSettings();
  const next = { ...current, ...partial };
  await chrome.storage.local.set({ settings: next });
  return next;
}

export async function createSession({ name, color = 'indigo', tabs = [], windowState = 'normal' }) {
  const cleanName = (name || '').trim();
  if (!cleanName) throw new Error('Session name is required.');
  const sessions = await getSessions();
  const now = Date.now();
  const session = {
    id: generateId('sess'),
    name: cleanName,
    color,
    createdAt: now,
    updatedAt: now,
    lastOpenedAt: null,
    windowState,
    tabs: tabs.filter((t) => t && isRestorableUrl(t.url)).map((t) => ({
      url: normalizeUrl(t.url),
      title: (t.title || getDomainLabel(t.url) || t.url).trim(),
      favIconUrl: t.favIconUrl || '',
      pinned: Boolean(t.pinned),
      active: Boolean(t.active),
      muted: Boolean(t.muted),
      groupTitle: t.groupTitle || '',
      groupColor: t.groupColor || 'blue',
    })),
  };
  sessions.push(session);
  await saveSessions(sessions);
  return session;
}

export async function updateSession(sessionId, updater) {
  const sessions = await getSessions();
  const idx = sessions.findIndex((s) => s.id === sessionId);
  if (idx === -1) return null;
  const current = sessions[idx];
  const next = typeof updater === 'function' ? updater(current) : { ...current, ...updater };
  sessions[idx] = {
    ...current,
    ...next,
    id: current.id,
    updatedAt: Date.now(),
  };
  await saveSessions(sessions);
  return sessions[idx];
}

export async function deleteSession(sessionId) {
  const sessions = await getSessions();
  const next = sessions.filter((s) => s.id !== sessionId);
  await saveSessions(next);
  // Detach from any tracked windows pointing to this session
  const { trackedWindows = {} } = await chrome.storage.local.get({ trackedWindows: {} });
  let changed = false;
  for (const key of Object.keys(trackedWindows)) {
    if (trackedWindows[key]?.sessionId === sessionId) {
      trackedWindows[key].sessionId = null;
      trackedWindows[key].sessionName = null;
      changed = true;
    }
  }
  if (changed) {
    await chrome.storage.local.set({ trackedWindows });
  }
}

export async function appendTabsToSession(sessionId, newTabs) {
  return updateSession(sessionId, (session) => {
    const existing = new Set(session.tabs.map((t) => normalizeUrl(t.url)));
    const merged = [...session.tabs];
    for (const tab of newTabs) {
      const url = normalizeUrl(tab?.url || '');
      if (!url || !isRestorableUrl(url) || existing.has(url)) continue;
      existing.add(url);
      merged.push({
        url,
        title: (tab.title || getDomainLabel(url) || url).trim(),
        favIconUrl: tab.favIconUrl || '',
        pinned: Boolean(tab.pinned),
        active: false,
        muted: Boolean(tab.muted),
        groupTitle: tab.groupTitle || '',
        groupColor: tab.groupColor || 'blue',
      });
    }
    return { tabs: merged };
  });
}

export async function getTabGroupsMap(windowId) {
  const map = new Map();
  if (!chrome.tabGroups?.query) return map;
  try {
    const queryInfo = typeof windowId === 'number' ? { windowId } : {};
    const groups = await chrome.tabGroups.query(queryInfo);
    for (const g of groups) {
      map.set(g.id, { title: g.title || '', color: g.color || 'blue' });
    }
  } catch (err) {
    console.warn('Unable to query tabGroups:', err);
  }
  return map;
}

export async function fetchOpenWindowsWithTabs() {
  const windows = await chrome.windows.getAll({ populate: true, windowTypes: ['normal'] });
  const groupMap = await getTabGroupsMap();
  return windows
    .map((win) => ({
      windowId: win.id,
      focused: Boolean(win.focused),
      state: win.state || 'normal',
      tabs: (win.tabs || [])
        .filter((t) => !isExtensionUrl(t.pendingUrl || t.url || ''))
        .map((t) => ({
          ...serializeTab(t, groupMap),
          tabId: t.id,
          isIgnorable: isIgnorableUrl(t.pendingUrl || t.url || ''),
        })),
    }))
    .filter((w) => w.tabs.length > 0);
}

export function createFaviconElement(tab, sizeClass = '') {
  const wrap = document.createElement('span');
  wrap.className = `tab-favicon${sizeClass ? ` ${sizeClass}` : ''}`;

  const fallback = document.createElement('span');
  fallback.className = 'tab-favicon-fallback';
  fallback.textContent = getDomainInitial(tab.url, tab.title);

  if (tab.favIconUrl && /^https?:|^data:image\//i.test(tab.favIconUrl)) {
    const img = document.createElement('img');
    img.src = tab.favIconUrl;
    img.alt = '';
    img.loading = 'lazy';
    img.addEventListener('error', () => {
      img.remove();
      wrap.appendChild(fallback);
    });
    wrap.appendChild(img);
  } else {
    wrap.appendChild(fallback);
  }
  return wrap;
}

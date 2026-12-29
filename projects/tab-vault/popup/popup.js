// TabVault Popup UI Logic

import {
  QUICK_SESSION_NAMES,
  SESSION_COLORS,
  appendTabsToSession,
  createFaviconElement,
  createSession,
  deleteSession,
  fetchOpenWindowsWithTabs,
  formatRelativeTime,
  getColorHex,
  getDomainLabel,
  getStore,
  isRestorableUrl,
  normalizeUrl,
  saveSessions,
  updateSession,
  updateSettings,
} from '../shared/storage.js';

const state = {
  view: 'sessions', // 'sessions' | 'create' | 'detail' | 'settings'
  store: null,
  currentWindowId: null,
  openWindows: [],
  createSelectedKeys: new Set(),
  createTabMap: new Map(),
  createColor: 'indigo',
  detailSessionId: null,
  detailSelectedAddUrls: new Set(),
  toastTimer: null,
};

// DOM refs
const els = {
  btnBack: document.getElementById('btn-back'),
  btnSaveClose: document.getElementById('btn-save-close'),
  btnSettings: document.getElementById('btn-settings'),
  headerTitle: document.getElementById('header-title'),
  headerSubtitle: document.getElementById('header-subtitle'),

  views: {
    sessions: document.getElementById('view-sessions'),
    create: document.getElementById('view-create'),
    detail: document.getElementById('view-detail'),
    settings: document.getElementById('view-settings'),
  },

  pendingBanner: document.getElementById('pending-banner'),
  pendingBannerTitle: document.getElementById('pending-banner-title'),
  pendingBannerText: document.getElementById('pending-banner-text'),
  btnReviewPending: document.getElementById('btn-review-pending'),

  newTabsBanner: document.getElementById('new-tabs-banner'),
  newTabsBannerTitle: document.getElementById('new-tabs-banner-title'),
  newTabsBannerText: document.getElementById('new-tabs-banner-text'),
  btnAddNewTabs: document.getElementById('btn-add-new-tabs'),
  btnReviewNewTabs: document.getElementById('btn-review-new-tabs'),

  btnNewSession: document.getElementById('btn-new-session'),
  sessionSearch: document.getElementById('session-search'),
  sessionsList: document.getElementById('sessions-list'),
  emptyState: document.getElementById('empty-state'),
  emptyQuickChips: document.getElementById('empty-quick-chips'),
  btnFooterClose: document.getElementById('btn-footer-close'),

  // Create view
  createName: document.getElementById('create-name'),
  createQuickChips: document.getElementById('create-quick-chips'),
  createColorPicker: document.getElementById('create-color-picker'),
  createSelectedCount: document.getElementById('create-selected-count'),
  createTabFilter: document.getElementById('create-tab-filter'),
  createTabsList: document.getElementById('create-tabs-list'),
  createLinkWindow: document.getElementById('create-link-window'),
  btnSelectCurrentWin: document.getElementById('btn-select-current-win'),
  btnSelectAll: document.getElementById('btn-select-all'),
  btnSelectNone: document.getElementById('btn-select-none'),
  btnCreateCancel: document.getElementById('btn-create-cancel'),
  btnCreateSave: document.getElementById('btn-create-save'),

  // Detail view
  detailName: document.getElementById('detail-name'),
  btnDetailRename: document.getElementById('btn-detail-rename'),
  detailColorPicker: document.getElementById('detail-color-picker'),
  btnDetailOpen: document.getElementById('btn-detail-open'),
  btnDetailAddTabs: document.getElementById('btn-detail-add-tabs'),
  btnDetailLink: document.getElementById('btn-detail-link'),
  detailAddPanel: document.getElementById('detail-add-panel'),
  btnDetailAddClose: document.getElementById('btn-detail-add-close'),
  detailOpenTabsList: document.getElementById('detail-open-tabs-list'),
  btnDetailAddConfirm: document.getElementById('btn-detail-add-confirm'),
  detailTabCount: document.getElementById('detail-tab-count'),
  detailMeta: document.getElementById('detail-meta'),
  detailTabsList: document.getElementById('detail-tabs-list'),
  btnDetailDelete: document.getElementById('btn-detail-delete'),
  detailDeleteConfirm: document.getElementById('detail-delete-confirm'),
  btnDetailDeleteYes: document.getElementById('btn-detail-delete-yes'),
  btnDetailDeleteNo: document.getElementById('btn-detail-delete-no'),

  // Settings
  optWindowClose: document.getElementById('opt-window-close'),
  optStartup: document.getElementById('opt-startup'),
  optUntracked: document.getElementById('opt-untracked'),
  optGroups: document.getElementById('opt-groups'),
  optBadge: document.getElementById('opt-badge'),
  btnExport: document.getElementById('btn-export'),
  btnImport: document.getElementById('btn-import'),
  importFileInput: document.getElementById('import-file-input'),

  toast: document.getElementById('toast'),
};

function showToast(message) {
  if (!message) return;
  els.toast.textContent = message;
  els.toast.classList.add('show');
  if (state.toastTimer) clearTimeout(state.toastTimer);
  state.toastTimer = setTimeout(() => els.toast.classList.remove('show'), 2300);
}

async function sendBg(message) {
  const res = await chrome.runtime.sendMessage(message);
  if (!res?.ok) throw new Error(res?.error || 'Background operation failed.');
  return res;
}

async function refreshState() {
  try {
    const currentWin = await chrome.windows.getCurrent();
    state.currentWindowId = currentWin?.id ?? null;
  } catch {
    state.currentWindowId = null;
  }
  state.store = await getStore();
}

function setView(viewName) {
  state.view = viewName;
  for (const [key, node] of Object.entries(els.views)) {
    node.classList.toggle('hidden', key !== viewName);
  }
  els.btnBack.classList.toggle('hidden', viewName === 'sessions');
  els.btnSettings.classList.toggle('hidden', viewName === 'settings');

  if (viewName === 'sessions') {
    els.headerTitle.textContent = 'TabVault';
    renderSessionsView();
  } else if (viewName === 'create') {
    els.headerTitle.textContent = 'New Session';
    els.headerSubtitle.textContent = 'Choose a name and select tabs';
  } else if (viewName === 'detail') {
    const sess = state.store.sessions.find((s) => s.id === state.detailSessionId);
    els.headerTitle.textContent = sess ? sess.name : 'Session Details';
    els.headerSubtitle.textContent = 'Manage saved tabs & options';
  } else if (viewName === 'settings') {
    els.headerTitle.textContent = 'Settings';
    els.headerSubtitle.textContent = 'Close prompts & backup';
    renderSettingsView();
  }
}

function findOpenWindowForSession(sessionId) {
  const entries = Object.values(state.store.trackedWindows || {});
  return entries.find((e) => e.sessionId === sessionId) || null;
}

// ---------- Render: Sessions View ----------

function renderSessionsView() {
  const sessions = state.store.sessions || [];
  const totalTabs = sessions.reduce((acc, s) => acc + (s.tabs?.length || 0), 0);
  els.headerSubtitle.textContent =
    sessions.length === 0
      ? 'No saved sessions yet'
      : `${sessions.length} session${sessions.length === 1 ? '' : 's'} · ${totalTabs} tab${totalTabs === 1 ? '' : 's'}`;

  // Pending reviews banner
  const pendingCount = state.store.pendingReviews.length;
  els.pendingBanner.classList.toggle('hidden', pendingCount === 0);
  if (pendingCount > 0) {
    els.pendingBannerTitle.textContent =
      pendingCount === 1 ? '1 unsaved state waiting' : `${pendingCount} unsaved states waiting`;
    const first = state.store.pendingReviews[0];
    els.pendingBannerText.textContent = first.sessionName
      ? `Review changes for "${first.sessionName}".`
      : 'Save tabs or new tabs from a closed window.';
  }

  // New tabs detected in current session-linked window
  const currentEntry =
    state.currentWindowId != null
      ? state.store.trackedWindows[String(state.currentWindowId)]
      : null;
  const linkedSession = currentEntry?.sessionId
    ? sessions.find((s) => s.id === currentEntry.sessionId)
    : null;
  const newTabs = linkedSession && Array.isArray(currentEntry?.newTabs) ? currentEntry.newTabs : [];

  els.newTabsBanner.classList.toggle('hidden', newTabs.length === 0);
  if (newTabs.length > 0 && linkedSession) {
    els.newTabsBannerTitle.textContent = `${newTabs.length} new tab${newTabs.length === 1 ? '' : 's'} in "${linkedSession.name}"`;
    els.newTabsBannerText.textContent =
      newTabs.length === 1
        ? `Add "${newTabs[0].title || getDomainLabel(newTabs[0].url)}"?`
        : 'Add these newly opened tabs to your session?';
  }

  // Search box shown when 3+ sessions
  els.sessionSearch.classList.toggle('hidden', sessions.length < 3);
  const query = els.sessionSearch.value.trim().toLowerCase();

  els.sessionsList.replaceChildren();
  els.emptyState.classList.toggle('hidden', sessions.length > 0);
  els.sessionsList.classList.toggle('hidden', sessions.length === 0);

  if (sessions.length === 0) {
    renderQuickChips(els.emptyQuickChips, (name) => openCreateView(name));
    return;
  }

  const filtered = sessions
    .map((session, idx) => ({ session, number: idx + 1 }))
    .filter(({ session }) => {
      if (!query) return true;
      if (session.name.toLowerCase().includes(query)) return true;
      return (session.tabs || []).some(
        (t) =>
          (t.title || '').toLowerCase().includes(query) ||
          (t.url || '').toLowerCase().includes(query)
      );
    });

  if (filtered.length === 0) {
    const empty = document.createElement('div');
    empty.className = 'list-empty-msg';
    empty.textContent = 'No sessions match your search.';
    els.sessionsList.appendChild(empty);
    return;
  }

  for (const { session, number } of filtered) {
    const openEntry = findOpenWindowForSession(session.id);
    const card = document.createElement('div');
    card.className = 'session-card';
    card.setAttribute('role', 'listitem');

    // Main clickable area: opens a new Chrome window with this session's tabs
    const launchBtn = document.createElement('button');
    launchBtn.type = 'button';
    launchBtn.className = 'session-launch-btn';
    launchBtn.title = `Open "${session.name}" in a new Chrome window`;

    const idxBadge = document.createElement('span');
    idxBadge.className = 'session-index';
    idxBadge.style.background = getColorHex(session.color);
    idxBadge.textContent = String(number);

    const info = document.createElement('div');
    info.className = 'session-info';

    const titleRow = document.createElement('div');
    titleRow.className = 'session-title-row';

    const nameEl = document.createElement('span');
    nameEl.className = 'session-name';
    nameEl.textContent = `${number}. ${session.name}`;
    titleRow.appendChild(nameEl);

    if (openEntry) {
      const openPill = document.createElement('span');
      openPill.className = 'pill pill-success';
      openPill.textContent = openEntry.newTabs?.length > 0 ? `Open · +${openEntry.newTabs.length}` : 'Open';
      titleRow.appendChild(openPill);
    }

    const meta = document.createElement('div');
    meta.className = 'session-meta';

    const tabCount = session.tabs?.length || 0;
    const countSpan = document.createElement('span');
    countSpan.textContent = `${tabCount} tab${tabCount === 1 ? '' : 's'}`;
    meta.appendChild(countSpan);

    const timeLabel = formatRelativeTime(session.lastOpenedAt || session.updatedAt);
    if (timeLabel) {
      const timeSpan = document.createElement('span');
      timeSpan.textContent = `· ${timeLabel}`;
      meta.appendChild(timeSpan);
    }

    // Mini favicon stack (up to 4)
    if (tabCount > 0) {
      const favStack = document.createElement('span');
      favStack.className = 'session-favicons';
      for (const tab of session.tabs.slice(0, 4)) {
        favStack.appendChild(createFaviconElement(tab));
      }
      meta.appendChild(favStack);
    }

    info.appendChild(titleRow);
    info.appendChild(meta);
    launchBtn.appendChild(idxBadge);
    launchBtn.appendChild(info);

    launchBtn.addEventListener('click', async () => {
      try {
        launchBtn.disabled = true;
        await sendBg({ type: 'OPEN_SESSION', sessionId: session.id });
        window.close();
      } catch (err) {
        launchBtn.disabled = false;
        showToast(err.message);
      }
    });

    const actions = document.createElement('div');
    actions.className = 'session-card-actions';

    if (openEntry) {
      const focusBtn = document.createElement('button');
      focusBtn.type = 'button';
      focusBtn.className = 'btn btn-ghost btn-sm';
      focusBtn.textContent = 'Focus';
      focusBtn.title = 'Focus open window';
      focusBtn.addEventListener('click', async (e) => {
        e.stopPropagation();
        try {
          await sendBg({ type: 'FOCUS_SESSION_WINDOW', windowId: openEntry.windowId });
          window.close();
        } catch (err) {
          showToast('Window is no longer open.');
          await sendBg({ type: 'REFRESH_SNAPSHOTS' });
          await refreshState();
          renderSessionsView();
        }
      });
      actions.appendChild(focusBtn);
    }

    const editBtn = document.createElement('button');
    editBtn.type = 'button';
    editBtn.className = 'icon-btn';
    editBtn.title = 'View & edit tabs';
    editBtn.setAttribute('aria-label', `Edit ${session.name}`);
    editBtn.innerHTML =
      '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 20h9"/><path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z"/></svg>';
    editBtn.addEventListener('click', (e) => {
      e.stopPropagation();
      openDetailView(session.id);
    });
    actions.appendChild(editBtn);

    card.appendChild(launchBtn);
    card.appendChild(actions);
    els.sessionsList.appendChild(card);
  }
}

function renderQuickChips(container, onPick) {
  container.replaceChildren();
  for (const name of QUICK_SESSION_NAMES) {
    const chip = document.createElement('button');
    chip.type = 'button';
    chip.className = 'chip';
    chip.textContent = name;
    chip.addEventListener('click', () => onPick(name));
    container.appendChild(chip);
  }
}

function renderColorPicker(container, selectedColor, onSelect) {
  container.replaceChildren();
  for (const color of SESSION_COLORS) {
    const swatch = document.createElement('button');
    swatch.type = 'button';
    swatch.className = `color-swatch${color.id === selectedColor ? ' selected' : ''}`;
    swatch.style.background = color.hex;
    swatch.title = color.label;
    swatch.setAttribute('role', 'radio');
    swatch.setAttribute('aria-label', color.label);
    swatch.setAttribute('aria-checked', String(color.id === selectedColor));
    swatch.addEventListener('click', () => onSelect(color.id));
    container.appendChild(swatch);
  }
}

// ---------- Render: Create Session View ----------

async function openCreateView(prefillName = '') {
  state.openWindows = await fetchOpenWindowsWithTabs();
  state.createSelectedKeys = new Set();
  state.createTabMap = new Map();
  state.createColor = SESSION_COLORS[state.store.sessions.length % SESSION_COLORS.length].id;

  els.createName.value = prefillName;
  els.createTabFilter.value = '';
  els.createLinkWindow.checked = true;

  // Pre-select restorable non-ignorable tabs from the current window
  for (const win of state.openWindows) {
    for (const tab of win.tabs) {
      const key = `${win.windowId}:${tab.tabId}`;
      state.createTabMap.set(key, { ...tab, windowId: win.windowId });
      if (win.windowId === state.currentWindowId && !tab.isIgnorable && isRestorableUrl(tab.url)) {
        state.createSelectedKeys.add(key);
      }
    }
  }

  renderQuickChips(els.createQuickChips, (name) => {
    els.createName.value = name;
    els.createName.focus();
  });

  const updateColorPicker = (colorId) => {
    state.createColor = colorId;
    renderColorPicker(els.createColorPicker, state.createColor, updateColorPicker);
  };
  renderColorPicker(els.createColorPicker, state.createColor, updateColorPicker);

  renderCreateTabsList();
  setView('create');
  els.createName.focus();
}

function renderCreateTabsList() {
  const filter = els.createTabFilter.value.trim().toLowerCase();
  els.createTabsList.replaceChildren();

  let renderedCount = 0;
  for (let i = 0; i < state.openWindows.length; i++) {
    const win = state.openWindows[i];
    const matchingTabs = win.tabs.filter((tab) => {
      if (!isRestorableUrl(tab.url)) return false;
      if (!filter) return true;
      return (
        (tab.title || '').toLowerCase().includes(filter) ||
        (tab.url || '').toLowerCase().includes(filter)
      );
    });
    if (matchingTabs.length === 0) continue;

    const groupHeader = document.createElement('div');
    groupHeader.className = 'window-group-label';
    groupHeader.textContent =
      win.windowId === state.currentWindowId
        ? `Current Window (${matchingTabs.length})`
        : `Window ${i + 1} (${matchingTabs.length})`;
    els.createTabsList.appendChild(groupHeader);

    for (const tab of matchingTabs) {
      renderedCount++;
      const key = `${win.windowId}:${tab.tabId}`;
      const row = document.createElement('label');
      row.className = 'tab-check-row';

      const cb = document.createElement('input');
      cb.type = 'checkbox';
      cb.checked = state.createSelectedKeys.has(key);
      cb.addEventListener('change', () => {
        if (cb.checked) state.createSelectedKeys.add(key);
        else state.createSelectedKeys.delete(key);
        updateCreateSelectedCount();
      });

      const fav = createFaviconElement(tab);

      const text = document.createElement('div');
      text.className = 'tab-row-text';

      const title = document.createElement('span');
      title.className = 'tab-row-title';
      title.textContent = tab.title || getDomainLabel(tab.url);

      const domain = document.createElement('span');
      domain.className = 'tab-row-domain';
      domain.textContent = getDomainLabel(tab.url);

      text.appendChild(title);
      text.appendChild(domain);

      row.appendChild(cb);
      row.appendChild(fav);
      row.appendChild(text);

      if (tab.pinned) {
        const pin = document.createElement('span');
        pin.className = 'pill pill-neutral';
        pin.textContent = 'Pinned';
        row.appendChild(pin);
      } else if (tab.groupTitle) {
        const grp = document.createElement('span');
        grp.className = 'pill pill-primary';
        grp.textContent = tab.groupTitle;
        row.appendChild(grp);
      }

      els.createTabsList.appendChild(row);
    }
  }

  if (renderedCount === 0) {
    const empty = document.createElement('div');
    empty.className = 'list-empty-msg';
    empty.textContent = filter ? 'No matching open tabs.' : 'No open tabs found.';
    els.createTabsList.appendChild(empty);
  }

  updateCreateSelectedCount();
}

function updateCreateSelectedCount() {
  const count = state.createSelectedKeys.size;
  els.createSelectedCount.textContent = `${count} selected`;
  els.btnCreateSave.textContent = count > 0 ? `Save Session (${count})` : 'Save Session';
  els.btnCreateSave.disabled = count === 0;
}

async function handleCreateSave() {
  const name = els.createName.value.trim();
  if (!name) {
    showToast('Please enter a session name.');
    els.createName.focus();
    return;
  }

  const tabs = [];
  for (const key of state.createSelectedKeys) {
    const t = state.createTabMap.get(key);
    if (t && isRestorableUrl(t.url)) tabs.push(t);
  }

  if (tabs.length === 0) {
    showToast('Select at least one tab to save.');
    return;
  }

  const currentWin = state.openWindows.find((w) => w.windowId === state.currentWindowId);
  const windowState = currentWin?.state === 'maximized' ? 'maximized' : 'normal';

  try {
    els.btnCreateSave.disabled = true;
    const session = await createSession({
      name,
      color: state.createColor,
      tabs,
      windowState,
    });

    if (els.createLinkWindow.checked && state.currentWindowId != null) {
      await sendBg({
        type: 'LINK_WINDOW_TO_SESSION',
        windowId: state.currentWindowId,
        sessionId: session.id,
      });
    }

    await refreshState();
    setView('sessions');
    showToast(`Saved "${session.name}" (${session.tabs.length} tabs)`);
  } catch (err) {
    els.btnCreateSave.disabled = false;
    showToast(err.message);
  }
}

// ---------- Render: Detail View ----------

async function openDetailView(sessionId) {
  state.detailSessionId = sessionId;
  els.detailAddPanel.classList.add('hidden');
  els.detailDeleteConfirm.classList.add('hidden');
  els.btnDetailDelete.classList.remove('hidden');
  renderDetailView();
  setView('detail');
}

function renderDetailView() {
  const session = state.store.sessions.find((s) => s.id === state.detailSessionId);
  if (!session) {
    setView('sessions');
    return;
  }

  els.headerTitle.textContent = session.name;
  els.detailName.value = session.name;

  const onColorPick = async (colorId) => {
    await updateSession(session.id, { color: colorId });
    await refreshState();
    renderDetailView();
  };
  renderColorPicker(els.detailColorPicker, session.color, onColorPick);

  const tabs = session.tabs || [];
  els.detailTabCount.textContent = String(tabs.length);
  els.detailMeta.textContent = `Updated ${formatRelativeTime(session.updatedAt)}`;

  els.detailTabsList.replaceChildren();
  if (tabs.length === 0) {
    const empty = document.createElement('div');
    empty.className = 'list-empty-msg';
    empty.textContent = 'No tabs in this session. Click "+ Add Open Tabs" above.';
    els.detailTabsList.appendChild(empty);
    return;
  }

  tabs.forEach((tab, index) => {
    const row = document.createElement('div');
    row.className = 'saved-tab-row';

    row.appendChild(createFaviconElement(tab));

    const text = document.createElement('div');
    text.className = 'tab-row-text';

    const title = document.createElement('span');
    title.className = 'tab-row-title';
    title.textContent = tab.title || getDomainLabel(tab.url);

    const domain = document.createElement('span');
    domain.className = 'tab-row-domain';
    domain.textContent = getDomainLabel(tab.url);

    text.appendChild(title);
    text.appendChild(domain);
    row.appendChild(text);

    if (tab.pinned) {
      const pin = document.createElement('span');
      pin.className = 'pill pill-neutral';
      pin.textContent = 'Pinned';
      row.appendChild(pin);
    } else if (tab.groupTitle) {
      const grp = document.createElement('span');
      grp.className = 'pill pill-primary';
      grp.textContent = tab.groupTitle;
      row.appendChild(grp);
    }

    const openOneBtn = document.createElement('button');
    openOneBtn.type = 'button';
    openOneBtn.className = 'icon-btn';
    openOneBtn.title = 'Open this tab';
    openOneBtn.setAttribute('aria-label', `Open ${tab.title}`);
    openOneBtn.innerHTML =
      '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"/><polyline points="15 3 21 3 21 9"/><line x1="10" y1="14" x2="21" y2="3"/></svg>';
    openOneBtn.addEventListener('click', async () => {
      await chrome.tabs.create({ url: tab.url, active: true });
    });

    const removeBtn = document.createElement('button');
    removeBtn.type = 'button';
    removeBtn.className = 'icon-btn danger';
    removeBtn.title = 'Remove tab from session';
    removeBtn.setAttribute('aria-label', `Remove ${tab.title}`);
    removeBtn.innerHTML =
      '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>';
    removeBtn.addEventListener('click', async () => {
      await updateSession(session.id, (s) => ({
        tabs: s.tabs.filter((_, i) => i !== index),
      }));
      await sendBg({ type: 'REFRESH_SNAPSHOTS' });
      await refreshState();
      renderDetailView();
      showToast('Tab removed');
    });

    row.appendChild(openOneBtn);
    row.appendChild(removeBtn);
    els.detailTabsList.appendChild(row);
  });
}

async function openDetailAddPanel() {
  const session = state.store.sessions.find((s) => s.id === state.detailSessionId);
  if (!session) return;

  const existingUrls = new Set((session.tabs || []).map((t) => normalizeUrl(t.url)));
  const windows = await fetchOpenWindowsWithTabs();
  const candidates = [];
  const seen = new Set();

  for (const win of windows) {
    for (const tab of win.tabs) {
      const norm = normalizeUrl(tab.url);
      if (!isRestorableUrl(norm) || tab.isIgnorable) continue;
      if (existingUrls.has(norm) || seen.has(norm)) continue;
      seen.add(norm);
      candidates.push(tab);
    }
  }

  state.detailSelectedAddUrls = new Set();
  els.detailOpenTabsList.replaceChildren();

  if (candidates.length === 0) {
    const empty = document.createElement('div');
    empty.className = 'list-empty-msg';
    empty.textContent = 'All open tabs are already in this session.';
    els.detailOpenTabsList.appendChild(empty);
    els.btnDetailAddConfirm.disabled = true;
  } else {
    els.btnDetailAddConfirm.disabled = false;
    for (const tab of candidates) {
      const norm = normalizeUrl(tab.url);
      const row = document.createElement('label');
      row.className = 'tab-check-row';

      const cb = document.createElement('input');
      cb.type = 'checkbox';
      cb.checked = true;
      state.detailSelectedAddUrls.add(norm);
      cb.addEventListener('change', () => {
        if (cb.checked) state.detailSelectedAddUrls.add(norm);
        else state.detailSelectedAddUrls.delete(norm);
        els.btnDetailAddConfirm.disabled = state.detailSelectedAddUrls.size === 0;
      });

      row.appendChild(cb);
      row.appendChild(createFaviconElement(tab));

      const text = document.createElement('div');
      text.className = 'tab-row-text';
      const title = document.createElement('span');
      title.className = 'tab-row-title';
      title.textContent = tab.title || getDomainLabel(tab.url);
      const domain = document.createElement('span');
      domain.className = 'tab-row-domain';
      domain.textContent = getDomainLabel(tab.url);
      text.appendChild(title);
      text.appendChild(domain);
      row.appendChild(text);

      row._tabData = tab;
      els.detailOpenTabsList.appendChild(row);
    }
  }

  els.detailAddPanel.classList.remove('hidden');
}

// ---------- Render: Settings View ----------

function renderSettingsView() {
  const s = state.store.settings;
  els.optWindowClose.checked = Boolean(s.promptOnWindowClose);
  els.optStartup.checked = Boolean(s.promptOnStartup);
  els.optUntracked.checked = Boolean(s.promptForUntrackedWindows);
  els.optGroups.checked = Boolean(s.restoreTabGroups);
  els.optBadge.checked = Boolean(s.showNewTabBadge);
}

async function handleSettingChange(key, value) {
  await updateSettings({ [key]: value });
  await refreshState();
  await sendBg({ type: 'UPDATE_BADGE' });
  showToast('Settings saved');
}

// ---------- Wire Events ----------

els.btnBack.addEventListener('click', async () => {
  await refreshState();
  setView('sessions');
});

els.btnSettings.addEventListener('click', () => setView('settings'));

const triggerSaveAndClose = async () => {
  if (state.currentWindowId == null) return;
  try {
    await sendBg({
      type: 'SAVE_AND_CLOSE_WINDOW',
      windowId: state.currentWindowId,
      closeWindowAfter: true,
    });
    window.close();
  } catch (err) {
    showToast(err.message);
  }
};

els.btnSaveClose.addEventListener('click', triggerSaveAndClose);
els.btnFooterClose.addEventListener('click', triggerSaveAndClose);

els.btnReviewPending.addEventListener('click', async () => {
  await sendBg({ type: 'OPEN_PROMPT_WINDOW' });
  window.close();
});

els.btnAddNewTabs.addEventListener('click', async () => {
  const entry = state.store.trackedWindows[String(state.currentWindowId)];
  if (!entry?.sessionId || !entry.newTabs?.length) return;
  try {
    await sendBg({
      type: 'ADD_NEW_TABS_FROM_POPUP',
      sessionId: entry.sessionId,
      windowId: state.currentWindowId,
      tabUrls: entry.newTabs.map((t) => t.url),
    });
    await refreshState();
    renderSessionsView();
    showToast(`Added ${entry.newTabs.length} new tab${entry.newTabs.length === 1 ? '' : 's'}`);
  } catch (err) {
    showToast(err.message);
  }
});

els.btnReviewNewTabs.addEventListener('click', async () => {
  if (state.currentWindowId == null) return;
  try {
    await sendBg({
      type: 'SAVE_AND_CLOSE_WINDOW',
      windowId: state.currentWindowId,
      closeWindowAfter: false,
    });
    window.close();
  } catch (err) {
    showToast(err.message);
  }
});

els.btnNewSession.addEventListener('click', () => openCreateView(''));
els.sessionSearch.addEventListener('input', renderSessionsView);

// Create view controls
els.createTabFilter.addEventListener('input', renderCreateTabsList);
els.btnSelectCurrentWin.addEventListener('click', () => {
  state.createSelectedKeys.clear();
  for (const [key, tab] of state.createTabMap.entries()) {
    if (tab.windowId === state.currentWindowId && !tab.isIgnorable && isRestorableUrl(tab.url)) {
      state.createSelectedKeys.add(key);
    }
  }
  renderCreateTabsList();
});
els.btnSelectAll.addEventListener('click', () => {
  state.createSelectedKeys.clear();
  for (const [key, tab] of state.createTabMap.entries()) {
    if (!tab.isIgnorable && isRestorableUrl(tab.url)) {
      state.createSelectedKeys.add(key);
    }
  }
  renderCreateTabsList();
});
els.btnSelectNone.addEventListener('click', () => {
  state.createSelectedKeys.clear();
  renderCreateTabsList();
});
els.btnCreateCancel.addEventListener('click', () => setView('sessions'));
els.btnCreateSave.addEventListener('click', handleCreateSave);
els.createName.addEventListener('keydown', (e) => {
  if (e.key === 'Enter') handleCreateSave();
});

// Detail view controls
els.btnDetailRename.addEventListener('click', async () => {
  const newName = els.detailName.value.trim();
  if (!newName) {
    showToast('Name cannot be empty.');
    return;
  }
  await updateSession(state.detailSessionId, { name: newName });
  await sendBg({ type: 'REFRESH_SNAPSHOTS' });
  await refreshState();
  renderDetailView();
  showToast('Session renamed');
});

els.btnDetailOpen.addEventListener('click', async () => {
  try {
    await sendBg({ type: 'OPEN_SESSION', sessionId: state.detailSessionId });
    window.close();
  } catch (err) {
    showToast(err.message);
  }
});

els.btnDetailLink.addEventListener('click', async () => {
  if (state.currentWindowId == null) return;
  try {
    await sendBg({
      type: 'LINK_WINDOW_TO_SESSION',
      windowId: state.currentWindowId,
      sessionId: state.detailSessionId,
    });
    await refreshState();
    showToast('Current window linked to session');
  } catch (err) {
    showToast(err.message);
  }
});

els.btnDetailAddTabs.addEventListener('click', openDetailAddPanel);
els.btnDetailAddClose.addEventListener('click', () => els.detailAddPanel.classList.add('hidden'));
els.btnDetailAddConfirm.addEventListener('click', async () => {
  const rows = Array.from(els.detailOpenTabsList.querySelectorAll('.tab-check-row'));
  const toAdd = [];
  for (const row of rows) {
    const tab = row._tabData;
    if (tab && state.detailSelectedAddUrls.has(normalizeUrl(tab.url))) {
      toAdd.push(tab);
    }
  }
  if (toAdd.length === 0) return;
  await appendTabsToSession(state.detailSessionId, toAdd);
  await sendBg({ type: 'REFRESH_SNAPSHOTS' });
  await refreshState();
  els.detailAddPanel.classList.add('hidden');
  renderDetailView();
  showToast(`Added ${toAdd.length} tab${toAdd.length === 1 ? '' : 's'}`);
});

els.btnDetailDelete.addEventListener('click', () => {
  els.btnDetailDelete.classList.add('hidden');
  els.detailDeleteConfirm.classList.remove('hidden');
});
els.btnDetailDeleteNo.addEventListener('click', () => {
  els.detailDeleteConfirm.classList.add('hidden');
  els.btnDetailDelete.classList.remove('hidden');
});
els.btnDetailDeleteYes.addEventListener('click', async () => {
  await deleteSession(state.detailSessionId);
  await sendBg({ type: 'UPDATE_BADGE' });
  await refreshState();
  setView('sessions');
  showToast('Session deleted');
});

// Settings controls
els.optWindowClose.addEventListener('change', (e) => handleSettingChange('promptOnWindowClose', e.target.checked));
els.optStartup.addEventListener('change', (e) => handleSettingChange('promptOnStartup', e.target.checked));
els.optUntracked.addEventListener('change', (e) => handleSettingChange('promptForUntrackedWindows', e.target.checked));
els.optGroups.addEventListener('change', (e) => handleSettingChange('restoreTabGroups', e.target.checked));
els.optBadge.addEventListener('change', (e) => handleSettingChange('showNewTabBadge', e.target.checked));

// Export / Import JSON backup
els.btnExport.addEventListener('click', async () => {
  const payload = {
    app: 'TabVault',
    version: 1,
    exportedAt: new Date().toISOString(),
    sessions: state.store.sessions,
    settings: state.store.settings,
  };
  const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `tabvault-backup-${new Date().toISOString().slice(0, 10)}.json`;
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
  showToast('Backup exported');
});

els.btnImport.addEventListener('click', () => els.importFileInput.click());
els.importFileInput.addEventListener('change', async (e) => {
  const file = e.target.files?.[0];
  e.target.value = '';
  if (!file) return;
  try {
    const text = await file.text();
    const parsed = JSON.parse(text);
    if (!Array.isArray(parsed.sessions)) {
      throw new Error('Invalid backup file: missing sessions array.');
    }
    const existing = state.store.sessions;
    const existingIds = new Set(existing.map((s) => s.id));
    const merged = [...existing];
    let added = 0;
    for (const s of parsed.sessions) {
      if (!s || !s.name || !Array.isArray(s.tabs)) continue;
      if (existingIds.has(s.id)) continue;
      merged.push(s);
      added++;
    }
    await saveSessions(merged);
    await refreshState();
    showToast(`Imported ${added} new session${added === 1 ? '' : 's'}`);
  } catch (err) {
    showToast(err.message || 'Could not import backup.');
  }
});

// Keyboard Escape goes back to sessions list
document.addEventListener('keydown', (e) => {
  if (e.key === 'Escape' && state.view !== 'sessions') {
    setView('sessions');
  }
});

// ---------- Init ----------

(async () => {
  await sendBg({ type: 'REFRESH_SNAPSHOTS' }).catch(() => {});
  await refreshState();
  setView('sessions');
})();

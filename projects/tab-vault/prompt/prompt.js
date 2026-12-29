// TabVault Save-State & New-Tab Review Prompt Window

import {
  QUICK_SESSION_NAMES,
  SESSION_COLORS,
  createFaviconElement,
  getDomainLabel,
  getStore,
  normalizeUrl,
} from '../shared/storage.js';

const els = {
  reasonPill: document.getElementById('reason-pill'),
  promptTitle: document.getElementById('prompt-title'),
  promptSubtitle: document.getElementById('prompt-subtitle'),
  queueBadge: document.getElementById('queue-badge'),
  promptBody: document.getElementById('prompt-body'),
  btnSkip: document.getElementById('btn-skip'),
  btnSkipAll: document.getElementById('btn-skip-all'),
  btnSave: document.getElementById('btn-save'),
  toast: document.getElementById('toast'),
};

const state = {
  store: null,
  activeReview: null,
  // For linked session reviews
  selectedNewUrls: new Set(),
  keptClosedUrls: new Set(),
  // For untracked window reviews
  untrackedMode: 'new-session', // 'new-session' | 'append-to-existing'
  selectedCurrentUrls: new Set(),
  newSessionName: '',
  newSessionColor: 'indigo',
  targetSessionId: '',
  toastTimer: null,
};

function showToast(msg) {
  els.toast.textContent = msg;
  els.toast.classList.add('show');
  if (state.toastTimer) clearTimeout(state.toastTimer);
  state.toastTimer = setTimeout(() => els.toast.classList.remove('show'), 2200);
}

async function sendBg(message) {
  const res = await chrome.runtime.sendMessage(message);
  if (!res?.ok) throw new Error(res?.error || 'Request failed.');
  return res;
}

function getReasonLabel(reason) {
  if (reason === 'chrome-restart') return { text: 'Chrome Restart Recovery', cls: 'pill pill-warning' };
  if (reason === 'manual-save-close') return { text: 'Before Closing Window', cls: 'pill pill-primary' };
  return { text: 'Window Closed', cls: 'pill pill-warning' };
}

function createTabChecklistItem(tab, checked, onToggle, highlight = false) {
  const label = document.createElement('label');
  label.className = `tab-item${highlight ? ' new-tab-highlight' : ''}`;

  const cb = document.createElement('input');
  cb.type = 'checkbox';
  cb.checked = checked;
  cb.addEventListener('change', () => onToggle(cb.checked));

  const fav = createFaviconElement(tab);

  const text = document.createElement('div');
  text.className = 'tab-item-text';

  const title = document.createElement('span');
  title.className = 'tab-item-title';
  title.textContent = tab.title || getDomainLabel(tab.url);

  const url = document.createElement('span');
  url.className = 'tab-item-url';
  url.textContent = getDomainLabel(tab.url);

  text.appendChild(title);
  text.appendChild(url);

  label.appendChild(cb);
  label.appendChild(fav);
  label.appendChild(text);

  if (highlight) {
    const tag = document.createElement('span');
    tag.className = 'pill pill-primary';
    tag.textContent = 'New';
    label.appendChild(tag);
  } else if (tab.pinned) {
    const tag = document.createElement('span');
    tag.className = 'pill pill-neutral';
    tag.textContent = 'Pinned';
    label.appendChild(tag);
  }

  return label;
}

function renderLinkedSessionReview(review) {
  const name = review.sessionName || 'Saved Session';
  const reasonInfo = getReasonLabel(review.reason);
  els.reasonPill.textContent = reasonInfo.text;
  els.reasonPill.className = reasonInfo.cls;
  els.promptTitle.textContent = `Save state for "${name}"?`;

  const newCount = review.newTabs?.length || 0;
  const closedCount = review.closedTabs?.length || 0;
  const parts = [];
  if (newCount > 0) parts.push(`${newCount} new tab${newCount === 1 ? '' : 's'} opened`);
  if (closedCount > 0) parts.push(`${closedCount} saved tab${closedCount === 1 ? '' : 's'} closed`);
  els.promptSubtitle.textContent = parts.length > 0 ? parts.join(' · ') : 'All saved tabs match the current window.';

  els.btnSave.textContent = review.closeWindowAfter ? 'Save & Close Window' : 'Save State';
  els.btnSkip.textContent = review.closeWindowAfter ? 'Close Without Saving' : 'Skip';

  // New tabs section
  if (newCount > 0) {
    const card = document.createElement('section');
    card.className = 'section-card';

    const head = document.createElement('div');
    head.className = 'section-head';
    const title = document.createElement('span');
    title.className = 'section-title';
    title.textContent = `New Tabs Detected (${newCount})`;

    const actions = document.createElement('div');
    actions.className = 'text-actions';
    const btnAll = document.createElement('button');
    btnAll.type = 'button';
    btnAll.className = 'text-btn';
    btnAll.textContent = 'Select all';
    const btnNone = document.createElement('button');
    btnNone.type = 'button';
    btnNone.className = 'text-btn';
    btnNone.textContent = 'None';
    actions.append(btnAll, btnNone);
    head.append(title, actions);

    const desc = document.createElement('p');
    desc.className = 'section-desc';
    desc.textContent = `Do you want to add these newly opened tabs to "${name}"?`;

    const list = document.createElement('div');
    list.className = 'tab-list';

    const renderList = () => {
      list.replaceChildren();
      for (const tab of review.newTabs) {
        const norm = normalizeUrl(tab.url);
        list.appendChild(
          createTabChecklistItem(
            tab,
            state.selectedNewUrls.has(norm),
            (checked) => {
              if (checked) state.selectedNewUrls.add(norm);
              else state.selectedNewUrls.delete(norm);
            },
            true
          )
        );
      }
    };

    btnAll.addEventListener('click', () => {
      for (const tab of review.newTabs) state.selectedNewUrls.add(normalizeUrl(tab.url));
      renderList();
    });
    btnNone.addEventListener('click', () => {
      state.selectedNewUrls.clear();
      renderList();
    });

    renderList();
    card.append(head, desc, list);
    els.promptBody.appendChild(card);
  }

  // Closed tabs section
  if (closedCount > 0) {
    const card = document.createElement('section');
    card.className = 'section-card';

    const head = document.createElement('div');
    head.className = 'section-head';
    const title = document.createElement('span');
    title.className = 'section-title';
    title.textContent = `Closed Tabs (${closedCount})`;

    const actions = document.createElement('div');
    actions.className = 'text-actions';
    const btnKeepAll = document.createElement('button');
    btnKeepAll.type = 'button';
    btnKeepAll.className = 'text-btn';
    btnKeepAll.textContent = 'Keep all';
    const btnDropAll = document.createElement('button');
    btnDropAll.type = 'button';
    btnDropAll.className = 'text-btn';
    btnDropAll.textContent = 'Remove all';
    actions.append(btnKeepAll, btnDropAll);
    head.append(title, actions);

    const desc = document.createElement('p');
    desc.className = 'section-desc';
    desc.textContent = 'Checked tabs stay saved in this session. Uncheck any tab you want removed.';

    const list = document.createElement('div');
    list.className = 'tab-list';

    const renderList = () => {
      list.replaceChildren();
      for (const tab of review.closedTabs) {
        const norm = normalizeUrl(tab.url);
        list.appendChild(
          createTabChecklistItem(tab, state.keptClosedUrls.has(norm), (checked) => {
            if (checked) state.keptClosedUrls.add(norm);
            else state.keptClosedUrls.delete(norm);
          })
        );
      }
    };

    btnKeepAll.addEventListener('click', () => {
      for (const tab of review.closedTabs) state.keptClosedUrls.add(normalizeUrl(tab.url));
      renderList();
    });
    btnDropAll.addEventListener('click', () => {
      state.keptClosedUrls.clear();
      renderList();
    });

    renderList();
    card.append(head, desc, list);
    els.promptBody.appendChild(card);
  }

  // Fallback if forced review has zero diff
  if (newCount === 0 && closedCount === 0) {
    const card = document.createElement('section');
    card.className = 'section-card';
    const p = document.createElement('p');
    p.className = 'section-desc';
    p.textContent = `"${name}" is already up to date with all ${review.currentTabs.length} tabs in this window.`;
    card.appendChild(p);
    els.promptBody.appendChild(card);
  }
}

function renderUntrackedWindowReview(review) {
  const reasonInfo = getReasonLabel(review.reason);
  els.reasonPill.textContent = reasonInfo.text;
  els.reasonPill.className = reasonInfo.cls;
  els.promptTitle.textContent = 'Save these tabs for later?';
  els.promptSubtitle.textContent = `${review.currentTabs.length} tab${review.currentTabs.length === 1 ? '' : 's'} captured from your window.`;

  els.btnSkip.textContent = review.closeWindowAfter ? 'Close Without Saving' : 'Skip';

  const sessions = state.store.sessions || [];
  const hasExisting = sessions.length > 0;

  if (!hasExisting) {
    state.untrackedMode = 'new-session';
  }

  const updateSaveLabel = () => {
    const count = state.selectedCurrentUrls.size;
    if (review.closeWindowAfter) {
      els.btnSave.textContent = `Save (${count}) & Close`;
    } else {
      els.btnSave.textContent =
        state.untrackedMode === 'append-to-existing' ? `Add (${count}) to Session` : `Save Session (${count})`;
    }
    els.btnSave.disabled = count === 0;
  };

  // Mode + destination card
  const destCard = document.createElement('section');
  destCard.className = 'section-card';

  const modeTabs = document.createElement('div');
  modeTabs.className = 'mode-tabs';

  const tabNew = document.createElement('button');
  tabNew.type = 'button';
  tabNew.className = `mode-tab${state.untrackedMode === 'new-session' ? ' active' : ''}`;
  tabNew.textContent = 'New Session';

  const tabExisting = document.createElement('button');
  tabExisting.type = 'button';
  tabExisting.className = `mode-tab${state.untrackedMode === 'append-to-existing' ? ' active' : ''}`;
  tabExisting.textContent = 'Add to Existing';
  tabExisting.disabled = !hasExisting;

  modeTabs.append(tabNew, tabExisting);
  destCard.appendChild(modeTabs);

  const fieldsContainer = document.createElement('div');
  destCard.appendChild(fieldsContainer);

  const renderDestinationFields = () => {
    tabNew.classList.toggle('active', state.untrackedMode === 'new-session');
    tabExisting.classList.toggle('active', state.untrackedMode === 'append-to-existing');
    fieldsContainer.replaceChildren();

    if (state.untrackedMode === 'new-session') {
      const group = document.createElement('div');
      group.className = 'field-group';

      const lbl = document.createElement('label');
      lbl.className = 'field-label';
      lbl.textContent = 'Session Name';

      const input = document.createElement('input');
      input.type = 'text';
      input.className = 'input';
      input.placeholder = 'e.g., Education, Entertainment…';
      input.value = state.newSessionName;
      input.addEventListener('input', () => {
        state.newSessionName = input.value;
      });

      const chips = document.createElement('div');
      chips.className = 'chip-row';
      for (const name of QUICK_SESSION_NAMES) {
        const chip = document.createElement('button');
        chip.type = 'button';
        chip.className = 'chip';
        chip.textContent = name;
        chip.addEventListener('click', () => {
          state.newSessionName = name;
          input.value = name;
          input.focus();
        });
        chips.appendChild(chip);
      }

      const colorPicker = document.createElement('div');
      colorPicker.className = 'color-picker';
      const renderSwatches = () => {
        colorPicker.replaceChildren();
        for (const c of SESSION_COLORS) {
          const sw = document.createElement('button');
          sw.type = 'button';
          sw.className = `color-swatch${state.newSessionColor === c.id ? ' selected' : ''}`;
          sw.style.background = c.hex;
          sw.title = c.label;
          sw.addEventListener('click', () => {
            state.newSessionColor = c.id;
            renderSwatches();
          });
          colorPicker.appendChild(sw);
        }
      };
      renderSwatches();

      group.append(lbl, input, chips, colorPicker);
      fieldsContainer.appendChild(group);
    } else {
      const group = document.createElement('div');
      group.className = 'field-group';

      const lbl = document.createElement('label');
      lbl.className = 'field-label';
      lbl.textContent = 'Choose Saved Session';

      const select = document.createElement('select');
      select.className = 'select-input';
      sessions.forEach((s, idx) => {
        const opt = document.createElement('option');
        opt.value = s.id;
        opt.textContent = `${idx + 1}. ${s.name} (${s.tabs?.length || 0} tabs)`;
        if (s.id === state.targetSessionId) opt.selected = true;
        select.appendChild(opt);
      });
      if (!state.targetSessionId && sessions[0]) {
        state.targetSessionId = sessions[0].id;
      }
      select.addEventListener('change', () => {
        state.targetSessionId = select.value;
      });

      group.append(lbl, select);
      fieldsContainer.appendChild(group);
    }

    updateSaveLabel();
  };

  tabNew.addEventListener('click', () => {
    state.untrackedMode = 'new-session';
    renderDestinationFields();
  });
  tabExisting.addEventListener('click', () => {
    if (!hasExisting) return;
    state.untrackedMode = 'append-to-existing';
    renderDestinationFields();
  });

  renderDestinationFields();
  els.promptBody.appendChild(destCard);

  // Tabs checklist card
  const tabsCard = document.createElement('section');
  tabsCard.className = 'section-card';

  const head = document.createElement('div');
  head.className = 'section-head';
  const title = document.createElement('span');
  title.className = 'section-title';
  title.textContent = `Tabs to Save (${review.currentTabs.length})`;
  const actions = document.createElement('div');
  actions.className = 'text-actions';
  const btnAll = document.createElement('button');
  btnAll.type = 'button';
  btnAll.className = 'text-btn';
  btnAll.textContent = 'All';
  const btnNone = document.createElement('button');
  btnNone.type = 'button';
  btnNone.className = 'text-btn';
  btnNone.textContent = 'None';
  actions.append(btnAll, btnNone);
  head.append(title, actions);

  const list = document.createElement('div');
  list.className = 'tab-list';
  const renderList = () => {
    list.replaceChildren();
    for (const tab of review.currentTabs) {
      const norm = normalizeUrl(tab.url);
      list.appendChild(
        createTabChecklistItem(tab, state.selectedCurrentUrls.has(norm), (checked) => {
          if (checked) state.selectedCurrentUrls.add(norm);
          else state.selectedCurrentUrls.delete(norm);
          updateSaveLabel();
        })
      );
    }
  };

  btnAll.addEventListener('click', () => {
    for (const tab of review.currentTabs) state.selectedCurrentUrls.add(normalizeUrl(tab.url));
    renderList();
    updateSaveLabel();
  });
  btnNone.addEventListener('click', () => {
    state.selectedCurrentUrls.clear();
    renderList();
    updateSaveLabel();
  });

  renderList();
  tabsCard.append(head, list);
  els.promptBody.appendChild(tabsCard);
}

function loadNextReview() {
  const reviews = state.store.pendingReviews || [];
  if (reviews.length === 0) {
    window.close();
    return;
  }

  state.activeReview = reviews[0];
  els.queueBadge.classList.toggle('hidden', reviews.length <= 1);
  els.queueBadge.textContent = `1 of ${reviews.length}`;
  els.btnSkipAll.classList.toggle('hidden', reviews.length <= 1);

  els.promptBody.replaceChildren();
  els.btnSave.disabled = false;

  if (state.activeReview.sessionId) {
    // Linked session review: pre-check all new tabs AND keep all closed tabs by default
    state.selectedNewUrls = new Set((state.activeReview.newTabs || []).map((t) => normalizeUrl(t.url)));
    state.keptClosedUrls = new Set((state.activeReview.closedTabs || []).map((t) => normalizeUrl(t.url)));
    renderLinkedSessionReview(state.activeReview);
  } else {
    state.selectedCurrentUrls = new Set(
      (state.activeReview.currentTabs || []).map((t) => normalizeUrl(t.url))
    );
    state.untrackedMode = 'new-session';
    state.newSessionName = '';
    state.newSessionColor = SESSION_COLORS[state.store.sessions.length % SESSION_COLORS.length].id;
    state.targetSessionId = state.store.sessions[0]?.id || '';
    renderUntrackedWindowReview(state.activeReview);
  }
}

els.btnSave.addEventListener('click', async () => {
  const review = state.activeReview;
  if (!review) return;

  try {
    els.btnSave.disabled = true;

    if (review.sessionId) {
      await sendBg({
        type: 'APPLY_REVIEW_DECISION',
        reviewId: review.id,
        mode: 'update',
        selectedNewTabUrls: Array.from(state.selectedNewUrls),
        keptClosedTabUrls: Array.from(state.keptClosedUrls),
        closeWindowAfter: Boolean(review.closeWindowAfter),
      });
    } else if (state.untrackedMode === 'append-to-existing') {
      if (!state.targetSessionId) {
        showToast('Choose a session first.');
        els.btnSave.disabled = false;
        return;
      }
      await sendBg({
        type: 'APPLY_REVIEW_DECISION',
        reviewId: review.id,
        mode: 'append-to-existing',
        targetSessionId: state.targetSessionId,
        selectedCurrentTabUrls: Array.from(state.selectedCurrentUrls),
        closeWindowAfter: Boolean(review.closeWindowAfter),
      });
    } else {
      const name = state.newSessionName.trim();
      if (!name) {
        showToast('Please enter a session name.');
        els.btnSave.disabled = false;
        return;
      }
      await sendBg({
        type: 'APPLY_REVIEW_DECISION',
        reviewId: review.id,
        mode: 'new-session',
        newSessionName: name,
        newSessionColor: state.newSessionColor,
        selectedCurrentTabUrls: Array.from(state.selectedCurrentUrls),
        closeWindowAfter: Boolean(review.closeWindowAfter),
      });
    }

    state.store = await getStore();
    if (state.store.pendingReviews.length === 0) {
      window.close();
    } else {
      loadNextReview();
      showToast('Saved!');
    }
  } catch (err) {
    els.btnSave.disabled = false;
    showToast(err.message);
  }
});

els.btnSkip.addEventListener('click', async () => {
  const review = state.activeReview;
  if (!review) return;
  try {
    await sendBg({
      type: 'DISMISS_REVIEW',
      reviewId: review.id,
      closeWindowAfter: Boolean(review.closeWindowAfter),
    });
    state.store = await getStore();
    loadNextReview();
  } catch (err) {
    showToast(err.message);
  }
});

els.btnSkipAll.addEventListener('click', async () => {
  try {
    await sendBg({ type: 'DISMISS_REVIEW', dismissAll: true });
    window.close();
  } catch (err) {
    showToast(err.message);
  }
});

// Init
(async () => {
  state.store = await getStore();
  loadNextReview();
})();

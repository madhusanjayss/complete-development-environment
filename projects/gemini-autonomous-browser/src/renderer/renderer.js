(() => {
  const api = window.geminiAgent;
  if (!api) return;

  let selectedFiles = [];

  const logsEl = document.getElementById("logs");
  const sessionListEl = document.getElementById("session-list");
  const taskListEl = document.getElementById("task-list");
  const pillCdp = document.getElementById("pill-cdp");
  const pillGemini = document.getElementById("pill-gemini");
  const addressInput = document.getElementById("address-input");
  const filesLabel = document.getElementById("selected-files-label");

  function log(msg) {
    const line = `[${new Date().toLocaleTimeString()}] ${msg}\n`;
    logsEl.textContent = (logsEl.textContent + line).slice(-10000);
    logsEl.scrollTop = logsEl.scrollHeight;
  }

  async function refreshLists() {
    const sessions = await api.listSessions();
    sessionListEl.innerHTML = "";
    for (const s of sessions) {
      const li = document.createElement("li");
      li.textContent = s.title;
      sessionListEl.appendChild(li);
    }

    const tasks = await api.listTasks();
    taskListEl.innerHTML = "";
    for (const t of tasks.slice(0, 12)) {
      const li = document.createElement("li");
      li.textContent = `${t.type} · ${t.state} (${t.progress}%)`;
      taskListEl.appendChild(li);
    }
  }

  async function refreshStatus() {
    const state = await api.getBrowserState();
    document.getElementById("api-endpoint").textContent = state.apiUrl;
    if (state.url) addressInput.value = state.url;
    pillCdp.textContent = state.cdpConnected ? "CDP: Connected" : "CDP: Connecting";
    pillCdp.className = `pill ${state.cdpConnected ? "ok" : "warn"}`;

    const g = await api.getGeminiStatus();
    if (g.authenticated) {
      pillGemini.textContent = g.generating ? "Gemini: Generating" : "Gemini: Ready";
      pillGemini.className = "pill ok";
    } else {
      pillGemini.textContent = "Gemini: Sign In";
      pillGemini.className = "pill warn";
    }

    if (api.getPoolStatus) {
      const pool = await api.getPoolStatus();
      const pillPool = document.getElementById("pill-pool");
      if (pillPool) {
        pillPool.textContent = `Pool: ${pool.activeTabs}/${pool.maxParallelTabs}`;
      }
    }
  }

  document.getElementById("btn-back").addEventListener("click", () => api.goBack());
  document.getElementById("btn-forward").addEventListener("click", () => api.goForward());
  document.getElementById("btn-reload").addEventListener("click", () => api.reload());
  document.getElementById("btn-open-aistudio")?.addEventListener("click", () => api.navigate("https://aistudio.google.com/prompts/new_chat"));
  document.getElementById("btn-open-gemini")?.addEventListener("click", () => api.navigate("https://gemini.google.com/app"));
  document.getElementById("btn-open-flow")?.addEventListener("click", () => api.navigate("https://labs.google/fx/tools/flow"));
  document.getElementById("btn-open-notebooklm")?.addEventListener("click", () => api.navigate("https://notebooklm.google.com/"));
  document.getElementById("address-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    await api.navigate(addressInput.value.trim());
  });
  document.getElementById("btn-theme").addEventListener("click", () => {
    const root = document.documentElement;
    root.dataset.theme = root.dataset.theme === "dark" ? "light" : "dark";
  });
  document.getElementById("btn-new-session").addEventListener("click", async () => {
    await api.createSession(`Session ${new Date().toLocaleTimeString()}`);
    await refreshLists();
  });
  document.getElementById("btn-pick-files").addEventListener("click", async () => {
    selectedFiles = await api.pickFiles();
    filesLabel.textContent = `${selectedFiles.length} file(s)`;
  });
  document.getElementById("btn-run-task").addEventListener("click", async () => {
    const provider = document.getElementById("task-provider")?.value || "auto";
    const type = document.getElementById("task-type").value;
    const mode = document.getElementById("task-mode").value;
    const instructions = document.getElementById("task-instructions").value.trim();
    const synthesize = Boolean(document.getElementById("chk-synthesize")?.checked);
    if (!instructions) {
      log("Please enter instructions before launching a task.");
      return;
    }

    if (type === "notebooklm" && api.askNotebookLm) {
      log(`Sending query to Google NotebookLM (${selectedFiles.length} source file(s))...`);
      const res = await api.askNotebookLm({ question: instructions, filePaths: selectedFiles });
      log(`NotebookLM answered: ${(res.response || "").slice(0, 240)}`);
    } else if ((type === "flow_image" || type === "flow_video") && api.generateWithFlow) {
      const flowType = type === "flow_image" ? "image" : "video";
      log(`Launching Google Flow ${flowType} generation...`);
      const res = await api.generateWithFlow({
        type: flowType,
        prompt: instructions,
        referenceFiles: selectedFiles
      });
      log(`Flow ${flowType} done: ${res.mediaUrls?.length || 0} asset(s) created.`);
    } else if (type === "video" && selectedFiles.length > 1 && api.analyzeBatch) {
      log(`Launching parallel batch of ${selectedFiles.length} videos (up to 4 tabs, provider=${provider})...`);
      const batch = await api.analyzeBatch({
        videos: selectedFiles.map((filePath) => ({ filePath, instructions, mode, provider })),
        synthesizeCombinedInGeminiWeb: synthesize,
        synthesisGoal: instructions
      });
      log(`Batch done: ${batch.results.filter((r) => r.state === "completed").length}/${batch.results.length} succeeded.`);
    } else if (type === "video" && selectedFiles.length === 1 && api.analyzeHybrid) {
      log(`Launching hybrid video pipeline (provider=${provider}, synthesize=${synthesize})...`);
      const task = await api.analyzeHybrid({
        filePath: selectedFiles[0],
        instructions,
        mode,
        provider,
        synthesizeWithGeminiWeb: synthesize
      });
      log(`Task ${task.id}: ${task.state} via ${task.providerUsed || provider}`);
    } else {
      const task = await api.createTask({ type, mode, instructions, files: selectedFiles });
      log(`Task created: ${task.id} (${task.type}/${task.mode})`);
    }
    await refreshLists();
  });

  api.onEvent((evt) => {
    if (evt && evt.type) {
      log(`${evt.type}: ${evt.payload?.message || evt.payload?.state || ""}`);
      void refreshLists();
    }
  });
  api.onStatus((status) => {
    log(`Connected. API: ${status.apiUrl}`);
    void refreshStatus();
  });
  api.onLog((msg) => log(msg));

  void refreshLists();
  void refreshStatus();
  setInterval(() => void refreshStatus(), 5000);
})();

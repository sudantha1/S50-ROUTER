const V2RAY_BASE = "http://192.168.8.1:90/cgi-bin/control";
const V2RAY_TOKEN = "s50";
const MAX_PING_POINTS = 20;

const pingHistory = [];
let pollTimer = null;
let pollMs = 3000;
let isPolling = false;
let isActionBusy = false;

const el = (id) => document.getElementById(id);

/* ==================== Helpers ==================== */
function escapeHtml(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function addLog(msg, type = "info") {
  const box = el("logBox");
  const time = new Date().toLocaleTimeString([], { hour12: false, hour: "2-digit", minute: "2-digit", second: "2-digit" });
  const div = document.createElement("div");
  div.className = `log-entry ${type}`;
  div.innerHTML = `<span class="t">[${time}]</span><span class="m">${escapeHtml(msg)}</span>`;
  box.appendChild(div);
  box.scrollTop = box.scrollHeight;
  while (box.children.length > 50) box.removeChild(box.firstChild);
}

function setBusy(busy, label = "Ready") {
  isActionBusy = busy;
  el("busyBadge").textContent = label;
  ["startBtn", "stopBtn", "restartBtn", "pingBtn", "quickPingBtn", "importBtn", "udpSwitch", "autoStartSwitch"].forEach((id) => {
    const node = el(id);
    if (node) node.disabled = busy;
  });
}

async function fetchJson(action, extraParams = {}) {
  const params = new URLSearchParams({ action, ...extraParams });
  const res = await fetch(`${V2RAY_BASE}?${params.toString()}`, { cache: "no-store" });
  if (!res.ok) throw new Error(`HTTP ${res.status}`);
  return await res.json();
}

async function fetchText(action, extraParams = {}) {
  const qs = [
    `action=${encodeURIComponent(action)}`,
    `token=${encodeURIComponent(V2RAY_TOKEN)}`,
    ...Object.entries(extraParams).map(([k, v]) => `${encodeURIComponent(k)}=${encodeURIComponent(v)}`)
  ].join("&");

  const res = await fetch(`${V2RAY_BASE}?${qs}`, { cache: "no-store" });
  if (!res.ok) throw new Error(`HTTP ${res.status}`);
  return (await res.text()).trim();
}

async function postApplyLink(name, link) {
  const url = `${V2RAY_BASE}?action=apply&token=${encodeURIComponent(V2RAY_TOKEN)}&name=${encodeURIComponent(name)}`;
  const res = await fetch(url, {
    method: "POST",
    headers: { "Content-Type": "text/plain; charset=UTF-8" },
    body: link,
    cache: "no-store"
  });
  if (!res.ok) throw new Error(`HTTP ${res.status}`);
  return (await res.text()).trim();
}

/* ==================== Ping Sparkline ==================== */
function drawPingChart() {
  const canvas = el("pingChart");
  const dpr = window.devicePixelRatio || 1;
  const rect = canvas.getBoundingClientRect();
  const w = Math.max(10, Math.round(rect.width));
  const h = Math.max(10, Math.round(rect.height));
  if (canvas.width !== Math.round(w * dpr) || canvas.height !== Math.round(h * dpr)) {
    canvas.width = Math.round(w * dpr);
    canvas.height = Math.round(h * dpr);
  }
  const ctx = canvas.getContext("2d");
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  ctx.clearRect(0, 0, w, h);

  if (pingHistory.length < 2) return;
  const maxVal = Math.max(300, ...pingHistory) * 1.15;
  const padTop = 6;
  const usableH = h - padTop - 2;

  const pts = pingHistory.map((v, i) => ({
    x: (i / (Math.max(2, pingHistory.length) - 1)) * w,
    y: padTop + (1 - Math.min(maxVal, v) / maxVal) * usableH
  }));

  ctx.beginPath();
  ctx.moveTo(pts[0].x, pts[0].y);
  for (let i = 1; i < pts.length; i++) {
    const xc = (pts[i - 1].x + pts[i].x) / 2;
    const yc = (pts[i - 1].y + pts[i].y) / 2;
    ctx.quadraticCurveTo(pts[i - 1].x, pts[i - 1].y, xc, yc);
  }
  const last = pts[pts.length - 1];
  ctx.lineTo(last.x, last.y);
  ctx.strokeStyle = "#a855f7";
  ctx.lineWidth = 2;
  ctx.stroke();

  ctx.lineTo(last.x, h);
  ctx.lineTo(pts[0].x, h);
  ctx.closePath();
  const grad = ctx.createLinearGradient(0, 0, 0, h);
  grad.addColorStop(0, "rgba(168, 85, 247, 0.30)");
  grad.addColorStop(1, "rgba(168, 85, 247, 0.0)");
  ctx.fillStyle = grad;
  ctx.fill();
}

/* ==================== Status, IP & Profiles ==================== */
function renderStatus(st) {
  const xrayUp = st.xray === "running";
  const tunUp = st.tun2socks === "running";
  const tun0Up = st.tun0 === "up";
  const watchUp = st.watchdog === "running";
  const udpOn = String(st.udp) === "1";

  const pill = el("v2StatusPill");
  if (xrayUp && (tunUp || !udpOn)) {
    pill.className = "pill live";
    el("v2StatusText").textContent = `Connected · ${st.runtime && st.runtime !== "0" ? st.runtime : "Active"}`;
  } else if (xrayUp) {
    pill.className = "pill";
    el("v2StatusText").textContent = "Xray Running · Tunnel Off";
  } else {
    pill.className = "pill err";
    el("v2StatusText").textContent = "Stopped";
  }

  // KPI 1: Xray
  el("xrayVal").textContent = xrayUp ? "Running" : "Stopped";
  el("xrayVal").className = `kpi-val ${xrayUp ? "c-good" : "c-weak"}`;
  el("runtimeSub").textContent = `Runtime: ${st.runtime && st.runtime !== "0" ? st.runtime : "0s"}`;
  el("watchdogLbl").textContent = `Watchdog: ${watchUp ? "ON" : "OFF"}`;
  el("watchdogLbl").className = watchUp ? "c-good" : "c-weak";

  // KPI 2: Tunnel Interface (reflects UDP/TCP state accurately when Xray is running)
  if (!xrayUp) {
    el("tunVal").textContent = "Stopped";
    el("tunVal").className = "kpi-val c-weak";
  } else if (tunUp) {
    el("tunVal").textContent = "Active";
    el("tunVal").className = "kpi-val c-good";
  } else if (!udpOn) {
    el("tunVal").textContent = "TCP Only";
    el("tunVal").className = "kpi-val c-fair";
  } else {
    el("tunVal").textContent = "Stopped";
    el("tunVal").className = "kpi-val c-weak";
  }

  el("tun0Lbl").textContent = `tun0: ${String(st.tun0 || "-").toUpperCase()}`;
  el("tun0Lbl").className = tun0Up ? "c-good" : (!udpOn && xrayUp ? "c-fair" : "c-weak");
  el("protoSub").textContent = `Protocol: ${String(st.protocol || "-").toUpperCase()} · Net: ${String(st.network || "-").toUpperCase()}`;

  // Detailed KV Rows
  el("detServer").textContent = st.server || "-";
  el("detProtoNet").textContent = `${String(st.protocol || "-").toUpperCase()} / ${String(st.network || "-").toUpperCase()}`;
  el("detServices").innerHTML = `
    <span class="${xrayUp ? "c-good" : "c-weak"}">${escapeHtml(st.xray || "-")}</span> /
    <span class="${tunUp ? "c-good" : (!udpOn && xrayUp ? "c-fair" : "c-weak")}">${escapeHtml(st.tun2socks || "-")}</span> /
    <span class="${tun0Up ? "c-good" : (!udpOn && xrayUp ? "c-fair" : "c-weak")}">${escapeHtml(st.tun0 || "-")}</span>
  `;
  el("detWatchdog").textContent = watchUp ? "Running" : "Stopped";
  el("detWatchdog").className = `v ${watchUp ? "c-good" : "c-weak"}`;

  // UDP Routes Switch
  if (!isActionBusy) {
    el("udpSwitch").checked = udpOn;
  }
  el("udpLbl").textContent = udpOn ? "Enabled" : "Disabled (TCP+DNS)";
  el("udpLbl").style.color = udpOn ? "#34d399" : "#fbbf24";

  // Auto Start Switch
  const autoOn = String(st.autostart) === "1";
  if (!isActionBusy) {
    el("autoStartSwitch").checked = autoOn;
  }
  el("autoStartLbl").textContent = autoOn ? "Enabled" : "Disabled";
  el("autoStartLbl").style.color = autoOn ? "#34d399" : "#94a3b8";
}

async function fetchStatus() {
  if (isPolling) return;
  isPolling = true;
  try {
    const st = await fetchJson("status");
    renderStatus(st);
  } catch {
    el("v2StatusPill").className = "pill err";
    el("v2StatusText").textContent = "Port 90 Offline";
  } finally {
    isPolling = false;
  }
}

async function fetchPublicIp() {
  try {
    el("ipVal").textContent = "Checking...";
    const data = await fetchJson("ip");
    el("ipVal").textContent = data.ip || "-";
    const countryTxt = data.country
      ? `${data.country}${data.country_code ? ` (${data.country_code})` : ""}`
      : "-";
    el("countrySub").textContent = `Exit: ${countryTxt}`;
  } catch {
    el("ipVal").textContent = "Failed";
    el("countrySub").textContent = "Could not detect Public IP";
  }
}

async function runPingTest() {
  if (isActionBusy) return;
  setBusy(true, "Pinging...");
  try {
    el("pingSub").textContent = "Testing proxy latency...";
    const data = await fetchJson("ping");
    const raw = data?.ping || "-";
    const ms = parseInt(raw, 10);

    el("pingVal").textContent = raw;
    if (!isNaN(ms)) {
      el("pingVal").className = `kpi-val ${ms <= 150 ? "c-good" : ms <= 450 ? "c-fair" : "c-weak"}`;
      pingHistory.push(ms);
      if (pingHistory.length > MAX_PING_POINTS) pingHistory.shift();
      const avg = Math.round(pingHistory.reduce((a, b) => a + b, 0) / pingHistory.length);
      el("pingSub").textContent = `Avg: ${avg}ms · Samples: ${pingHistory.length}`;
      drawPingChart();
    } else {
      el("pingSub").textContent = "Ping completed";
    }
    addLog(`Ping result: ${raw}`, "info");
  } catch (err) {
    el("pingVal").textContent = "Timeout";
    el("pingVal").className = "kpi-val c-weak";
    addLog(`Ping failed: ${err.message}`, "err");
  } finally {
    setBusy(false, "Ready");
  }
}

async function fetchProfiles() {
  try {
    const data = await fetchJson("profile_list");
    const profiles = Array.isArray(data?.profiles) ? data.profiles : [];
    el("profileCountLbl").textContent = `(${profiles.length})`;

    const listEl = el("profilesList");
    if (!profiles.length) {
      listEl.innerHTML = `<div style="text-align:center; color: var(--text-muted); padding: 20px;">No saved profiles found.</div>`;
      return;
    }

    listEl.innerHTML = profiles
      .map((p) => {
        const isCurrent = String(p.current) === "1";
        const nameEsc = escapeHtml(p.name || p.id);
        const idEsc = escapeHtml(p.id);
        return `
          <div class="profile-item ${isCurrent ? "active" : ""}">
            <div class="profile-info">
              <div class="profile-name">
                <span>${nameEsc}</span>
                ${isCurrent ? `<span class="tag t-active">ACTIVE</span>` : ""}
              </div>
              <div class="profile-server">${escapeHtml(p.server || "-")}</div>
              <div class="tag-row">
                <span class="tag t-proto">${escapeHtml(p.protocol || "-")}</span>
                <span class="tag t-net">${escapeHtml(p.network || "-")}</span>
                <span class="tag t-sec">${escapeHtml(p.security || "none")}</span>
              </div>
            </div>
            <div class="profile-actions">
              ${
                isCurrent
                  ? `<button class="btn btn-sm btn-success" disabled>✓ Active</button>
                     <button class="btn btn-sm btn-danger" disabled title="Active profile — switch to another profile first">🗑</button>`
                  : `<button class="btn btn-sm btn-primary activate-profile-btn" data-id="${idEsc}" data-name="${nameEsc}">⚡ Activate</button>
                     <button class="btn btn-sm btn-danger delete-profile-btn" data-id="${idEsc}" data-name="${nameEsc}" title="Delete Profile">🗑</button>`
              }
            </div>
          </div>
        `;
      })
      .join("");
  } catch (err) {
    el("profilesList").innerHTML = `<div style="text-align:center; color: #f87171; padding: 20px;">Failed to load profiles (${escapeHtml(err.message)})</div>`;
  }
}

/* ==================== Service, Toggle & Profile Actions ==================== */
async function runServiceAction(action, label) {
  if (isActionBusy) return;
  setBusy(true, `${label}...`);
  addLog(`Sending "${action}" command...`, "info");

  try {
    const msg = await fetchText(action);
    addLog(msg || `${label} completed.`, msg.toUpperCase().startsWith("ERROR") ? "err" : "ok");
    await fetchStatus();
    if (action === "start" || action === "restart") {
      setTimeout(fetchPublicIp, 2200);
    }
  } catch (err) {
    addLog(`${label} failed: ${err.message}`, "err");
  } finally {
    setBusy(false, "Ready");
  }
}

async function toggleUdp(enable) {
  if (isActionBusy) return;
  const action = enable ? "udp_on" : "udp_off";
  setBusy(true, "Updating UDP...");
  addLog(`${enable ? "Enabling" : "Disabling"} UDP routes (proxy will restart)...`, "info");

  try {
    const msg = await fetchText(action);
    addLog(msg || `UDP ${enable ? "enabled" : "disabled"}`, msg.toUpperCase().startsWith("ERROR") ? "err" : "ok");
    await fetchStatus();
    setTimeout(fetchPublicIp, 2500);
  } catch (err) {
    addLog(`UDP toggle failed: ${err.message}`, "err");
    el("udpSwitch").checked = !enable;
  } finally {
    setBusy(false, "Ready");
  }
}

async function toggleAutoStart(enable) {
  if (isActionBusy) return;
  const action = enable ? "autostart_on" : "autostart_off";
  setBusy(true, "Saving...");
  try {
    const msg = await fetchText(action);
    addLog(msg || `Autostart ${enable ? "enabled" : "disabled"}`, msg.toUpperCase().startsWith("ERROR") ? "err" : "ok");
    await fetchStatus();
  } catch (err) {
    addLog(`Autostart update failed: ${err.message}`, "err");
    el("autoStartSwitch").checked = !enable;
  } finally {
    setBusy(false, "Ready");
  }
}

async function importNewServer() {
  if (isActionBusy) return;
  const link = el("importLinkInput").value.trim();
  const name = el("importNameInput").value.trim();

  if (!/^(vless|vmess|trojan):\/\//i.test(link)) {
    addLog("Invalid link: must start with vless://, vmess://, or trojan://", "err");
    return;
  }
  if (!name) {
    addLog("Please enter a Profile Name before importing.", "err");
    el("importNameInput").focus();
    return;
  }

  setBusy(true, "Importing...");
  addLog(`Importing profile "${name}"...`, "info");

  try {
    const msg = await postApplyLink(name, link);
    const isErr = msg.toUpperCase().startsWith("ERROR");
    addLog(msg || `Imported profile "${name}".`, isErr ? "err" : "ok");
    if (!isErr) {
      el("importLinkInput").value = "";
      el("importNameInput").value = "";
    }
    await Promise.all([fetchStatus(), fetchProfiles()]);
    setTimeout(fetchPublicIp, 2500);
  } catch (err) {
    addLog(`Import failed: ${err.message}`, "err");
  } finally {
    setBusy(false, "Ready");
  }
}

async function activateProfile(id, name) {
  if (isActionBusy) return;
  setBusy(true, "Switching...");
  addLog(`Activating profile "${name}"...`, "info");

  try {
    const msg = await fetchText("profile_select", { id });
    addLog(msg || `Activated ${name}`, msg.toUpperCase().startsWith("ERROR") ? "err" : "ok");
    await Promise.all([fetchStatus(), fetchProfiles()]);
    setTimeout(fetchPublicIp, 2200);
  } catch (err) {
    addLog(`Profile switch failed: ${err.message}`, "err");
  } finally {
    setBusy(false, "Ready");
  }
}

async function deleteProfile(id, name) {
  if (isActionBusy) return;
  if (!confirm(`Delete saved profile "${name}"?`)) return;

  setBusy(true, "Deleting...");
  addLog(`Deleting profile "${name}"...`, "info");

  try {
    const msg = await fetchText("profile_delete", { id });
    const isErr = msg.toUpperCase().startsWith("ERROR");
    addLog(msg || `Deleted profile "${name}".`, isErr ? "err" : "ok");
    await fetchProfiles();
  } catch (err) {
    addLog(`Delete failed: ${err.message}`, "err");
  } finally {
    setBusy(false, "Ready");
  }
}

function restartPolling() {
  if (pollTimer) clearInterval(pollTimer);
  pollTimer = setInterval(fetchStatus, pollMs);
}

/* ==================== Event Listeners ==================== */
el("startBtn").addEventListener("click", () => runServiceAction("start", "Starting"));
el("stopBtn").addEventListener("click", () => runServiceAction("stop", "Stopping"));
el("restartBtn").addEventListener("click", () => runServiceAction("restart", "Restarting"));
el("pingBtn").addEventListener("click", runPingTest);
el("quickPingBtn").addEventListener("click", runPingTest);
el("checkIpBtn").addEventListener("click", fetchPublicIp);
el("reloadProfilesBtn").addEventListener("click", fetchProfiles);
el("importBtn").addEventListener("click", importNewServer);

el("importLinkInput").addEventListener("input", () => {
  const raw = el("importLinkInput").value.trim();
  if (!el("importNameInput").value.trim() && raw.includes("#")) {
    const hashPart = raw.split("#").slice(1).join("#").trim();
    if (hashPart) {
      try {
        el("importNameInput").value = decodeURIComponent(hashPart);
      } catch {
        el("importNameInput").value = hashPart;
      }
    }
  }
});

el("udpSwitch").addEventListener("change", (e) => toggleUdp(e.target.checked));
el("autoStartSwitch").addEventListener("change", (e) => toggleAutoStart(e.target.checked));

el("profilesList").addEventListener("click", (e) => {
  const actBtn = e.target.closest(".activate-profile-btn");
  if (actBtn) {
    activateProfile(actBtn.dataset.id, actBtn.dataset.name);
    return;
  }
  const delBtn = e.target.closest(".delete-profile-btn");
  if (delBtn) {
    deleteProfile(delBtn.dataset.id, delBtn.dataset.name);
  }
});

el("refreshAllBtn").addEventListener("click", async () => {
  await Promise.all([fetchStatus(), fetchProfiles(), fetchPublicIp()]);
});

el("pollSelect").addEventListener("change", () => {
  pollMs = parseInt(el("pollSelect").value, 10) || 3000;
  restartPolling();
});

window.addEventListener("resize", drawPingChart);

window.addEventListener("DOMContentLoaded", async () => {
  await Promise.all([fetchStatus(), fetchProfiles()]);
  fetchPublicIp();
  restartPolling();
});
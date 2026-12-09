const ROUTER_URL = "http://192.168.8.1";
const CGI_URL = `${ROUTER_URL}/cgi-bin/http.cgi`;
const SUPPORTED_4G_BANDS = [1, 3, 5, 8, 38, 40, 41];
const MAX_POINTS = 60;
const SMS_PAGE_SIZE = 10;

// History buffers
const timeLabels = [];
const sinrHist = [];
const rsrpHist = [];
const rsrqHist = [];
const cpuHist = [];
const dlHist = []; // Mbps
const ulHist = []; // Mbps

// Connected clients & Router Blacklist state (subcmd "1" = 2.4G, subcmd "0" = 5G)
let allClients = [];
let clientFilter = "ALL";
const macFilterState = {
  "1": { macfilter: "close", maclist: [] },
  "0": { macfilter: "close", maclist: [] }
};

// SMS Center State
const smsState = {
  tab: "inbox", // "inbox" | "outbox" | "compose"
  inboxPage: 1,
  outboxPage: 1,
  inboxTotal: 0,
  inboxUnread: 0,
  outboxTotal: 0,
  inboxItems: [],
  outboxItems: [],
  maxLen: 640,
  maxSize: 500,
  smsc: "-",
  settingsLoaded: false,
  activeReadMsg: null
};

// Animated gauge state
const gaugeState = {
  dlCurrent: 0,
  dlTarget: 0,
  ulCurrent: 0,
  ulTarget: 0,
  peakDl: 0,
  peakUl: 0
};

let pollTimer = null;
let pollMs = 2000;
let isUpdating = false;
let bandUiInitialized = false;
let latestBandInfo = {
  band_4g_switch: "1",
  band_4g_mask: "81",
  band_3g_switch: "0",
  band_3g_mask: "91"
};

let speedHoverIdx = -1;
let signalHoverIdx = -1;

const el = (id) => document.getElementById(id);

/* ==================== Storage & Auth ==================== */
function getStorage(keys) {
  return new Promise((resolve) => chrome.storage.local.get(keys, (res) => resolve(res || {})));
}
function setStorage(obj) {
  return new Promise((resolve) => chrome.storage.local.set(obj, () => resolve()));
}

async function sha256Hex(str) {
  const data = new TextEncoder().encode(str);
  const hashBuffer = await crypto.subtle.digest("SHA-256", data);
  return Array.from(new Uint8Array(hashBuffer))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

async function postCgi(payload) {
  const res = await fetch(CGI_URL, {
    method: "POST",
    headers: {
      "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8",
      "X-Requested-With": "XMLHttpRequest"
    },
    body: JSON.stringify(payload),
    credentials: "include"
  });
  if (!res.ok) throw new Error(`HTTP ${res.status}`);
  return await res.json();
}

async function performLogin(username, password, currentSid = "") {
  if (!username || !password) throw new Error("Missing router credentials");

  const tokenRes = await postCgi({ cmd: 232, method: "GET", language: "EN", sessionId: currentSid });
  const token = tokenRes?.token || "";
  if (!token) throw new Error("Failed to fetch login token");

  const hashedPasswd = await sha256Hex(token + password);
  const loginRes = await postCgi({
    cmd: 100,
    method: "POST",
    sessionId: currentSid,
    username,
    passwd: hashedPasswd,
    isAutoUpgrade: "0",
    subcmd: 0,
    language: "EN"
  });

  const newSid = loginRes?.sessionId || "";
  if (!loginRes?.success || !newSid) throw new Error(loginRes?.message || "Login failed");

  await setStorage({ zlt_sid: newSid });
  return newSid;
}

async function sendAuthedCgi(makePayload) {
  const store = await getStorage(["zlt_user", "zlt_pass", "zlt_sid"]);
  const username = el("userInput").value.trim() || store.zlt_user || "";
  const password = el("passInput").value || store.zlt_pass || "";
  let sid = store.zlt_sid || "";

  let res = await postCgi(makePayload(sid));
  if (!res?.success && res?.message === "NO_AUTH" && username && password) {
    sid = await performLogin(username, password, sid);
    res = await postCgi(makePayload(sid));
  }
  return res;
}

/* ==================== Base64 UTF-8 Helpers ==================== */
function b64ToUtf8(b64) {
  try {
    const bin = atob(String(b64).trim());
    const bytes = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
    return new TextDecoder("utf-8", { fatal: false }).decode(bytes);
  } catch {
    return String(b64 || "");
  }
}

function utf8ToB64(str) {
  const bytes = new TextEncoder().encode(str);
  let bin = "";
  for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
  return btoa(bin);
}

/* ==================== Parsers & Formatters ==================== */
function parseSpeedToMbps(str) {
  if (!str) return 0;
  const m = String(str).trim().match(/([\d.]+)\s*([GMK]?B?b?\/?s?)/i);
  if (!m) return 0;
  const val = parseFloat(m[1]);
  if (isNaN(val)) return 0;
  const unit = (m[2] || "").toLowerCase();
  if (unit.startsWith("g")) return val * 1000;
  if (unit.startsWith("m")) return val;
  if (unit.startsWith("k")) return val / 1000;
  return val / 1000000;
}

function formatMbpsAuto(mbps) {
  if (mbps >= 1) return { val: mbps.toFixed(2), unit: "Mbps" };
  return { val: (mbps * 1000).toFixed(1), unit: "Kbps" };
}

function formatLinkRate(rateStr) {
  const n = parseFloat(rateStr);
  if (isNaN(n) || n <= 0) return "-";
  return n >= 1000 ? `${(n / 1000).toFixed(1)} Mbps` : `${n} Kbps`;
}

function formatBytes(bytesStr) {
  const bytes = parseFloat(bytesStr);
  if (isNaN(bytes) || bytes <= 0) return "0 MB";
  const gb = bytes / (1024 * 1024 * 1024);
  if (gb >= 1) return `${gb.toFixed(2)} GB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function formatUptime(secStr) {
  const s = parseInt(secStr, 10);
  if (isNaN(s)) return "-";
  const d = Math.floor(s / 86400);
  const h = Math.floor((s % 86400) / 3600);
  const m = Math.floor((s % 3600) / 60);
  return d > 0 ? `${d}d ${h}h ${m}m` : `${h}h ${m}m`;
}

function calcAvg(arr) {
  if (!arr.length) return null;
  return arr.reduce((a, b) => a + b, 0) / arr.length;
}

function pushHist(arr, val) {
  arr.push(val);
  if (arr.length > MAX_POINTS) arr.shift();
}

function setStatus(label, type = "") {
  const pill = el("statusPill");
  el("statusLabel").textContent = label;
  pill.className = `pill ${type}`.trim();
}

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function updateSignalBars(containerId, level) {
  const wrap = el(containerId);
  if (!wrap) return;
  const clamped = Math.max(0, Math.min(5, level));
  const lvlCls = clamped >= 3 ? "lvl-high" : clamped === 2 ? "lvl-mid" : clamped === 1 ? "lvl-low" : "";
  wrap.className = `sig-bars ${lvlCls}`.trim();
  wrap.querySelectorAll("i").forEach((bar, idx) => {
    bar.classList.toggle("on", idx < clamped);
  });
}

/* ==================== Band Bitmask ==================== */
function bandsToHexMask(bands) {
  let mask = 0n;
  for (const b of bands) mask |= 1n << BigInt(b - 1);
  return mask === 0n ? "" : mask.toString(16).toUpperCase();
}

function hexMaskToBands(hexStr) {
  if (!hexStr) return [];
  try {
    const mask = BigInt("0x" + hexStr.trim());
    return SUPPORTED_4G_BANDS.filter((b) => (mask & (1n << BigInt(b - 1))) !== 0n);
  } catch {
    return [];
  }
}

function getSelectedBands() {
  return Array.from(el("bandGrid").querySelectorAll('input[type="checkbox"]:checked'))
    .map((cb) => parseInt(cb.value, 10));
}

function updateBandCheckboxState() {
  const enabled = el("band4gSwitch").checked;
  el("bandGrid").querySelectorAll(".band-chip").forEach((c) => c.classList.toggle("disabled", !enabled));
  const mask = enabled ? bandsToHexMask(getSelectedBands()) : "AUTO";
  el("maskBadge").textContent = `Mask: ${mask || "-"}`;
}

function syncBandUiFromRouter(b) {
  if (!b?.success) return;
  latestBandInfo = {
    band_4g_switch: b.band_4g_switch ?? "0",
    band_4g_mask: b.band_4g_mask ?? "",
    band_3g_switch: b.band_3g_switch ?? "0",
    band_3g_mask: b.band_3g_mask ?? "91"
  };
  if (!bandUiInitialized) {
    el("band4gSwitch").checked = latestBandInfo.band_4g_switch === "1";
    const active = hexMaskToBands(latestBandInfo.band_4g_mask);
    el("bandGrid").querySelectorAll('input[type="checkbox"]').forEach((cb) => {
      cb.checked = active.includes(parseInt(cb.value, 10));
    });
    updateBandCheckboxState();
    bandUiInitialized = true;
  }
}

/* ==================== High-DPI Canvas Helper ==================== */
function prepCanvas(canvas) {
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
  return { ctx, w, h };
}

/* ==================== Ookla-Style Speedometer Gauge ==================== */
const GAUGE_STOPS = [0, 5, 10, 25, 50, 100, 150];

function speedToFraction(mbps) {
  const clamped = Math.max(0, Math.min(GAUGE_STOPS[GAUGE_STOPS.length - 1], mbps));
  const segs = GAUGE_STOPS.length - 1;
  for (let i = 0; i < segs; i++) {
    const a = GAUGE_STOPS[i];
    const b = GAUGE_STOPS[i + 1];
    if (clamped <= b) {
      const local = (clamped - a) / (b - a);
      return (i + local) / segs;
    }
  }
  return 1;
}

function drawOoklaGauge(canvasId, mbps, colorStart, colorEnd) {
  const canvas = el(canvasId);
  const { ctx, w, h } = prepCanvas(canvas);
  const cx = w / 2;
  const cy = h * 0.72;
  const r = Math.min(w * 0.42, h * 0.62);

  const startAngle = Math.PI * 0.78;
  const endAngle = Math.PI * 2.22;
  const totalSweep = endAngle - startAngle;
  const frac = speedToFraction(mbps);
  const valAngle = startAngle + totalSweep * frac;

  ctx.beginPath();
  ctx.arc(cx, cy, r, startAngle, endAngle);
  ctx.strokeStyle = "#1e2738";
  ctx.lineWidth = 12;
  ctx.lineCap = "round";
  ctx.stroke();

  if (frac > 0.002) {
    const grad = ctx.createLinearGradient(cx - r, cy, cx + r, cy);
    grad.addColorStop(0, colorStart);
    grad.addColorStop(1, colorEnd);
    ctx.save();
    ctx.shadowColor = colorEnd;
    ctx.shadowBlur = 12;
    ctx.beginPath();
    ctx.arc(cx, cy, r, startAngle, valAngle);
    ctx.strokeStyle = grad;
    ctx.lineWidth = 12;
    ctx.lineCap = "round";
    ctx.stroke();
    ctx.restore();
  }

  ctx.fillStyle = "#64748b";
  ctx.font = "600 9px Segoe UI, sans-serif";
  ctx.textAlign = "center";
  ctx.textBaseline = "middle";
  GAUGE_STOPS.forEach((stop, idx) => {
    const a = startAngle + (idx / (GAUGE_STOPS.length - 1)) * totalSweep;
    const lx = cx + Math.cos(a) * (r - 19);
    const ly = cy + Math.sin(a) * (r - 19);
    ctx.fillText(String(stop), lx, ly);
  });

  ctx.save();
  ctx.translate(cx, cy);
  ctx.rotate(valAngle);
  ctx.beginPath();
  ctx.moveTo(-6, -3);
  ctx.lineTo(r - 10, 0);
  ctx.lineTo(-6, 3);
  ctx.closePath();
  ctx.fillStyle = "#f8fafc";
  ctx.shadowColor = colorEnd;
  ctx.shadowBlur = 8;
  ctx.fill();
  ctx.restore();

  ctx.beginPath();
  ctx.arc(cx, cy, 5, 0, Math.PI * 2);
  ctx.fillStyle = colorEnd;
  ctx.fill();
}

function animateGauges() {
  gaugeState.dlCurrent += (gaugeState.dlTarget - gaugeState.dlCurrent) * 0.14;
  gaugeState.ulCurrent += (gaugeState.ulTarget - gaugeState.ulCurrent) * 0.14;

  drawOoklaGauge("dlGauge", gaugeState.dlCurrent, "#0284c7", "#22d3ee");
  drawOoklaGauge("ulGauge", gaugeState.ulCurrent, "#7e22ce", "#c084fc");

  const dlFmt = formatMbpsAuto(gaugeState.dlCurrent);
  el("dlReadout").textContent = dlFmt.val;
  el("dlUnit").textContent = dlFmt.unit;

  const ulFmt = formatMbpsAuto(gaugeState.ulCurrent);
  el("ulReadout").textContent = ulFmt.val;
  el("ulUnit").textContent = ulFmt.unit;

  requestAnimationFrame(animateGauges);
}

/* ==================== Sparkline & Area Charts ==================== */
function drawSparkline(canvasId, arr, minVal, maxVal, strokeColor, fillRgb) {
  const { ctx, w, h } = prepCanvas(el(canvasId));
  if (arr.length < 2) return;

  const padTop = 6;
  const padBot = 2;
  const usableH = h - padTop - padBot;

  const pts = arr.map((v, i) => {
    const x = (i / (MAX_POINTS - 1)) * w;
    const clamped = Math.max(minVal, Math.min(maxVal, v));
    const y = padTop + (1 - (clamped - minVal) / (maxVal - minVal || 1)) * usableH;
    return { x, y };
  });

  const avg = calcAvg(arr);
  if (avg !== null) {
    const ay = padTop + (1 - (Math.max(minVal, Math.min(maxVal, avg)) - minVal) / (maxVal - minVal || 1)) * usableH;
    ctx.save();
    ctx.setLineDash([3, 3]);
    ctx.strokeStyle = "rgba(148, 163, 184, 0.25)";
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.moveTo(0, ay);
    ctx.lineTo(w, ay);
    ctx.stroke();
    ctx.restore();
  }

  ctx.beginPath();
  ctx.moveTo(pts[0].x, pts[0].y);
  for (let i = 1; i < pts.length; i++) {
    const xc = (pts[i - 1].x + pts[i].x) / 2;
    const yc = (pts[i - 1].y + pts[i].y) / 2;
    ctx.quadraticCurveTo(pts[i - 1].x, pts[i - 1].y, xc, yc);
  }
  const last = pts[pts.length - 1];
  ctx.lineTo(last.x, last.y);

  ctx.strokeStyle = strokeColor;
  ctx.lineWidth = 1.8;
  ctx.stroke();

  ctx.lineTo(last.x, h);
  ctx.lineTo(pts[0].x, h);
  ctx.closePath();
  const grad = ctx.createLinearGradient(0, 0, 0, h);
  grad.addColorStop(0, `rgba(${fillRgb}, 0.28)`);
  grad.addColorStop(1, `rgba(${fillRgb}, 0.0)`);
  ctx.fillStyle = grad;
  ctx.fill();
}

function drawAreaChart(canvasId, seriesList, yMin, yMax, yFormatter, hoverIdx) {
  const { ctx, w, h } = prepCanvas(el(canvasId));
  const padL = 44;
  const padR = 14;
  const padT = 10;
  const padB = 22;
  const plotW = w - padL - padR;
  const plotH = h - padT - padB;

  const gridSteps = 4;
  ctx.font = "500 10px Segoe UI, sans-serif";
  ctx.textAlign = "right";
  ctx.textBaseline = "middle";
  for (let i = 0; i <= gridSteps; i++) {
    const frac = i / gridSteps;
    const y = padT + frac * plotH;
    const val = yMax - frac * (yMax - yMin);

    ctx.strokeStyle = "rgba(148, 163, 184, 0.1)";
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.moveTo(padL, y);
    ctx.lineTo(padL + plotW, y);
    ctx.stroke();

    ctx.fillStyle = "#64748b";
    ctx.fillText(yFormatter(val), padL - 6, y);
  }

  if (timeLabels.length >= 1) {
    ctx.fillStyle = "#64748b";
    ctx.textAlign = "center";
    ctx.textBaseline = "top";
    const idxs = timeLabels.length < 10
      ? [0]
      : timeLabels.length < 24
        ? [0, timeLabels.length - 1]
        : [0, Math.floor(timeLabels.length / 2), timeLabels.length - 1];

    idxs.forEach((idx) => {
      const x = Math.max(padL + 20, Math.min(w - 28, padL + (idx / (MAX_POINTS - 1)) * plotW));
      ctx.fillText(timeLabels[idx], x, padT + plotH + 6);
    });
  }

  seriesList.forEach(({ data, color, fillRgb, min, max }) => {
    if (data.length < 2) return;
    const sMin = min ?? yMin;
    const sMax = max ?? yMax;

    const pts = data.map((v, i) => {
      const x = padL + (i / (MAX_POINTS - 1)) * plotW;
      const clamped = Math.max(sMin, Math.min(sMax, v));
      const y = padT + (1 - (clamped - sMin) / (sMax - sMin || 1)) * plotH;
      return { x, y };
    });

    ctx.beginPath();
    ctx.moveTo(pts[0].x, pts[0].y);
    for (let i = 1; i < pts.length; i++) {
      const xc = (pts[i - 1].x + pts[i].x) / 2;
      const yc = (pts[i - 1].y + pts[i].y) / 2;
      ctx.quadraticCurveTo(pts[i - 1].x, pts[i - 1].y, xc, yc);
    }
    const last = pts[pts.length - 1];
    ctx.lineTo(last.x, last.y);

    ctx.strokeStyle = color;
    ctx.lineWidth = 2;
    ctx.stroke();

    ctx.lineTo(last.x, padT + plotH);
    ctx.lineTo(pts[0].x, padT + plotH);
    ctx.closePath();
    const grad = ctx.createLinearGradient(0, padT, 0, padT + plotH);
    grad.addColorStop(0, `rgba(${fillRgb}, 0.28)`);
    grad.addColorStop(1, `rgba(${fillRgb}, 0.0)`);
    ctx.fillStyle = grad;
    ctx.fill();
  });

  if (hoverIdx >= 0 && hoverIdx < timeLabels.length) {
    const hx = padL + (hoverIdx / (MAX_POINTS - 1)) * plotW;
    ctx.save();
    ctx.setLineDash([4, 4]);
    ctx.strokeStyle = "rgba(226, 232, 240, 0.35)";
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.moveTo(hx, padT);
    ctx.lineTo(hx, padT + plotH);
    ctx.stroke();
    ctx.restore();

    seriesList.forEach(({ data, color, min, max }) => {
      if (hoverIdx >= data.length) return;
      const sMin = min ?? yMin;
      const sMax = max ?? yMax;
      const v = data[hoverIdx];
      const clamped = Math.max(sMin, Math.min(sMax, v));
      const hy = padT + (1 - (clamped - sMin) / (sMax - sMin || 1)) * plotH;
      ctx.beginPath();
      ctx.arc(hx, hy, 4, 0, Math.PI * 2);
      ctx.fillStyle = color;
      ctx.fill();
      ctx.strokeStyle = "#0d1117";
      ctx.lineWidth = 1.5;
      ctx.stroke();
    });
  }
}

function redrawCharts() {
  drawSparkline("sparkSinr", sinrHist, -5, 30, "#22d3ee", "34, 211, 238");
  drawSparkline("sparkRsrp", rsrpHist, -120, -60, "#a855f7", "168, 85, 247");
  drawSparkline("sparkRsrq", rsrqHist, -20, -3, "#10b981", "16, 185, 129");
  drawSparkline("sparkCpu", cpuHist, 0, 100, "#3b82f6", "59, 130, 246");

  const maxSpd = Math.max(1, ...dlHist, ...ulHist) * 1.15;
  drawAreaChart(
    "speedChart",
    [
      { data: dlHist, color: "#22d3ee", fillRgb: "34, 211, 238" },
      { data: ulHist, color: "#a855f7", fillRgb: "168, 85, 247" }
    ],
    0,
    maxSpd,
    (v) => (v >= 1 ? `${v.toFixed(1)}M` : `${(v * 1000).toFixed(0)}K`),
    speedHoverIdx
  );

  drawAreaChart(
    "signalChart",
    [
      { data: sinrHist, color: "#22d3ee", fillRgb: "34, 211, 238", min: -5, max: 30 },
      { data: rsrpHist, color: "#a855f7", fillRgb: "168, 85, 247", min: -120, max: -60 },
      { data: rsrqHist, color: "#10b981", fillRgb: "16, 185, 129", min: -20, max: -3 }
    ],
    -5,
    30,
    (v) => `${Math.round(v)} dB`,
    signalHoverIdx
  );
}

function bindChartHover(canvasId, tooltipId, onHover) {
  const canvas = el(canvasId);
  const tip = el(tooltipId);

  canvas.addEventListener("mousemove", (e) => {
    if (timeLabels.length < 2) return;
    const rect = canvas.getBoundingClientRect();
    const padL = 44;
    const padR = 14;
    const plotW = rect.width - padL - padR;
    const relX = e.clientX - rect.left - padL;
    if (relX < 0 || relX > plotW) {
      tip.style.display = "none";
      onHover(-1);
      return;
    }

    const idx = Math.min(timeLabels.length - 1, Math.max(0, Math.round((relX / plotW) * (MAX_POINTS - 1))));
    onHover(idx);

    const html = canvasId === "speedChart"
      ? `<b>${timeLabels[idx]}</b><br><span style="color:#22d3ee">↓ DL: ${formatMbpsAuto(dlHist[idx] || 0).val} ${formatMbpsAuto(dlHist[idx] || 0).unit}</span><br><span style="color:#c084fc">↑ UL: ${formatMbpsAuto(ulHist[idx] || 0).val} ${formatMbpsAuto(ulHist[idx] || 0).unit}</span>`
      : `<b>${timeLabels[idx]}</b><br><span style="color:#22d3ee">SINR: ${sinrHist[idx] ?? "-"} dB</span><br><span style="color:#c084fc">RSRP: ${rsrpHist[idx] ?? "-"} dBm</span><br><span style="color:#34d399">RSRQ: ${rsrqHist[idx] ?? "-"} dB</span>`;

    tip.innerHTML = html;
    tip.style.display = "block";
    const leftPos = Math.min(rect.width - tip.offsetWidth - 8, Math.max(padL, e.clientX - rect.left + 12));
    tip.style.left = `${leftPos}px`;
    tip.style.top = `10px`;
  });

  canvas.addEventListener("mouseleave", () => {
    tip.style.display = "none";
    onHover(-1);
  });
}

/* ==================== Blacklist (CMD 278) & Connected Clients ==================== */
function parseMacFilterRes(res) {
  let datas = res?.datas;
  if (typeof datas === "string") {
    try { datas = JSON.parse(datas); } catch { datas = null; }
  }
  if (!datas || typeof datas !== "object") {
    return { macfilter: "close", maclist: [] };
  }
  return {
    macfilter: datas.macfilter || "close",
    maclist: Array.isArray(datas.maclist)
      ? datas.maclist
          .filter((m) => m && m.mac)
          .map((m) => ({
            mac: String(m.mac).trim().toUpperCase(),
            remarks: m.remarks || ""
          }))
      : []
  };
}

async function fetchBlacklistFromRouter() {
  const [res24, res5] = await Promise.all([
    sendAuthedCgi((sessionId) => ({ cmd: 278, method: "GET", subcmd: "1", language: "EN", sessionId })).catch(() => ({})),
    sendAuthedCgi((sessionId) => ({ cmd: 278, method: "GET", subcmd: "0", language: "EN", sessionId })).catch(() => ({}))
  ]);

  if (res24?.success) macFilterState["1"] = parseMacFilterRes(res24);
  if (res5?.success) macFilterState["0"] = parseMacFilterRes(res5);
  renderBlockedTable();
}

function getAllBlockedEntries() {
  const list = [];
  ["1", "0"].forEach((subcmd) => {
    const band = subcmd === "1" ? "2.4G" : "5G";
    const st = macFilterState[subcmd];
    st.maclist.forEach((item) => {
      list.push({
        subcmd,
        band,
        mac: item.mac,
        remarks: item.remarks,
        mode: st.macfilter
      });
    });
  });
  return list;
}

async function blockDevice(mac, host, subcmd) {
  const upperMac = String(mac || "").trim().toUpperCase();
  const band = subcmd === "0" ? "5G" : "2.4G";
  const label = host && host !== "*" ? host : upperMac;

  if (!/^([0-9A-F]{2}:){5}[0-9A-F]{2}$/.test(upperMac)) {
    el("blockedActionMsg").textContent = "Invalid MAC format. Use XX:XX:XX:XX:XX:XX";
    return;
  }

  if (!confirm(`Block "${label}" (${upperMac}) on ${band} Wi-Fi?\n\nNote: ${band} Wi-Fi may reconnect briefly.`)) {
    return;
  }

  try {
    el("clientActionMsg").textContent = `Blocking ${label} on ${band}...`;
    el("blockedActionMsg").textContent = `Updating ${band} blacklist...`;

    const latestRes = await sendAuthedCgi((sessionId) => ({
      cmd: 278,
      method: "GET",
      subcmd,
      language: "EN",
      sessionId
    }));
    if (latestRes?.success) macFilterState[subcmd] = parseMacFilterRes(latestRes);

    const nextList = [...macFilterState[subcmd].maclist];
    if (!nextList.some((m) => m.mac === upperMac)) {
      nextList.push({ mac: upperMac, remarks: host && host !== "*" ? host : "" });
    }

    const res = await sendAuthedCgi((sessionId) => ({
      method: "POST",
      cmd: 278,
      subcmd,
      success: true,
      datas: { macfilter: "deny", maclist: nextList },
      language: "EN",
      sessionId
    }));

    if (res?.success) {
      macFilterState[subcmd] = { macfilter: "deny", maclist: nextList };
      el("clientActionMsg").textContent = `Blocked ${label} (${upperMac}) on ${band}.`;
      el("blockedActionMsg").textContent = `Added ${upperMac} to ${band} Blacklist.`;
      renderBlockedTable();
      renderClientsTable();
      setTimeout(() => updateDashboard(false), 1800);
    } else {
      el("blockedActionMsg").textContent = `Block failed: ${res?.message || "Unknown error"}`;
    }
  } catch (err) {
    el("blockedActionMsg").textContent = `Block error: ${err.message}`;
  }
}

async function unblockDevice(mac, subcmd) {
  const upperMac = String(mac || "").trim().toUpperCase();
  const band = subcmd === "0" ? "5G" : "2.4G";

  try {
    el("blockedActionMsg").textContent = `Unblocking ${upperMac} on ${band}...`;

    const latestRes = await sendAuthedCgi((sessionId) => ({
      cmd: 278,
      method: "GET",
      subcmd,
      language: "EN",
      sessionId
    }));
    if (latestRes?.success) macFilterState[subcmd] = parseMacFilterRes(latestRes);

    const nextList = macFilterState[subcmd].maclist.filter((m) => m.mac !== upperMac);
    const nextMode = nextList.length > 0 ? "deny" : "close";

    const res = await sendAuthedCgi((sessionId) => ({
      method: "POST",
      cmd: 278,
      subcmd,
      success: true,
      datas: { macfilter: nextMode, maclist: nextList },
      language: "EN",
      sessionId
    }));

    if (res?.success) {
      macFilterState[subcmd] = { macfilter: nextMode, maclist: nextList };
      el("blockedActionMsg").textContent = `Unblocked ${upperMac} on ${band}.`;
      renderBlockedTable();
      renderClientsTable();
      setTimeout(() => updateDashboard(false), 1800);
    } else {
      el("blockedActionMsg").textContent = `Unblock failed: ${res?.message || "Unknown error"}`;
    }
  } catch (err) {
    el("blockedActionMsg").textContent = `Unblock error: ${err.message}`;
  }
}

function renderClientsTable() {
  const filtered = allClients.filter((c) => clientFilter === "ALL" || c.band === clientFilter);
  el("clientCountLbl").textContent = `(${filtered.length})`;

  const tbody = el("clientsBody");
  if (!filtered.length) {
    tbody.innerHTML = `<tr><td colspan="9" class="empty-row">No connected clients on ${clientFilter === "ALL" ? "Wi-Fi" : clientFilter}.</td></tr>`;
    return;
  }

  tbody.innerHTML = filtered
    .map((c, idx) => {
      const badgeCls = c.band === "5G" ? "band-5g" : "band-24g";
      const subcmd = c.band === "5G" ? "0" : "1";
      const rssiTxt = c.rssi ? `${c.rssi} dBm` : "-";
      const ratesTxt = `↑ ${formatLinkRate(c.txrate)} · ↓ ${formatLinkRate(c.rxrate)}`;

      return `
        <tr>
          <td>${idx + 1}</td>
          <td><b>${escapeHtml(c.user || "Unknown")}</b></td>
          <td><span class="band-tag ${badgeCls}">${c.band}</span></td>
          <td>${escapeHtml(c.ip || "-")}</td>
          <td style="text-transform: uppercase;">${escapeHtml(c.mac || "-")}</td>
          <td>${escapeHtml(c.ssid || "-")}</td>
          <td>${escapeHtml(rssiTxt)}</td>
          <td>${escapeHtml(ratesTxt)}</td>
          <td>
            <button class="btn btn-sm btn-danger block-btn"
              data-mac="${escapeHtml(c.mac || "")}"
              data-host="${escapeHtml(c.user || "")}"
              data-subcmd="${subcmd}">Block</button>
          </td>
        </tr>
      `;
    })
    .join("");
}

function renderBlockedTable() {
  const f24 = macFilterState["1"].macfilter;
  const f5 = macFilterState["0"].macfilter;

  const badge24 = el("filter24Status");
  badge24.textContent = `2.4G: ${f24.toUpperCase()}`;
  badge24.className = `status-tag ${f24 === "deny" ? "st-deny" : "st-off"}`;

  const badge5 = el("filter5Status");
  badge5.textContent = `5G: ${f5.toUpperCase()}`;
  badge5.className = `status-tag ${f5 === "deny" ? "st-deny" : "st-off"}`;

  const entries = getAllBlockedEntries();
  el("blockedCountLbl").textContent = `(${entries.length})`;

  const tbody = el("blockedBody");
  if (!entries.length) {
    tbody.innerHTML = `<tr><td colspan="6" class="empty-row">No blocked devices found in 2.4GHz or 5GHz blacklist.</td></tr>`;
    return;
  }

  tbody.innerHTML = entries
    .map((item, idx) => {
      const badgeCls = item.band === "5G" ? "band-5g" : "band-24g";
      const ruleTag = item.mode === "deny"
        ? `<span class="status-tag st-deny">Blacklist Active</span>`
        : `<span class="status-tag st-off">Filter Closed (${escapeHtml(item.mode)})</span>`;

      return `
        <tr>
          <td>${idx + 1}</td>
          <td><b>${escapeHtml(item.remarks || "Unnamed Device")}</b></td>
          <td><span class="band-tag ${badgeCls}">${item.band}</span></td>
          <td style="text-transform: uppercase;">${escapeHtml(item.mac)}</td>
          <td>${ruleTag}</td>
          <td>
            <button class="btn btn-sm btn-success unblock-btn"
              data-mac="${escapeHtml(item.mac)}"
              data-subcmd="${escapeHtml(item.subcmd)}">Unblock</button>
          </td>
        </tr>
      `;
    })
    .join("");
}

/* ==================== SMS Center (CMD 12, 13, 14, 16) ==================== */
function parseSmsListStr(listStr) {
  if (!listStr || !String(listStr).trim()) return [];
  const rawEntries = String(listStr).split(",").filter(Boolean);
  const parsed = rawEntries.map((b64) => {
    const decoded = b64ToUtf8(b64);
    const m = decoded.match(/^(\S+)\s+(\S+)\s+(\S+)\s+(\S+)\s+(\S+)\s*([\s\S]*)$/);
    if (!m) {
      return { index: "", read: true, number: "Unknown", datetime: "", content: decoded };
    }
    return {
      index: m[1],
      read: m[2] === "1",
      number: m[3].replace(/\$/g, " "),
      datetime: `${m[4]} ${m[5]}`,
      content: m[6] || ""
    };
  });
  // Router returns oldest-to-newest within a page; reverse so newest is on top
  return parsed.reverse();
}

async function fetchSmsSettings() {
  try {
    const res = await sendAuthedCgi((sessionId) => ({ cmd: 16, method: "GET", language: "EN", sessionId }));
    if (res?.success) {
      smsState.smsc = res.dmCsca || "-";
      smsState.maxSize = parseInt(res.maxSize, 10) || 500;
      smsState.maxLen = parseInt(res.maxLen, 10) || 640;
      smsState.settingsLoaded = true;
      el("smsSmscInfo").textContent = `SMSC: ${smsState.smsc} · Max: ${smsState.maxSize} msgs`;
      el("smsContentInput").maxLength = smsState.maxLen;
      updateSmsCharCounter();
    }
  } catch {
    // Ignore transient error
  }
}

async function fetchSmsBox(box = smsState.tab) {
  if (box === "compose") return;
  const subcmd = box === "outbox" ? 1 : 0;
  const page = box === "outbox" ? smsState.outboxPage : smsState.inboxPage;

  try {
    const res = await sendAuthedCgi((sessionId) => ({
      cmd: 12,
      page_num: page,
      subcmd,
      method: "GET",
      language: "EN",
      sessionId
    }));

    if (res?.success) {
      const items = parseSmsListStr(res.sms_list);
      const total = parseInt(res.sms_total, 10) || 0;

      if (box === "inbox") {
        smsState.inboxItems = items;
        smsState.inboxTotal = total;
        smsState.inboxUnread = parseInt(res.sms_unread, 10) || 0;
        el("smsLbl").textContent = `${smsState.inboxUnread} unread (${smsState.inboxTotal})`;
      } else {
        smsState.outboxItems = items;
        smsState.outboxTotal = total;
      }
      renderSmsSection();
    }
  } catch (err) {
    el("smsActionMsg").textContent = `SMS load error: ${err.message}`;
  }
}

function renderSmsSection() {
  el("smsInboxBadge").textContent = `(${smsState.inboxTotal})`;
  el("smsOutboxBadge").textContent = `(${smsState.outboxTotal})`;

  const isCompose = smsState.tab === "compose";
  const isInbox = smsState.tab === "inbox";

  el("smsListView").style.display = isCompose ? "none" : "block";
  el("smsComposeView").classList.toggle("open", isCompose);
  el("smsMarkAllBtn").style.display = isInbox ? "inline-block" : "none";
  el("smsClearAllBtn").style.display = isCompose ? "none" : "inline-block";

  if (isCompose) return;

  const items = isInbox ? smsState.inboxItems : smsState.outboxItems;
  const total = isInbox ? smsState.inboxTotal : smsState.outboxTotal;
  const page = isInbox ? smsState.inboxPage : smsState.outboxPage;
  const totalPages = Math.max(1, Math.ceil(total / SMS_PAGE_SIZE));

  el("smsHead").innerHTML = `
    <tr>
      <th>Status</th>
      <th>${isInbox ? "Sender" : "Recipient"}</th>
      <th>Message</th>
      <th>Date &amp; Time</th>
      <th>Actions</th>
    </tr>
  `;

  const tbody = el("smsBody");
  if (!items.length) {
    tbody.innerHTML = `<tr><td colspan="5" class="empty-row">No SMS messages in ${isInbox ? "Inbox" : "Outbox"}.</td></tr>`;
  } else {
    tbody.innerHTML = items
      .map((msg) => {
        const unread = isInbox && !msg.read;
        const statusTag = isInbox
          ? (unread ? `<span class="status-tag st-unread">Unread</span>` : `<span class="status-tag st-off">Read</span>`)
          : `<span class="status-tag st-off">Sent</span>`;

        const markReadBtn = unread
          ? `<button class="btn btn-sm btn-success sms-mark-btn" data-idx="${escapeHtml(msg.index)}">Mark Read</button>`
          : "";

        return `
          <tr class="${unread ? "sms-row-unread" : ""}">
            <td>${statusTag}</td>
            <td><b>${escapeHtml(msg.number)}</b></td>
            <td>
              <div class="sms-preview sms-open-btn" data-idx="${escapeHtml(msg.index)}" title="Click to read full message">
                ${escapeHtml(msg.content.replace(/\s+/g, " "))}
              </div>
            </td>
            <td style="white-space: nowrap;">${escapeHtml(msg.datetime)}</td>
            <td>
              <div class="action-group">
                <button class="btn btn-sm sms-open-btn" data-idx="${escapeHtml(msg.index)}">Read</button>
                ${markReadBtn}
                <button class="btn btn-sm btn-danger sms-del-btn" data-idx="${escapeHtml(msg.index)}">Delete</button>
              </div>
            </td>
          </tr>
        `;
      })
      .join("");
  }

  el("smsPageInfo").textContent = `Page ${page} of ${totalPages} (${total} records)`;
  el("smsPrevBtn").disabled = page <= 1;
  el("smsNextBtn").disabled = page >= totalPages;
}

async function markSmsRead(index) {
  try {
    el("smsActionMsg").textContent = index === "READ ALL" ? "Marking all as read..." : `Marking SMS #${index} as read...`;
    const res = await sendAuthedCgi((sessionId) => ({
      cmd: 12,
      method: "POST",
      index: String(index),
      language: "EN",
      sessionId
    }));
    if (res?.success) {
      el("smsActionMsg").textContent = index === "READ ALL" ? "All inbox messages marked as read." : "Message marked as read.";
      await fetchSmsBox("inbox");
    } else {
      el("smsActionMsg").textContent = `Failed: ${res?.message || "Unknown error"}`;
    }
  } catch (err) {
    el("smsActionMsg").textContent = `Mark read error: ${err.message}`;
  }
}

async function deleteSms(index, box = smsState.tab) {
  const isAll = index === "DELETE ALL";
  const boxName = box === "outbox" ? "Outbox" : "Inbox";
  const subcmd = box === "outbox" ? 1 : 0;

  if (!confirm(isAll ? `Delete ALL messages in ${boxName}?` : `Delete this message from ${boxName}?`)) {
    return false;
  }

  try {
    el("smsActionMsg").textContent = isAll ? `Clearing ${boxName}...` : "Deleting SMS...";
    const res = await sendAuthedCgi((sessionId) => ({
      cmd: 14,
      method: "POST",
      index: String(index),
      subcmd,
      language: "EN",
      sessionId
    }));
    if (res?.success) {
      el("smsActionMsg").textContent = isAll ? `${boxName} cleared.` : "SMS deleted.";
      if (isAll) {
        if (box === "inbox") smsState.inboxPage = 1;
        else smsState.outboxPage = 1;
      }
      await fetchSmsBox(box);
      return true;
    } else {
      el("smsActionMsg").textContent = `Delete failed: ${res?.message || "Unknown error"}`;
      return false;
    }
  } catch (err) {
    el("smsActionMsg").textContent = `Delete error: ${err.message}`;
    return false;
  }
}

async function sendNewSms() {
  const phoneNo = el("smsPhoneInput").value.trim();
  const content = el("smsContentInput").value;

  if (!phoneNo) {
    el("smsActionMsg").textContent = "Please enter a recipient phone number.";
    return;
  }
  if (!content.trim()) {
    el("smsActionMsg").textContent = "Please type a message to send.";
    return;
  }

  try {
    el("smsSendBtn").disabled = true;
    el("smsActionMsg").textContent = `Sending SMS to ${phoneNo}...`;

    const res = await sendAuthedCgi((sessionId) => ({
      cmd: 13,
      method: "POST",
      phoneNo,
      content: utf8ToB64(content),
      language: "EN",
      sessionId
    }));

    if (res?.success) {
      el("smsActionMsg").textContent = `SMS sent successfully to ${phoneNo}!`;
      el("smsContentInput").value = "";
      updateSmsCharCounter();
      smsState.outboxPage = 1;
      await fetchSmsBox("outbox");
    } else {
      el("smsActionMsg").textContent = `Send failed: ${res?.message || "Unknown error"}`;
    }
  } catch (err) {
    el("smsActionMsg").textContent = `Send error: ${err.message}`;
  } finally {
    el("smsSendBtn").disabled = false;
  }
}

function updateSmsCharCounter() {
  const len = el("smsContentInput").value.length;
  el("smsCharCount").textContent = `${len} / ${smsState.maxLen} characters`;
}

async function openSmsModal(index) {
  const box = smsState.tab === "outbox" ? "outbox" : "inbox";
  const items = box === "outbox" ? smsState.outboxItems : smsState.inboxItems;
  const msg = items.find((m) => m.index === String(index));
  if (!msg) return;

  smsState.activeReadMsg = { ...msg, box };
  el("smsReadTitle").textContent = box === "inbox" ? `From: ${msg.number}` : `To: ${msg.number}`;
  el("smsReadMeta").textContent = `${box === "inbox" ? "Inbox" : "Outbox"} · ${msg.datetime} · Index #${msg.index}`;
  el("smsReadBody").textContent = msg.content;
  el("smsReplyBtn").style.display = box === "inbox" ? "inline-block" : "none";
  el("smsReadModal").classList.add("open");

  if (box === "inbox" && !msg.read) {
    await markSmsRead(msg.index);
  }
}

function switchSmsTab(tabName) {
  smsState.tab = tabName;
  document.querySelectorAll(".tab-btn[data-smstab]").forEach((b) => {
    b.classList.toggle("active", b.dataset.smstab === tabName);
  });
  renderSmsSection();
  if (tabName === "inbox" || tabName === "outbox") {
    fetchSmsBox(tabName);
  }
}

/* ==================== Render Dashboard ==================== */
function getQuality(type, v) {
  if (isNaN(v)) return { label: "-", cls: "" };
  if (type === "sinr") return v >= 13 ? { label: "EXCELLENT", cls: "c-good" } : v >= 5 ? { label: "FAIR", cls: "c-fair" } : { label: "POOR", cls: "c-weak" };
  if (type === "rsrp") return v >= -90 ? { label: "STRONG", cls: "c-good" } : v >= -105 ? { label: "FAIR", cls: "c-fair" } : { label: "WEAK", cls: "c-weak" };
  if (type === "rsrq") return v >= -10 ? { label: "CLEAN", cls: "c-good" } : v >= -15 ? { label: "MODERATE", cls: "c-fair" } : { label: "NOISY", cls: "c-weak" };
  return { label: "-", cls: "" };
}

function renderDashboard(d133, d205, d12, d207, d224, d225, d278_24g, d278_5g, d113) {
  const nowStr = new Date().toLocaleTimeString([], { hour12: false, hour: "2-digit", minute: "2-digit", second: "2-digit" });
  pushHist(timeLabels, nowStr);

  const sinr = parseFloat(d205?.SINR ?? d133?.SINR);
  const rsrp = parseFloat(d205?.RSRP ?? d133?.RSRP);
  const rsrq = parseFloat(d205?.RSRQ ?? d133?.RSRQ);
  const cpu = parseFloat(d207?.cpu_usage ?? "0");
  const dlMbps = parseSpeedToMbps(d133?.dlSpeed || d205?.lte_dl_speed);
  const ulMbps = parseSpeedToMbps(d133?.ulSpeed || d205?.lte_ul_speed);

  if (!isNaN(sinr)) pushHist(sinrHist, sinr);
  if (!isNaN(rsrp)) pushHist(rsrpHist, rsrp);
  if (!isNaN(rsrq)) pushHist(rsrqHist, rsrq);
  if (!isNaN(cpu)) pushHist(cpuHist, cpu);
  pushHist(dlHist, dlMbps);
  pushHist(ulHist, ulMbps);

  gaugeState.dlTarget = dlMbps;
  gaugeState.ulTarget = ulMbps;
  if (dlMbps > gaugeState.peakDl) gaugeState.peakDl = dlMbps;
  if (ulMbps > gaugeState.peakUl) gaugeState.peakUl = ulMbps;

  el("opName").textContent = d205?.network_operator || d133?.network_operator || d113?.network_operator || "-";
  el("wanIp").textContent = d133?.wan_ip || "-";
  el("uptimeLbl").textContent = formatUptime(d133?.uptime);

  if (d12?.success) {
    smsState.inboxTotal = parseInt(d12.sms_total, 10) || 0;
    smsState.inboxUnread = parseInt(d12.sms_unread, 10) || 0;
    el("smsLbl").textContent = `${smsState.inboxUnread} unread (${smsState.inboxTotal})`;
    // Live-sync Inbox table when viewing page 1
    if (smsState.inboxPage === 1) {
      smsState.inboxItems = parseSmsListStr(d12.sms_list);
      renderSmsSection();
    }
  } else {
    el("smsLbl").textContent = "-";
  }

  const caOn = d205?.CA_ACTIVE_STATUS === "1";
  const caPill = el("caPill");
  caPill.textContent = caOn ? "CA: Active (LTE+)" : "CA: Inactive";
  caPill.className = `pill ${caOn ? "ca-on" : ""}`.trim();

  // Signal Quality Bars (CMD 113 signal_lvl or RSRP fallback)
  let sigLevel = parseInt(d113?.signal_lvl, 10);
  if (isNaN(sigLevel)) {
    if (isNaN(rsrp)) sigLevel = 0;
    else if (rsrp >= -85) sigLevel = 5;
    else if (rsrp >= -95) sigLevel = 4;
    else if (rsrp >= -105) sigLevel = 3;
    else if (rsrp >= -115) sigLevel = 2;
    else sigLevel = 1;
  }
  sigLevel = Math.max(0, Math.min(5, sigLevel));
  const qLabels = ["No Signal", "Poor", "Fair", "Good", "Strong", "Excellent"];

  updateSignalBars("topSigBars", sigLevel);
  el("topSigText").textContent = `${sigLevel}/5 · ${qLabels[sigLevel]}`;

  updateSignalBars("detSigBars", sigLevel);
  el("detSigText").textContent = `${sigLevel}/5 · ${qLabels[sigLevel]}`;

  const netMode = caOn ? "LTE+" : (d113?.network_type_str || d133?.network_type_str || "-");
  el("detNetMode").textContent = netMode;

  // KPI 1: SINR
  const qSinr = getQuality("sinr", sinr);
  el("sinrVal").innerHTML = `${isNaN(sinr) ? "-" : sinr}<span class="unit">dB</span>`;
  el("sinrVal").className = `kpi-val ${qSinr.cls}`;
  el("sinrQuality").textContent = qSinr.label;
  el("sinrQuality").className = qSinr.cls;
  el("sinrSub").textContent = `Band: B${d205?.currentband || d133?.currentband || "-"} · EARFCN: ${d205?.FREQ || d133?.FREQ || "-"}`;
  el("sinrAvg").textContent = sinrHist.length ? `${calcAvg(sinrHist).toFixed(1)} dB` : "-";
  el("sinrPeak").textContent = sinrHist.length ? `${Math.max(...sinrHist)} dB` : "-";

  // KPI 2: RSRP
  const qRsrp = getQuality("rsrp", rsrp);
  el("rsrpVal").innerHTML = `${isNaN(rsrp) ? "-" : rsrp}<span class="unit">dBm</span>`;
  el("rsrpVal").className = `kpi-val ${qRsrp.cls}`;
  el("rsrpQuality").textContent = qRsrp.label;
  el("rsrpQuality").className = qRsrp.cls;
  el("rsrpSub").textContent = `RSSI: ${d205?.RSSI || d133?.RSSI || "-"} dBm · PCI: ${d133?.PCI || "-"}`;
  el("rsrpAvg").textContent = rsrpHist.length ? `${calcAvg(rsrpHist).toFixed(0)} dBm` : "-";
  el("rsrpPeak").textContent = rsrpHist.length ? `${Math.max(...rsrpHist)} dBm` : "-";

  // KPI 3: RSRQ
  const qRsrq = getQuality("rsrq", rsrq);
  el("rsrqVal").innerHTML = `${isNaN(rsrq) ? "-" : rsrq}<span class="unit">dB</span>`;
  el("rsrqVal").className = `kpi-val ${qRsrq.cls}`;
  el("rsrqQuality").textContent = qRsrq.label;
  el("rsrqQuality").className = qRsrq.cls;
  el("rsrqSub").textContent = `CQI: ${d205?.CQI || d133?.CQI || "-"} · DL MCS: ${d205?.dl_mcs || d133?.dl_mcs || "-"}`;
  el("rsrqAvg").textContent = rsrqHist.length ? `${calcAvg(rsrqHist).toFixed(1)} dB` : "-";
  el("rsrqPeak").textContent = rsrqHist.length ? `${Math.max(...rsrqHist)} dB` : "-";

  // KPI 4: CPU & RAM
  el("cpuVal").innerHTML = `${isNaN(cpu) ? "-" : cpu.toFixed(1)}<span class="unit">%</span>`;
  el("fwVer").textContent = d207?.real_fwversion ? `v${d207.real_fwversion}` : "-";
  const freeRamMb = d207?.memoryFree ? `${(parseInt(d207.memoryFree, 10) / 1024).toFixed(0)} MB` : "-";
  const freeFlashMb = d207?.flash_availeble ? `${(parseInt(d207.flash_availeble, 10) / 1024).toFixed(0)} MB` : "-";
  el("ramSub").textContent = `RAM Free: ${freeRamMb} · Flash Free: ${freeFlashMb}`;
  el("cpuAvg").textContent = cpuHist.length ? `${calcAvg(cpuHist).toFixed(1)}%` : "-";
  el("cpuPeak").textContent = cpuHist.length ? `${Math.max(...cpuHist).toFixed(1)}%` : "-";

  // Alert banner
  const warnings = [];
  if (qSinr.cls === "c-weak") warnings.push(`Low SINR (${sinr} dB)`);
  if (qRsrp.cls === "c-weak") warnings.push(`Weak RSRP (${rsrp} dBm)`);
  const banner = el("alertBanner");
  if (warnings.length) {
    banner.textContent = `⚠ Signal Warning: ${warnings.join(" · ")}`;
    banner.classList.add("show");
  } else {
    banner.classList.remove("show");
  }

  // Speed summary
  const pDl = formatMbpsAuto(gaugeState.peakDl);
  const pUl = formatMbpsAuto(gaugeState.peakUl);
  el("peakDlVal").textContent = `${pDl.val} ${pDl.unit}`;
  el("peakUlVal").textContent = `${pUl.val} ${pUl.unit}`;
  el("bwVal").textContent = d205?.bandwidth ? `${d205.bandwidth} MHz` : "-";

  el("legDl").textContent = d133?.dlSpeed || "0 Kb/s";
  el("legUl").textContent = d133?.ulSpeed || "0 Kb/s";
  el("speedChartSub").textContent = `Interface total · peak ${pDl.val} ${pDl.unit}`;
  el("totalDlVal").textContent = formatBytes(d133?.wan_rx_bytes);
  el("totalUlVal").textContent = formatBytes(d133?.wan_tx_bytes);

  const avgDl = formatMbpsAuto(calcAvg(dlHist) || 0);
  const avgUl = formatMbpsAuto(calcAvg(ulHist) || 0);
  el("avgWindowVal").textContent = `↑ ${avgUl.val} ${avgUl.unit} · ↓ ${avgDl.val} ${avgDl.unit}`;

  // Cellular & CA Details
  el("caComboLbl").textContent = `Combo: ${d205?.CA_COMBINATION || "-"}`;
  el("detBand").textContent = `B${d205?.currentband || d133?.currentband || "-"} (${d205?.bandwidth || "-"}MHz)`;
  el("detPciCell").textContent = `${d133?.PCI || "-"} / ${d133?.CELL_ID || "-"}`;
  el("detEnb").textContent = `${d205?.ENODEBID || "-"} / ${d205?.tac_4g || "-"}`;
  el("detMcs").textContent = `${d205?.dl_mcs || d133?.dl_mcs || "-"} / ${d205?.ul_mcs || d133?.ul_mcs || "-"}`;
  el("detSecRsrp").textContent = d205?.S_RSRP ? `${d205.S_RSRP} dBm` : "Inactive";
  el("detSecSinr").textContent = d205?.S_SINR ? `${d205.S_SINR} dB / PCI ${d205.S_PCI || "-"}` : "-";

  // Update MAC filter states from CMD 278
  if (d278_24g?.success) macFilterState["1"] = parseMacFilterRes(d278_24g);
  if (d278_5g?.success) macFilterState["0"] = parseMacFilterRes(d278_5g);

  // Merge 2.4G & 5G connected clients
  const list24 = Array.isArray(d224?.wlan24g_wifi_info)
    ? d224.wlan24g_wifi_info.map((item) => ({ ...item, band: "2.4G" }))
    : [];
  const list5 = Array.isArray(d225?.wlan5g_wifi_info)
    ? d225.wlan5g_wifi_info.map((item) => ({ ...item, band: "5G" }))
    : [];
  allClients = [...list24, ...list5];

  renderClientsTable();
  renderBlockedTable();
  redrawCharts();
}

/* ==================== Polling Loop ==================== */
async function updateDashboard(forceReLogin = false) {
  if (isUpdating) return;
  isUpdating = true;

  try {
    const store = await getStorage(["zlt_user", "zlt_pass", "zlt_sid"]);
    const username = el("userInput").value.trim() || store.zlt_user || "";
    const password = el("passInput").value || store.zlt_pass || "";
    let sid = store.zlt_sid || "";

    if (forceReLogin) {
      setStatus("Logging in...", "");
      sid = await performLogin(username, password, sid);
    }

    const fetchAll = (sessionId) => Promise.all([
      postCgi({ cmd: 133, method: "GET", language: "EN", sessionId }).catch(() => ({})),
      postCgi({ cmd: 205, method: "GET", language: "EN", sessionId }).catch(() => ({})),
      postCgi({ cmd: 12, page_num: 1, subcmd: 0, method: "GET", language: "EN", sessionId }).catch(() => ({})),
      postCgi({ cmd: 161, method: "GET", language: "EN", sessionId }).catch(() => ({})),
      postCgi({ cmd: 207, method: "GET", language: "EN", sessionId }).catch(() => ({})),
      postCgi({ cmd: 224, method: "GET", language: "EN", sessionId }).catch(() => ({})),
      postCgi({ cmd: 225, method: "GET", language: "EN", sessionId }).catch(() => ({})),
      postCgi({ cmd: 278, method: "GET", subcmd: "1", language: "EN", sessionId }).catch(() => ({})),
      postCgi({ cmd: 278, method: "GET", subcmd: "0", language: "EN", sessionId }).catch(() => ({})),
      postCgi({ cmd: 113, method: "GET", language: "EN", sessionId }).catch(() => ({}))
    ]);

    let [d133, d205, d12, d161, d207, d224, d225, d278_24g, d278_5g, d113] = await fetchAll(sid);

    const needsAuth = [d133, d12, d161, d207, d224, d225, d278_24g, d278_5g].some((r) => r?.message === "NO_AUTH");
    if (needsAuth && username && password) {
      setStatus("Re-auth...", "");
      sid = await performLogin(username, password, sid);
      [d133, d205, d12, d161, d207, d224, d225, d278_24g, d278_5g, d113] = await fetchAll(sid);
    }

    if (!d133?.success) {
      setStatus("Auth Needed", "err");
      el("loginModal").classList.add("open");
      return;
    }

    renderDashboard(d133, d205, d12, d207, d224, d225, d278_24g, d278_5g, d113);
    syncBandUiFromRouter(d161);
    setStatus("Live · Connected", "live");

    if (!smsState.settingsLoaded) {
      fetchSmsSettings();
      fetchSmsBox("outbox");
    }
  } catch (err) {
    setStatus("Offline / Error", "err");
    el("actionMsg").textContent = err.message || "Connection error";
  } finally {
    isUpdating = false;
  }
}

/* ==================== Actions: Band Lock & Reboot ==================== */
async function saveBandLock() {
  try {
    const enabled = el("band4gSwitch").checked;
    const selected = getSelectedBands();
    if (enabled && selected.length === 0) {
      el("actionMsg").textContent = "Select at least 1 LTE band.";
      return;
    }

    const lock4gMask = enabled ? bandsToHexMask(selected) : latestBandInfo.band_4g_mask || "81";
    el("actionMsg").textContent = "Applying band lock...";

    const res = await sendAuthedCgi((sessionId) => ({
      method: "POST",
      cmd: 161,
      band3gRadio: latestBandInfo.band_3g_switch || "0",
      band4gRadio: enabled ? "1" : "0",
      lock3gBand: latestBandInfo.band_3g_mask || "91",
      lock4gBand: lock4gMask,
      language: "EN",
      sessionId
    }));

    if (res?.success) {
      bandUiInitialized = false;
      el("actionMsg").textContent = enabled
        ? `Locked to B${selected.join(", B")} (Mask: ${lock4gMask})`
        : "4G Band Lock disabled (Auto)";
      setTimeout(() => updateDashboard(false), 1200);
    } else {
      el("actionMsg").textContent = `Band lock failed: ${res?.message || "Unknown"}`;
    }
  } catch (err) {
    el("actionMsg").textContent = err.message || "Band lock failed";
  }
}

async function rebootRouter() {
  if (!confirm("Are you sure you want to reboot the ZLT S50 router?")) return;
  try {
    setStatus("Rebooting...", "err");
    el("actionMsg").textContent = "Sending reboot command...";
    await sendAuthedCgi((sessionId) => ({
      cmd: 6,
      rebootType: 1,
      method: "POST",
      language: "EN",
      sessionId
    }));
    el("actionMsg").textContent = "Reboot sent! Router will come back online in ~60–90s.";
  } catch {
    el("actionMsg").textContent = "Reboot triggered (router restarting).";
  }
}

function restartPolling() {
  if (pollTimer) clearInterval(pollTimer);
  pollTimer = setInterval(() => updateDashboard(false), pollMs);
}

/* ==================== Event Listeners ==================== */
el("band4gSwitch").addEventListener("change", updateBandCheckboxState);
el("bandGrid").addEventListener("change", updateBandCheckboxState);
el("saveBandBtn").addEventListener("click", saveBandLock);
el("rebootBtn").addEventListener("click", rebootRouter);

el("smsJumpBtn").addEventListener("click", () => {
  el("smsSection").scrollIntoView({ behavior: "smooth", block: "start" });
});

document.querySelectorAll(".tab-btn[data-filter]").forEach((btn) => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".tab-btn[data-filter]").forEach((b) => b.classList.remove("active"));
    btn.classList.add("active");
    clientFilter = btn.dataset.filter;
    renderClientsTable();
  });
});

el("clientsBody").addEventListener("click", (e) => {
  const blockBtn = e.target.closest(".block-btn");
  if (blockBtn) {
    blockDevice(blockBtn.dataset.mac, blockBtn.dataset.host, blockBtn.dataset.subcmd);
  }
});

el("blockedBody").addEventListener("click", (e) => {
  const unblockBtn = e.target.closest(".unblock-btn");
  if (unblockBtn) {
    unblockDevice(unblockBtn.dataset.mac, unblockBtn.dataset.subcmd);
  }
});

el("manualBlockBtn").addEventListener("click", async () => {
  const mac = el("manualMacInput").value.trim();
  const remark = el("manualRemarkInput").value.trim();
  const subcmd = el("manualBandSelect").value;
  await blockDevice(mac, remark, subcmd);
  el("manualMacInput").value = "";
  el("manualRemarkInput").value = "";
});

el("reloadBlacklistBtn").addEventListener("click", async () => {
  el("blockedActionMsg").textContent = "Syncing blacklist from router...";
  await fetchBlacklistFromRouter();
  el("blockedActionMsg").textContent = "Blacklist synced.";
});

// SMS Center Events
document.querySelectorAll(".tab-btn[data-smstab]").forEach((btn) => {
  btn.addEventListener("click", () => switchSmsTab(btn.dataset.smstab));
});

el("smsRefreshBtn").addEventListener("click", async () => {
  el("smsActionMsg").textContent = "Refreshing SMS...";
  await Promise.all([fetchSmsBox("inbox"), fetchSmsBox("outbox"), fetchSmsSettings()]);
  el("smsActionMsg").textContent = "SMS refreshed.";
});

el("smsMarkAllBtn").addEventListener("click", () => markSmsRead("READ ALL"));
el("smsClearAllBtn").addEventListener("click", () => deleteSms("DELETE ALL", smsState.tab));

el("smsPrevBtn").addEventListener("click", () => {
  if (smsState.tab === "inbox" && smsState.inboxPage > 1) {
    smsState.inboxPage--;
    fetchSmsBox("inbox");
  } else if (smsState.tab === "outbox" && smsState.outboxPage > 1) {
    smsState.outboxPage--;
    fetchSmsBox("outbox");
  }
});

el("smsNextBtn").addEventListener("click", () => {
  if (smsState.tab === "inbox") {
    const maxP = Math.max(1, Math.ceil(smsState.inboxTotal / SMS_PAGE_SIZE));
    if (smsState.inboxPage < maxP) {
      smsState.inboxPage++;
      fetchSmsBox("inbox");
    }
  } else if (smsState.tab === "outbox") {
    const maxP = Math.max(1, Math.ceil(smsState.outboxTotal / SMS_PAGE_SIZE));
    if (smsState.outboxPage < maxP) {
      smsState.outboxPage++;
      fetchSmsBox("outbox");
    }
  }
});

el("smsBody").addEventListener("click", (e) => {
  const openBtn = e.target.closest(".sms-open-btn");
  if (openBtn) {
    openSmsModal(openBtn.dataset.idx);
    return;
  }
  const markBtn = e.target.closest(".sms-mark-btn");
  if (markBtn) {
    markSmsRead(markBtn.dataset.idx);
    return;
  }
  const delBtn = e.target.closest(".sms-del-btn");
  if (delBtn) {
    deleteSms(delBtn.dataset.idx, smsState.tab);
  }
});

el("smsContentInput").addEventListener("input", updateSmsCharCounter);
el("smsSendBtn").addEventListener("click", sendNewSms);

el("smsCloseReadBtn").addEventListener("click", () => el("smsReadModal").classList.remove("open"));
el("smsCopyBtn").addEventListener("click", async () => {
  if (!smsState.activeReadMsg) return;
  try {
    await navigator.clipboard.writeText(smsState.activeReadMsg.content);
    el("smsActionMsg").textContent = "Message text copied to clipboard.";
  } catch {
    el("smsActionMsg").textContent = "Could not copy text.";
  }
});

el("smsReplyBtn").addEventListener("click", () => {
  if (!smsState.activeReadMsg) return;
  const sender = smsState.activeReadMsg.number;
  el("smsReadModal").classList.remove("open");
  el("smsPhoneInput").value = sender;
  switchSmsTab("compose");
  el("smsContentInput").focus();
});

el("smsModalDeleteBtn").addEventListener("click", async () => {
  if (!smsState.activeReadMsg) return;
  const ok = await deleteSms(smsState.activeReadMsg.index, smsState.activeReadMsg.box);
  if (ok) el("smsReadModal").classList.remove("open");
});

// General Dashboard Controls
el("refreshBtn").addEventListener("click", () => {
  bandUiInitialized = false;
  updateDashboard(false);
});

el("pollSelect").addEventListener("change", () => {
  pollMs = parseInt(el("pollSelect").value, 10) || 2000;
  restartPolling();
});

el("settingsBtn").addEventListener("click", () => el("loginModal").classList.add("open"));
el("closeModalBtn").addEventListener("click", () => el("loginModal").classList.remove("open"));
el("saveLoginBtn").addEventListener("click", async () => {
  const username = el("userInput").value.trim();
  const password = el("passInput").value;
  await setStorage({ zlt_user: username, zlt_pass: password });
  el("loginModal").classList.remove("open");
  bandUiInitialized = false;
  await updateDashboard(true);
});

bindChartHover("speedChart", "speedTooltip", (idx) => {
  speedHoverIdx = idx;
  redrawCharts();
});

bindChartHover("signalChart", "signalTooltip", (idx) => {
  signalHoverIdx = idx;
  redrawCharts();
});

window.addEventListener("resize", redrawCharts);

window.addEventListener("DOMContentLoaded", async () => {
  const store = await getStorage(["zlt_user", "zlt_pass"]);
  if (store.zlt_user) el("userInput").value = store.zlt_user;
  if (store.zlt_pass) el("passInput").value = store.zlt_pass;
  if (!store.zlt_user || !store.zlt_pass) {
    el("loginModal").classList.add("open");
  }

  requestAnimationFrame(animateGauges);
  await updateDashboard(false);
  restartPolling();
});
import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import { getAuth, GoogleAuthProvider, signInWithPopup, signInWithRedirect, onAuthStateChanged, signOut } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import { getFirestore, collection, doc, onSnapshot, setDoc, getDoc, getDocs, query, where, writeBatch, serverTimestamp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";
import { firebaseConfig, DATABASE_ID } from "./firebase-config.js";

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app, DATABASE_ID);
const provider = new GoogleAuthProvider();

const DEFAULT_CATEGORIES = [
  "रेती (Reti)", "खड़ी (Khadi)", "सीमेंट (Cement)", "लोहा / सरिया (Steel)",
  "ईंट / वीट (Bricks)", "मुरुम (Murum)", "RMC (Ready-Mix Concrete)",
  "वॉटरप्रूफिंग / केमिकल (Waterproofing)", "ठेकेदार (Thekedar)",
  "मिस्त्री / लेबर (Mistri)", "जूनियर इंजीनियर (Jr. Engineer)",
  "साइट सुपरवाइज़र (Site Supervisor)", "इंजीनियर / आर्किटेक्ट (Engineer)",
  "वॉचमैन / गार्ड (Watchman)", "प्लंबर (Plumber)", "इलेक्ट्रीशियन (Electrician)",
  "पेंटर (Painter)", "टाइल्स / मार्बल (Tiles & Marble)",
  "फैब्रिकेशन / वेल्डिंग (Fabrication)", "सेंटरिंग / शटरिंग (Centering)",
  "प्लास्टर / POP (Plaster)", "फर्नीचर / कारपेंटर (Carpenter)",
  "JCB / मशीनरी / क्रेन (Machinery)", "पेट्रोल / डीज़ल (Fuel)",
  "ट्रांसपोर्ट / भाड़ा (Transport)", "बोरिंग / पानी टैंकर (Water)",
  "पगार / साइट खर्च (Pagar / Kharch)"
];
const CUSTOM_CAT = "अन्य / कस्टम (Other)";

const state = {
  user: null,
  view: "home",
  sitesRaw: [],
  subSitesRaw: [],
  entriesRaw: [],
  selectedSiteId: null,
  selectedSubSiteId: null,
  ledgerTab: "entries",
  homeSearch: "",
  historySiteId: "",
  historySubSiteId: "",
  historyType: "ALL",
  historySearch: "",
  historyFrom: "",
  historyTo: "",
  binTab: "entries",
  unsubs: [],
  deferredPrompt: null,
};

const $ = (id) => document.getElementById(id);
const esc = (s) => String(s ?? "").replace(/[&<>"']/g, (m) => ({ "&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;" }[m]));
const isDel = (d) => d?.isDeleted === true || d?.deleted === true;
const inr = (n) => (Number(n || 0) < 0 ? "-" : "") + "₹" + Math.abs(Math.round(Number(n || 0))).toLocaleString("en-IN");
const fmtDate = (ms) => ms ? new Date(ms).toLocaleDateString("en-IN", { day:"2-digit", month:"short", year:"numeric" }) : "-";
const fmtDateTime = (ms) => ms ? new Date(ms).toLocaleString("en-IN", { day:"2-digit", month:"short", year:"numeric", hour:"2-digit", minute:"2-digit" }) : "-";
const toDateInput = (ms) => {
  const d = new Date(ms || Date.now());
  return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,"0")}-${String(d.getDate()).padStart(2,"0")}`;
};

function toast(msg, ok = true) {
  const el = $("toast");
  el.textContent = msg;
  el.className = `toast ${ok ? "ok" : "err"}`;
  clearTimeout(window._t);
  window._t = setTimeout(() => el.classList.add("hidden"), 3200);
}

// Theme
function applyTheme(theme) {
  document.documentElement.setAttribute("data-theme", theme);
  localStorage.setItem("sitekhata_theme", theme);
  $("btn-theme-toggle").textContent = theme === "dark" ? "Light Mode" : "Dark Mode";
}
applyTheme(localStorage.getItem("sitekhata_theme") || "light");
$("btn-theme-toggle").onclick = () => applyTheme(document.documentElement.getAttribute("data-theme") === "dark" ? "light" : "dark");

// PWA install
if ("serviceWorker" in navigator) navigator.serviceWorker.register("./sw.js").catch(() => {});
window.addEventListener("beforeinstallprompt", (e) => {
  e.preventDefault();
  state.deferredPrompt = e;
  $("btn-install-pwa").classList.remove("hidden");
});
$("btn-install-pwa").onclick = async () => {
  if (!state.deferredPrompt) return;
  state.deferredPrompt.prompt();
  await state.deferredPrompt.userChoice;
  state.deferredPrompt = null;
  $("btn-install-pwa").classList.add("hidden");
};

// Auth
$("btn-google-login").onclick = async () => {
  $("auth-error").classList.add("hidden");
  try {
    await signInWithPopup(auth, provider);
  } catch (err) {
    if (err.code === "auth/popup-blocked") {
      await signInWithRedirect(auth, provider);
    } else {
      $("auth-error").textContent = err.code === "auth/unauthorized-domain"
        ? "Firebase Console -> Authentication -> Settings -> Authorized domains mein 'rohityeshi25.github.io' add karein."
        : (err.message || "Login failed.");
      $("auth-error").classList.remove("hidden");
    }
  }
};
$("btn-logout").onclick = () => signOut(auth);

function clearListeners() {
  state.unsubs.forEach((u) => { try { u(); } catch {} });
  state.unsubs = [];
}

onAuthStateChanged(auth, (user) => {
  clearListeners();
  state.user = user;
  if (!user) {
    $("app-shell").classList.add("hidden");
    $("auth-screen").classList.remove("hidden");
    return;
  }
  $("auth-screen").classList.add("hidden");
  $("app-shell").classList.remove("hidden");
  $("user-email").textContent = user.email || user.displayName || user.uid;

  const uid = user.uid;
  state.unsubs.push(
    onSnapshot(collection(db, "users", uid, "sites"), (snap) => {
      state.sitesRaw = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      if (!state.selectedSiteId || !activeSites().some((s) => s.id === state.selectedSiteId)) {
        state.selectedSiteId = activeSites()[0]?.id || null;
      }
      render();
    }, (e) => toast(e.message, false)),
    onSnapshot(collection(db, "users", uid, "sub_sites"), (snap) => {
      state.subSitesRaw = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    }, (e) => toast(e.message, false)),
    onSnapshot(collection(db, "users", uid, "entries"), (snap) => {
      state.entriesRaw = snap.docs.map((d) => ({ id: d.id, ...d.data() })).sort((a, b) => (b.entryTimeMillis || 0) - (a.entryTimeMillis || 0));
      render();
    }, (e) => toast(e.message, false))
  );
});

// Derived helpers
const activeSites = () => state.sitesRaw.filter((s) => !isDel(s));
const deletedSites = () => state.sitesRaw.filter((s) => isDel(s));
const activeSubSites = (siteId) => {
  const validIds = new Set(activeSites().map((s) => s.id));
  return state.subSitesRaw.filter((ss) => !isDel(ss) && validIds.has(ss.parentSiteId) && (!siteId || ss.parentSiteId === siteId));
};
const deletedSubSites = () => state.subSitesRaw.filter((ss) => isDel(ss));
const activeEntries = () => {
  const validIds = new Set(activeSites().map((s) => s.id));
  return state.entriesRaw.filter((e) => !isDel(e) && validIds.has(e.siteId));
};
const deletedEntries = () => state.entriesRaw.filter((e) => isDel(e));

// Sidebar navigation
document.querySelectorAll(".nav-item").forEach((btn) => {
  btn.onclick = () => {
    state.view = btn.dataset.view;
    document.querySelectorAll(".nav-item").forEach((b) => b.classList.toggle("active", b === btn));
    render();
  };
});
$("btn-new-entry-side").onclick = () => openEntryModal();

function render() {
  const binCount = deletedSites().length + deletedSubSites().length + deletedEntries().length;
  $("bin-badge").textContent = binCount;
  const root = $("view-container");
  if (state.view === "home") renderHome(root);
  else if (state.view === "ledger") renderLedger(root);
  else if (state.view === "history") renderHistory(root);
  else if (state.view === "bin") renderBin(root);
}

// 1. ALL SITES HOME
function renderHome(root) {
  const sites = activeSites();
  const entries = activeEntries();
  const totalBill = entries.reduce((a, e) => a + (e.billAmount || 0), 0);
  const totalPaid = entries.reduce((a, e) => a + (e.paidAmount || 0), 0);
  const totalBaaki = Math.max(0, totalBill - totalPaid);
  const q = state.homeSearch.trim().toLowerCase();

  const filteredSites = sites.filter((s) => !q || (s.name || "").toLowerCase().includes(q) || (s.shortCode || "").toLowerCase().includes(q));

  // Party balances
  const partyMap = new Map();
  entries.forEach((e) => {
    const k = `${e.siteId}|${e.category}|${e.party}`;
    const cur = partyMap.get(k) || { party: e.party, siteName: e.siteName, category: e.category, bill: 0, paid: 0 };
    cur.bill += e.billAmount || 0;
    cur.paid += e.paidAmount || 0;
    partyMap.set(k, cur);
  });
  const parties = [...partyMap.values()].map((p) => ({ ...p, baaki: Math.max(0, p.bill - p.paid) })).filter((p) => p.baaki > 0).sort((a, b) => b.baaki - a.baaki);

  root.innerHTML = `
    <div class="page-head">
      <h2>All Sites Dashboard</h2>
      <div class="row">
        <input id="home-search" class="input" style="width:240px" placeholder="Search site..." value="${esc(state.homeSearch)}" />
        <button id="btn-create-site" class="btn btn-primary">+ New Site</button>
      </div>
    </div>
    <div class="grid-3">
      <div class="card"><div class="stat-label">Kul Baaki (All Sites)</div><div class="stat-val mono text-warn">${inr(totalBaaki)}</div></div>
      <div class="card"><div class="stat-label">Total Bill</div><div class="stat-val mono">${inr(totalBill)}</div></div>
      <div class="card"><div class="stat-label">Total Diya (Paid)</div><div class="stat-val mono text-out">${inr(totalPaid)}</div></div>
    </div>
    <h3 style="margin:0 0 12px">Aapki Sites (${filteredSites.length})</h3>
    <div class="grid-2" style="margin-bottom:24px">
      ${filteredSites.length === 0 ? `<div class="card muted">Koi site nahi mili. "+ New Site" se banayein.</div>` : filteredSites.map((s) => {
        const se = entries.filter((e) => e.siteId === s.id);
        const sb = se.reduce((a, e) => a + (e.billAmount || 0), 0);
        const sp = se.reduce((a, e) => a + (e.paidAmount || 0), 0);
        const bk = Math.max(0, sb - sp);
        const subCount = activeSubSites(s.id).length;
        return `
          <div class="card site-card" data-open-site="${esc(s.id)}">
            <div class="row" style="justify-content:space-between;margin-bottom:8px">
              <div>
                <div style="font-weight:700;font-size:16px">${esc(s.name)}</div>
                <div class="muted">${esc(s.shortCode || s.name)} · ${se.length} entries${subCount ? ` · ${subCount} sub-sites` : ""}</div>
              </div>
              <div class="mono ${bk > 0 ? "text-warn" : "text-success"}" style="font-size:16px">${inr(bk)}</div>
            </div>
            <div class="muted">Bill ${inr(sb)} · Diya ${inr(sp)}</div>
          </div>`;
      }).join("")}
    </div>
    <h3 style="margin:0 0 12px">Party / Naam Baaki (${parties.length})</h3>
    <div class="table-wrap">
      <table>
        <thead><tr><th>Party</th><th>Site</th><th>Category</th><th>Bill</th><th>Paid</th><th>Baaki</th></tr></thead>
        <tbody>
          ${parties.length === 0 ? `<tr><td colspan="6" class="muted">Koi baaki pending nahi hai.</td></tr>` : parties.map((p) => `
            <tr>
              <td><b>${esc(p.party)}</b></td><td>${esc(p.siteName)}</td><td>${esc(p.category)}</td>
              <td class="mono">${inr(p.bill)}</td><td class="mono text-out">${inr(p.paid)}</td>
              <td class="mono text-warn">${inr(p.baaki)}</td>
            </tr>`).join("")}
        </tbody>
      </table>
    </div>`;

  $("home-search").oninput = (e) => { state.homeSearch = e.target.value; renderHome(root); };
  $("btn-create-site").onclick = openCreateSiteModal;
  root.querySelectorAll("[data-open-site]").forEach((el) => {
    el.onclick = () => {
      state.selectedSiteId = el.dataset.openSite;
      state.selectedSubSiteId = null;
      state.view = "ledger";
      document.querySelectorAll(".nav-item").forEach((b) => b.classList.toggle("active", b.dataset.view === "ledger"));
      render();
    };
  });
}

// 2. SITE LEDGER
function renderLedger(root) {
  const sites = activeSites();
  const site = sites.find((s) => s.id === state.selectedSiteId) || sites[0] || null;
  if (!site) {
    root.innerHTML = `<div class="card">Pehle All Sites mein jakar ek Site banayein.</div>`;
    return;
  }
  state.selectedSiteId = site.id;
  const subSites = activeSubSites(site.id);
  if (state.selectedSubSiteId && !subSites.some((ss) => ss.id === state.selectedSubSiteId)) state.selectedSubSiteId = null;

  const entries = activeEntries().filter((e) => e.siteId === site.id && (!state.selectedSubSiteId || e.subSiteId === state.selectedSubSiteId));
  const totalBill = entries.reduce((a, e) => a + (e.billAmount || 0), 0);
  const totalPaid = entries.reduce((a, e) => a + (e.paidAmount || 0), 0);
  const totalBaaki = Math.max(0, totalBill - totalPaid);

  // Category summaries
  const catMap = new Map();
  entries.forEach((e) => {
    const c = catMap.get(e.category) || { name: e.category, bill: 0, paid: 0, lastParty: e.party };
    c.bill += e.billAmount || 0;
    c.paid += e.paidAmount || 0;
    catMap.set(e.category, c);
  });
  const cats = [...catMap.values()].map((c) => ({ ...c, baaki: Math.max(0, c.bill - c.paid), pct: c.bill > 0 ? Math.min(100, Math.round((c.paid / c.bill) * 100)) : 100 }));

  root.innerHTML = `
    <div class="page-head">
      <div class="row">
        <select id="ledger-site-select" class="select" style="width:240px">
          ${sites.map((s) => `<option value="${esc(s.id)}" ${s.id === site.id ? "selected" : ""}>${esc(s.name)}</option>`).join("")}
        </select>
        <button id="btn-del-site" class="btn btn-danger btn-sm">Delete Site</button>
      </div>
      <button id="btn-ledger-add" class="btn btn-success">+ Add Site Entry</button>
    </div>

    <div class="chips">
      <button class="chip ${!state.selectedSubSiteId ? "active" : ""}" data-sub="">All</button>
      ${subSites.map((ss) => `
        <button class="chip ${state.selectedSubSiteId === ss.id ? "active" : ""}" data-sub="${esc(ss.id)}">${esc(ss.name)}</button>
        ${state.selectedSubSiteId === ss.id ? `<button class="btn btn-danger btn-sm" id="btn-del-sub" data-id="${esc(ss.id)}">Delete Sub-Site</button>` : ""}
      `).join("")}
      <button class="chip" id="btn-add-sub">+ Add Sub-Site</button>
    </div>

    <div class="grid-3">
      <div class="card"><div class="stat-label">Kitna Baaki (Pending)</div><div class="stat-val mono ${totalBaaki > 0 ? "text-warn" : "text-success"}">${inr(totalBaaki)}</div></div>
      <div class="card"><div class="stat-label">Total Bill</div><div class="stat-val mono">${inr(totalBill)}</div></div>
      <div class="card"><div class="stat-label">Kitna Diya (Paid)</div><div class="stat-val mono text-out">${inr(totalPaid)}</div></div>
    </div>

    <div class="chips">
      <button class="chip ${state.ledgerTab === "entries" ? "active" : ""}" data-ltab="entries">Daily Entries (${entries.length})</button>
      <button class="chip ${state.ledgerTab === "materials" ? "active" : ""}" data-ltab="materials">Materials / Categories (${cats.length})</button>
    </div>

    ${state.ledgerTab === "materials" ? `
      <div class="grid-2">
        ${cats.length === 0 ? `<div class="card muted">Koi material/category entry nahi hai.</div>` : cats.map((c) => `
          <div class="card">
            <div class="row" style="justify-content:space-between">
              <b>${esc(c.name)}</b>
              <span class="badge ${c.baaki > 0 ? "badge-due" : "badge-paid"}">${c.baaki > 0 ? "Baaki Hai" : "Paid"}</span>
            </div>
            <div class="muted" style="margin-top:4px">Bill ${inr(c.bill)} · Diya ${inr(c.paid)}</div>
            <div class="progress-bar"><div class="progress-fill ${c.baaki === 0 ? "done" : ""}" style="width:${c.pct}%"></div></div>
            <div class="row" style="justify-content:space-between">
              <span class="muted">${c.pct}% paid · Baaki <b class="mono">${inr(c.baaki)}</b></span>
              ${c.baaki > 0 ? `<button class="btn btn-success btn-sm" data-pay-cat="${esc(c.name)}" data-pay-amt="${c.baaki}" data-pay-party="${esc(c.lastParty)}">Pay Baaki</button>` : ""}
            </div>
          </div>`).join("")}
      </div>
    ` : `
      <div class="table-wrap">
        <table>
          <thead><tr><th>Date</th><th>Category / Party</th><th>Sub-Site</th><th>Mode</th><th>Bill</th><th>Diya</th><th>Baaki</th><th>Actions</th></tr></thead>
          <tbody>
            ${entries.length === 0 ? `<tr><td colspan="8" class="muted">Abhi koi entry nahi hai.</td></tr>` : entries.map((e) => {
              const bk = Math.max(0, (e.billAmount || 0) - (e.paidAmount || 0));
              const hasPic = e.hasReceipt || (e.receiptImageBase64 && e.receiptImageBase64.length > 0);
              return `
                <tr>
                  <td class="mono">${fmtDate(e.entryTimeMillis)}</td>
                  <td><b>${esc(e.category)}</b><div class="muted">${esc(e.party)}${e.detail ? " · " + esc(e.detail) : ""}</div></td>
                  <td><span class="badge badge-sub">${esc(e.subSiteName || "Main / General")}</span></td>
                  <td>${esc(e.paymentMode || "CASH")}</td>
                  <td class="mono">${e.billAmount ? inr(e.billAmount) : "-"}</td>
                  <td class="mono text-out">${e.paidAmount ? inr(e.paidAmount) : "-"}</td>
                  <td class="mono ${bk > 0 ? "text-warn" : "text-success"}">${inr(bk)}</td>
                  <td>
                    <div class="row" style="gap:6px">
                      ${hasPic ? `<button class="btn btn-outline btn-sm" data-view-pic="${esc(e.id)}">Photo</button>` : ""}
                      <button class="btn btn-outline btn-sm" data-edit-entry="${esc(e.id)}">Edit</button>
                      <button class="btn btn-danger btn-sm" data-del-entry="${esc(e.id)}">Delete</button>
                    </div>
                  </td>
                </tr>`;
            }).join("")}
          </tbody>
        </table>
      </div>
    `}`;

  $("ledger-site-select").onchange = (e) => { state.selectedSiteId = e.target.value; state.selectedSubSiteId = null; render(); };
  $("btn-ledger-add").onclick = () => openEntryModal();
  $("btn-add-sub").onclick = () => openCreateSubSiteModal(site.id);
  $("btn-del-site").onclick = () => softDelete("sites", site.id, `Site "${site.name}" ko Recycle Bin mein bhejein?`);
  const delSubBtn = $("btn-del-sub");
  if (delSubBtn) delSubBtn.onclick = () => softDelete("sub_sites", delSubBtn.dataset.id, "Is Sub-Site ko Recycle Bin mein bhejein?");

  root.querySelectorAll("[data-sub]").forEach((b) => b.onclick = () => { state.selectedSubSiteId = b.dataset.sub || null; render(); });
  root.querySelectorAll("[data-ltab]").forEach((b) => b.onclick = () => { state.ledgerTab = b.dataset.ltab; render(); });
  root.querySelectorAll("[data-edit-entry]").forEach((b) => b.onclick = () => openEntryModal(state.entriesRaw.find((x) => x.id === b.dataset.editEntry)));
  root.querySelectorAll("[data-del-entry]").forEach((b) => b.onclick = () => softDelete("entries", b.dataset.delEntry, "Is entry ko Recycle Bin mein bhejein?"));
  root.querySelectorAll("[data-view-pic]").forEach((b) => b.onclick = () => openReceiptModal(b.dataset.viewPic));
  root.querySelectorAll("[data-pay-cat]").forEach((b) => b.onclick = () => openPayModal(site, b.dataset.payCat, Number(b.dataset.payAmt), b.dataset.payParty));
}

// 3. FULL HISTORY & PRINT / PDF
function renderHistory(root) {
  const sites = activeSites();
  const subSites = state.historySiteId ? activeSubSites(state.historySiteId) : [];
  let list = activeEntries();
  if (state.historySiteId) list = list.filter((e) => e.siteId === state.historySiteId);
  if (state.historySubSiteId) list = list.filter((e) => e.subSiteId === state.historySubSiteId);
  if (state.historyType !== "ALL") list = list.filter((e) => e.entryType === state.historyType);
  if (state.historyFrom) {
    const f = new Date(state.historyFrom + "T00:00:00").getTime();
    list = list.filter((e) => (e.entryTimeMillis || 0) >= f);
  }
  if (state.historyTo) {
    const t = new Date(state.historyTo + "T23:59:59").getTime();
    list = list.filter((e) => (e.entryTimeMillis || 0) <= t);
  }
  const q = state.historySearch.trim().toLowerCase();
  if (q) list = list.filter((e) => `${e.party} ${e.category} ${e.detail} ${e.siteName} ${e.subSiteName || ""}`.toLowerCase().includes(q));

  const totalBill = list.reduce((a, e) => a + (e.billAmount || 0), 0);
  const totalPaid = list.reduce((a, e) => a + (e.paidAmount || 0), 0);
  const totalBaaki = Math.max(0, totalBill - totalPaid);

  root.innerHTML = `
    <div class="page-head">
      <h2>Full Hisab History &amp; PDF Report</h2>
      <button id="btn-print-pdf" class="btn btn-success">Print / Save A4 PDF</button>
    </div>
    <div class="card" style="margin-bottom:16px">
      <div class="row">
        <input id="h-search" class="input" style="width:200px" placeholder="Search party, work..." value="${esc(state.historySearch)}" />
        <select id="h-site" class="select" style="width:180px">
          <option value="">All Sites</option>
          ${sites.map((s) => `<option value="${esc(s.id)}" ${state.historySiteId === s.id ? "selected" : ""}>${esc(s.name)}</option>`).join("")}
        </select>
        ${state.historySiteId ? `
          <select id="h-sub" class="select" style="width:170px">
            <option value="">All Sub-Sites</option>
            ${subSites.map((ss) => `<option value="${esc(ss.id)}" ${state.historySubSiteId === ss.id ? "selected" : ""}>${esc(ss.name)}</option>`).join("")}
          </select>` : ""}
        <select id="h-type" class="select" style="width:130px">
          <option value="ALL" ${state.historyType === "ALL" ? "selected" : ""}>All Types</option>
          <option value="BILL" ${state.historyType === "BILL" ? "selected" : ""}>Bills Only</option>
          <option value="PAYMENT" ${state.historyType === "PAYMENT" ? "selected" : ""}>Payments Only</option>
        </select>
        <input id="h-from" type="date" class="input" style="width:150px" value="${esc(state.historyFrom)}" />
        <input id="h-to" type="date" class="input" style="width:150px" value="${esc(state.historyTo)}" />
      </div>
    </div>
    <div class="grid-3">
      <div class="card"><div class="stat-label">Filtered Bill</div><div class="stat-val mono">${inr(totalBill)}</div></div>
      <div class="card"><div class="stat-label">Filtered Paid</div><div class="stat-val mono text-out">${inr(totalPaid)}</div></div>
      <div class="card"><div class="stat-label">Filtered Baaki</div><div class="stat-val mono text-warn">${inr(totalBaaki)}</div></div>
    </div>
    <div class="table-wrap">
      <table>
        <thead><tr><th>Date</th><th>Site / Sub-Site</th><th>Category &amp; Party</th><th>Mode</th><th>Bill</th><th>Paid</th><th>Actions</th></tr></thead>
        <tbody>
          ${list.length === 0 ? `<tr><td colspan="7" class="muted">Koi entry nahi mili.</td></tr>` : list.map((e) => `
            <tr>
              <td class="mono">${fmtDate(e.entryTimeMillis)}</td>
              <td><b>${esc(e.siteName)}</b><div class="muted">${esc(e.subSiteName || "Main / General")}</div></td>
              <td><b>${esc(e.category)}</b><div class="muted">${esc(e.party)}${e.detail ? " · " + esc(e.detail) : ""}</div></td>
              <td>${esc(e.paymentMode || "CASH")}</td>
              <td class="mono">${e.billAmount ? inr(e.billAmount) : "-"}</td>
              <td class="mono text-out">${e.paidAmount ? inr(e.paidAmount) : "-"}</td>
              <td>
                <div class="row" style="gap:6px">
                  ${(e.hasReceipt || e.receiptImageBase64) ? `<button class="btn btn-outline btn-sm" data-view-pic="${esc(e.id)}">Photo</button>` : ""}
                  <button class="btn btn-outline btn-sm" data-edit-entry="${esc(e.id)}">Edit</button>
                  <button class="btn btn-danger btn-sm" data-del-entry="${esc(e.id)}">Delete</button>
                </div>
              </td>
            </tr>`).join("")}
        </tbody>
      </table>
    </div>`;

  $("h-search").oninput = (e) => { state.historySearch = e.target.value; renderHistory(root); };
  $("h-site").onchange = (e) => { state.historySiteId = e.target.value; state.historySubSiteId = ""; renderHistory(root); };
  if ($("h-sub")) $("h-sub").onchange = (e) => { state.historySubSiteId = e.target.value; renderHistory(root); };
  $("h-type").onchange = (e) => { state.historyType = e.target.value; renderHistory(root); };
  $("h-from").onchange = (e) => { state.historyFrom = e.target.value; renderHistory(root); };
  $("h-to").onchange = (e) => { state.historyTo = e.target.value; renderHistory(root); };
  $("btn-print-pdf").onclick = () => printPdfStatement(list, totalBill, totalPaid, totalBaaki);
  root.querySelectorAll("[data-edit-entry]").forEach((b) => b.onclick = () => openEntryModal(state.entriesRaw.find((x) => x.id === b.dataset.editEntry)));
  root.querySelectorAll("[data-del-entry]").forEach((b) => b.onclick = () => softDelete("entries", b.dataset.delEntry, "Is entry ko Recycle Bin mein bhejein?"));
  root.querySelectorAll("[data-view-pic]").forEach((b) => b.onclick = () => openReceiptModal(b.dataset.viewPic));
}

function printPdfStatement(entries, totalBill, totalPaid, totalBaaki) {
  if (!entries.length) return toast("Print karne ke liye koi entry nahi hai.", false);
  const sorted = [...entries].sort((a, b) => (a.entryTimeMillis || 0) - (b.entryTimeMillis || 0));
  const siteName = state.historySiteId ? (activeSites().find((s) => s.id === state.historySiteId)?.name || "Site") : "All Sites";
  const period = state.historyFrom || state.historyTo ? `${state.historyFrom || "Start"} to ${state.historyTo || "Today"}` : "Complete Statement";
  $("print-area").innerHTML = `
    <div style="border-bottom:3px solid #0f2537;padding-bottom:10px;margin-bottom:14px;display:flex;justify-content:space-between">
      <div><h2 style="margin:0;color:#0f2537">SiteKhata — Hisab-Kitab Statement</h2><div>Site: <b>${esc(siteName)}</b> | Period: ${esc(period)}</div></div>
      <div style="text-align:right;font-size:12px">Generated: ${fmtDateTime(Date.now())}</div>
    </div>
    <div style="display:flex;gap:14px;margin-bottom:14px">
      <div style="flex:1;border:1px solid #cbd5e1;padding:10px;border-radius:8px">Total Bill: <b class="mono">${inr(totalBill)}</b></div>
      <div style="flex:1;border:1px solid #cbd5e1;padding:10px;border-radius:8px">Total Paid: <b class="mono">${inr(totalPaid)}</b></div>
      <div style="flex:1;border:1px solid #cbd5e1;padding:10px;border-radius:8px">Balance Due: <b class="mono">${inr(totalBaaki)}</b></div>
    </div>
    <table>
      <thead><tr><th>Date</th><th>Site / Sub-Site</th><th>Party &amp; Detail</th><th>Work / Category</th><th>Mode</th><th>Bill</th><th>Paid</th></tr></thead>
      <tbody>
        ${sorted.map((e) => `
          <tr>
            <td>${fmtDate(e.entryTimeMillis)}</td>
            <td>${esc(e.siteName)}${e.subSiteName ? " / " + esc(e.subSiteName) : ""}</td>
            <td><b>${esc(e.party)}</b>${e.detail ? " — " + esc(e.detail) : ""}</td>
            <td>${esc(e.category)}</td><td>${esc(e.paymentMode || "CASH")}</td>
            <td class="mono">${e.billAmount ? inr(e.billAmount) : "-"}</td>
            <td class="mono">${e.paidAmount ? inr(e.paidAmount) : "-"}</td>
          </tr>`).join("")}
      </tbody>
    </table>`;
  window.print();
}

// 4. RECYCLE BIN
function renderBin(root) {
  const ds = deletedSites(), dss = deletedSubSites(), de = deletedEntries();
  const siteNames = Object.fromEntries(state.sitesRaw.map((s) => [s.id, s.name]));
  root.innerHTML = `
    <div class="page-head"><h2>Recycle Bin</h2></div>
    <div class="chips">
      <button class="chip ${state.binTab === "entries" ? "active" : ""}" data-btab="entries">Entries (${de.length})</button>
      <button class="chip ${state.binTab === "sites" ? "active" : ""}" data-btab="sites">Sites (${ds.length})</button>
      <button class="chip ${state.binTab === "sub_sites" ? "active" : ""}" data-btab="sub_sites">Sub-Sites (${dss.length})</button>
    </div>
    <div class="grid-2">
      ${state.binTab === "sites" ? (ds.length === 0 ? `<div class="card muted">Koi deleted site nahi hai.</div>` : ds.map((s) => binCard(s.name, `Site · ${s.shortCode || ""}`, s.deletedAt, "sites", s.id)).join("")) : ""}
      ${state.binTab === "sub_sites" ? (dss.length === 0 ? `<div class="card muted">Koi deleted sub-site nahi hai.</div>` : dss.map((ss) => binCard(ss.name, `Sub-Site · ${siteNames[ss.parentSiteId] || "Site"}`, ss.deletedAt, "sub_sites", ss.id)).join("")) : ""}
      ${state.binTab === "entries" ? (de.length === 0 ? `<div class="card muted">Koi deleted entry nahi hai.</div>` : de.map((e) => binCard(`${e.category} · ${e.party}`, `${e.siteName} · ${inr(e.entryType === "PAYMENT" ? e.paidAmount : e.billAmount)}`, e.deletedAt, "entries", e.id)).join("")) : ""}
    </div>`;

  root.querySelectorAll("[data-btab]").forEach((b) => b.onclick = () => { state.binTab = b.dataset.btab; render(); });
  root.querySelectorAll("[data-restore]").forEach((b) => b.onclick = () => restoreItem(b.dataset.col, b.dataset.restore));
  root.querySelectorAll("[data-perm]").forEach((b) => b.onclick = () => permanentDelete(b.dataset.col, b.dataset.perm));
}

function binCard(title, detail, deletedAt, col, id) {
  return `
    <div class="card">
      <div style="font-weight:700">${esc(title)}</div>
      <div class="muted" style="margin:4px 0">${esc(detail)}</div>
      <div class="muted" style="margin-bottom:10px">Deleted: ${fmtDateTime(deletedAt)}</div>
      <div class="row">
        <button class="btn btn-success btn-sm" data-col="${col}" data-restore="${esc(id)}">Restore</button>
        <button class="btn btn-danger btn-sm" data-col="${col}" data-perm="${esc(id)}">Delete Forever</button>
      </div>
    </div>`;
}

// FIRESTORE MUTATIONS
async function softDelete(col, id, msg) {
  if (!confirm(msg)) return;
  try {
    const uid = state.user.uid;
    await setDoc(doc(db, "users", uid, col, id), { isDeleted: true, deletedAt: Date.now(), deletedBy: uid }, { merge: true });
    toast("Recycle Bin mein move ho gaya.");
  } catch (e) { toast(e.message, false); }
}

async function restoreItem(col, id) {
  try {
    await setDoc(doc(db, "users", state.user.uid, col, id), { isDeleted: false, deletedAt: null, deletedBy: null }, { merge: true });
    toast("Item restore ho gaya!");
  } catch (e) { toast(e.message, false); }
}

async function commitDeletes(refs) {
  const unique = [...new Map(refs.map((r) => [r.path, r])).values()];
  for (let i = 0; i < unique.length; i += 400) {
    const batch = writeBatch(db);
    unique.slice(i, i + 400).forEach((r) => batch.delete(r));
    await batch.commit();
  }
}

async function permanentDelete(col, id) {
  if (!confirm("Hamesha ke liye delete karein? Yeh wapas nahi aayega.")) return;
  try {
    const uid = state.user.uid;
    const refs = [doc(db, "users", uid, col, id)];
    if (col === "entries") {
      refs.push(doc(db, "users", uid, "receipts", id));
    } else if (col === "sub_sites") {
      const es = await getDocs(query(collection(db, "users", uid, "entries"), where("subSiteId", "==", id)));
      es.forEach((d) => { refs.push(d.ref, doc(db, "users", uid, "receipts", d.id)); });
    } else if (col === "sites") {
      const sss = await getDocs(query(collection(db, "users", uid, "sub_sites"), where("parentSiteId", "==", id)));
      sss.forEach((d) => refs.push(d.ref));
      const es = await getDocs(query(collection(db, "users", uid, "entries"), where("siteId", "==", id)));
      es.forEach((d) => { refs.push(d.ref, doc(db, "users", uid, "receipts", d.id)); });
    }
    await commitDeletes(refs);
    toast("Permanently delete ho gaya.");
  } catch (e) { toast(e.message, false); }
}

// MODALS
function showModal(html) {
  const root = $("modal-root");
  root.innerHTML = `<div class="modal">${html}</div>`;
  root.classList.remove("hidden");
  root.onclick = (e) => { if (e.target === root) closeModal(); };
  root.querySelectorAll("[data-close-modal]").forEach((b) => b.onclick = closeModal);
}
function closeModal() { $("modal-root").classList.add("hidden"); $("modal-root").innerHTML = ""; }

function openCreateSiteModal() {
  showModal(`
    <div class="modal-head"><h3>Nayi Site Banayein</h3><button class="btn btn-outline btn-sm" data-close-modal>X</button></div>
    <form id="f-site" class="form-grid">
      <div><label class="lbl">Site Name</label><input name="name" class="input" required placeholder="e.g. Shirpur Tower" /></div>
      <div><label class="lbl">Short Code</label><input name="code" class="input" placeholder="e.g. ST" /></div>
      <button class="btn btn-success full">Create Site</button>
    </form>`);
  $("f-site").onsubmit = async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const name = fd.get("name").trim();
    const shortCode = (fd.get("code").trim() || name.split(" ")[0]).slice(0, 24);
    try {
      const ref = doc(collection(db, "users", state.user.uid, "sites"));
      await setDoc(ref, { name, shortCode, iconType: "apartment", isDeleted: false, createdAt: serverTimestamp(), updatedAt: serverTimestamp() });
      closeModal();
      toast("Nayi site ban gayi!");
    } catch (err) { toast(err.message, false); }
  };
}

function openCreateSubSiteModal(parentSiteId) {
  showModal(`
    <div class="modal-head"><h3>Add Sub-Site</h3><button class="btn btn-outline btn-sm" data-close-modal>X</button></div>
    <form id="f-sub" class="form-grid">
      <div><label class="lbl">Sub-Site Name</label><input name="name" class="input" required placeholder="e.g. Wing A, Floor 2" /></div>
      <button class="btn btn-success full">Create Sub-Site</button>
    </form>`);
  $("f-sub").onsubmit = async (e) => {
    e.preventDefault();
    const name = new FormData(e.target).get("name").trim();
    if (!name) return;
    try {
      const ref = doc(collection(db, "users", state.user.uid, "sub_sites"));
      await setDoc(ref, { parentSiteId, name, isDeleted: false, createdAt: serverTimestamp() });
      closeModal();
      toast("Sub-Site add ho gaya!");
    } catch (err) { toast(err.message, false); }
  };
}

function compressFileToBase64(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => {
        const max = 1080;
        const scale = Math.min(1, max / Math.max(img.width, img.height));
        const c = document.createElement("canvas");
        c.width = Math.max(1, Math.round(img.width * scale));
        c.height = Math.max(1, Math.round(img.height * scale));
        c.getContext("2d").drawImage(img, 0, 0, c.width, c.height);
        const dataUrl = c.toDataURL("image/jpeg", 0.72);
        resolve(dataUrl.split(",")[1] || "");
      };
      img.onerror = reject;
      img.src = reader.result;
    };
    reader.onerror = reject;
    reader.readAsDataURL(file);
  });
}

function openEntryModal(existing = null) {
  const sites = activeSites();
  if (!sites.length) return toast("Pehle ek Site banayein.", false);
  const initSiteId = existing?.siteId || state.selectedSiteId || sites[0].id;
  const isKnownCat = !existing || DEFAULT_CATEGORIES.includes(existing.category);
  let newReceiptBase64 = null;
  let removeReceipt = false;

  showModal(`
    <div class="modal-head"><h3>${existing ? "Edit Hisab Entry" : "Add Hisab Entry"}</h3><button class="btn btn-outline btn-sm" data-close-modal>X</button></div>
    <form id="f-entry" class="form-grid">
      <div class="form-row-2">
        <div>
          <label class="lbl">Site</label>
          <select name="siteId" id="m-site" class="select" ${existing ? "disabled" : ""}>
            ${sites.map((s) => `<option value="${esc(s.id)}" ${s.id === initSiteId ? "selected" : ""}>${esc(s.name)}</option>`).join("")}
          </select>
        </div>
        <div>
          <label class="lbl">Sub-Site</label>
          <select name="subSiteId" id="m-sub" class="select"></select>
        </div>
      </div>
      <div class="form-row-2">
        <div><label class="lbl">Entry Date</label><input type="date" name="date" class="input" max="${toDateInput(Date.now())}" value="${toDateInput(existing?.entryTimeMillis || Date.now())}" required /></div>
        <div>
          <label class="lbl">Payment Mode</label>
          <select name="mode" class="select">
            ${["CASH","UPI","BANK","CHEQUE"].map((m) => `<option value="${m}" ${(existing?.paymentMode || "CASH") === m ? "selected" : ""}>${m}</option>`).join("")}
          </select>
        </div>
      </div>
      <div>
        <label class="lbl">Category / Work</label>
        <select name="category" id="m-cat" class="select">
          ${[...DEFAULT_CATEGORIES, CUSTOM_CAT].map((c) => `<option value="${esc(c)}" ${(isKnownCat ? (existing?.category || DEFAULT_CATEGORIES[0]) : CUSTOM_CAT) === c ? "selected" : ""}>${esc(c)}</option>`).join("")}
        </select>
      </div>
      <div id="m-custom-wrap" class="${isKnownCat ? "hidden" : ""}">
        <label class="lbl">Custom Category Name</label>
        <input name="customCat" class="input" value="${esc(isKnownCat ? "" : existing.category)}" />
      </div>
      <div class="form-row-2">
        <div><label class="lbl">Party / Person</label><input name="party" class="input" value="${esc(existing?.party || "")}" placeholder="Supplier / Mistri name" /></div>
        <div><label class="lbl">Detail / Note</label><input name="detail" class="input" value="${esc(existing?.detail || "")}" placeholder="e.g. 4 trip reti" /></div>
      </div>
      <div class="form-row-2">
        <div><label class="lbl">Total Bill (₹)</label><input type="number" min="0" name="bill" id="m-bill" class="input mono" value="${existing ? existing.billAmount : ""}" ${existing?.entryType === "PAYMENT" ? "readonly" : ""} /></div>
        <div><label class="lbl">Kitna Diya (₹)</label><input type="number" min="0" name="paid" id="m-paid" class="input mono" value="${existing ? existing.paidAmount : "0"}" /></div>
      </div>
      <div>
        <label class="lbl">Receipt / Screenshot (Optional)</label>
        <input type="file" id="m-file" accept="image/*" class="input" />
        ${existing?.hasReceipt ? `<button type="button" id="m-rm-pic" class="btn-link danger">Remove existing photo</button>` : ""}
      </div>
      <button class="btn btn-success btn-lg full">${existing ? "Save Changes" : "Save Hisab"}</button>
    </form>`);

  function fillSubs(sId, preId) {
    const subs = activeSubSites(sId);
    $("m-sub").innerHTML = `<option value="">Main Site / General</option>` + subs.map((ss) => `<option value="${esc(ss.id)}" ${ss.id === preId ? "selected" : ""}>${esc(ss.name)}</option>`).join("");
  }
  fillSubs(initSiteId, existing?.subSiteId || state.selectedSubSiteId || "");
  $("m-site").onchange = (e) => fillSubs(e.target.value, "");
  $("m-cat").onchange = (e) => $("m-custom-wrap").classList.toggle("hidden", e.target.value !== CUSTOM_CAT);
  if ($("m-rm-pic")) $("m-rm-pic").onclick = () => { removeReceipt = true; newReceiptBase64 = null; toast("Photo save karne par hat jayegi."); };
  $("m-file").onchange = async (e) => {
    const f = e.target.files?.[0];
    if (!f) return;
    newReceiptBase64 = await compressFileToBase64(f);
    removeReceipt = false;
    toast("Photo attach ho gayi.");
  };

  $("f-entry").onsubmit = async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const uid = state.user.uid;
    const siteId = existing ? existing.siteId : fd.get("siteId");
    const site = sites.find((s) => s.id === siteId);
    const subId = fd.get("subSiteId") || null;
    const subName = subId ? (activeSubSites(siteId).find((ss) => ss.id === subId)?.name || null) : null;
    const cat = fd.get("category") === CUSTOM_CAT ? fd.get("customCat").trim() : fd.get("category");
    if (!cat) return toast("Category naam likhein.", false);

    const billAmt = Math.max(0, Math.round(Number(fd.get("bill") || 0)));
    const rawPaid = Math.max(0, Math.round(Number(fd.get("paid") || 0)));
    const isPayment = existing?.entryType === "PAYMENT";
    if (!isPayment && billAmt <= 0) return toast("Total Bill ₹0 se zyada hona chahiye.", false);
    if (isPayment && rawPaid <= 0) return toast("Paid amount ₹0 se zyada hona chahiye.", false);
    const paidAmt = isPayment ? rawPaid : Math.min(rawPaid, billAmt);

    const pickedDate = new Date(fd.get("date") + "T12:00:00").getTime();
    const entryTimeMillis = Math.min(pickedDate, Date.now());
    const hasReceipt = removeReceipt ? false : (newReceiptBase64 ? true : Boolean(existing?.hasReceipt || existing?.receiptImageBase64));

    try {
      const batch = writeBatch(db);
      const entryRef = existing ? doc(db, "users", uid, "entries", existing.id) : doc(collection(db, "users", uid, "entries"));
      const receiptRef = doc(db, "users", uid, "receipts", entryRef.id);
      const payload = {
        siteId,
        siteName: existing ? existing.siteName : (site?.shortCode || site?.name || "Site"),
        subSiteId: subId,
        subSiteName: subName,
        category: cat,
        party: fd.get("party").trim() || "Supplier",
        detail: fd.get("detail").trim(),
        entryType: isPayment ? "PAYMENT" : "BILL",
        billAmount: isPayment ? 0 : billAmt,
        paidAmount: paidAmt,
        paymentMode: fd.get("mode") || "CASH",
        hasReceipt,
        entryTimeMillis,
        isDeleted: false,
        updatedAt: serverTimestamp(),
      };
      if (!existing) payload.createdAt = serverTimestamp();
      if (removeReceipt) payload.receiptImageBase64 = "";
      batch.set(entryRef, payload, { merge: true });
      if (removeReceipt) batch.delete(receiptRef);
      else if (newReceiptBase64) batch.set(receiptRef, { entryId: entryRef.id, imageBase64: newReceiptBase64, createdAt: serverTimestamp(), updatedAt: serverTimestamp() }, { merge: true });
      await batch.commit();
      closeModal();
      toast(existing ? "Entry update ho gayi!" : "Hisab save ho gaya!");
    } catch (err) { toast(err.message, false); }
  };
}

function openPayModal(site, category, baaki, lastParty) {
  const subId = state.selectedSubSiteId || null;
  const subName = subId ? (activeSubSites(site.id).find((s) => s.id === subId)?.name || null) : null;
  showModal(`
    <div class="modal-head"><h3>Pay Baaki — ${esc(category)}</h3><button class="btn btn-outline btn-sm" data-close-modal>X</button></div>
    <form id="f-pay" class="form-grid">
      <div class="muted">Current Baaki: <b class="mono text-warn">${inr(baaki)}</b></div>
      <div><label class="lbl">Payment Amount (₹)</label><input type="number" min="1" name="amt" class="input mono" value="${baaki}" required /></div>
      <div class="form-row-2">
        <div><label class="lbl">Party</label><input name="party" class="input" value="${esc(lastParty || "Payment Settled")}" /></div>
        <div><label class="lbl">Mode</label><select name="mode" class="select"><option>CASH</option><option>UPI</option><option>BANK</option><option>CHEQUE</option></select></div>
      </div>
      <div><label class="lbl">Note</label><input name="note" class="input" placeholder="Baaki payment" /></div>
      <button class="btn btn-success full">Save Payment</button>
    </form>`);
  $("f-pay").onsubmit = async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const paidAmount = Math.max(0, Math.round(Number(fd.get("amt") || 0)));
    if (paidAmount <= 0) return toast("Amount ₹0 se zyada rakhein.", false);
    try {
      const ref = doc(collection(db, "users", state.user.uid, "entries"));
      await setDoc(ref, {
        siteId: site.id, siteName: site.shortCode || site.name,
        subSiteId: subId, subSiteName: subName,
        category, party: fd.get("party").trim() || "Payment Settled",
        detail: fd.get("note").trim() || "Baaki payment",
        entryType: "PAYMENT", billAmount: 0, paidAmount,
        paymentMode: fd.get("mode") || "CASH", hasReceipt: false,
        entryTimeMillis: Date.now(), isDeleted: false,
        createdAt: serverTimestamp(), updatedAt: serverTimestamp(),
      });
      closeModal();
      toast("Payment record ho gayi!");
    } catch (err) { toast(err.message, false); }
  };
}

async function openReceiptModal(entryId) {
  showModal(`<div class="modal-head"><h3>Receipt Photo</h3><button class="btn btn-outline btn-sm" data-close-modal>X</button></div><div class="muted">Loading photo...</div>`);
  try {
    const entry = state.entriesRaw.find((e) => e.id === entryId);
    let b64 = entry?.receiptImageBase64 || "";
    if (!b64) {
      const snap = await getDoc(doc(db, "users", state.user.uid, "receipts", entryId));
      b64 = snap.exists() ? (snap.data().imageBase64 || "") : "";
    }
    if (!b64) return showModal(`<div class="modal-head"><h3>Receipt Photo</h3><button class="btn btn-outline btn-sm" data-close-modal>X</button></div><div class="muted">Photo nahi mili.</div>`);
    const src = b64.startsWith("data:") ? b64 : `data:image/jpeg;base64,${b64}`;
    showModal(`
      <div class="modal-head"><h3>Receipt Photo</h3><button class="btn btn-outline btn-sm" data-close-modal>X</button></div>
      <img src="${src}" class="receipt-preview" onclick="window.open(this.src,'_blank')" title="Click to open full size" />`);
  } catch (e) { toast(e.message, false); }
}
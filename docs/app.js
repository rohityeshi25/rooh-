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
  "मिस्त्री / लेबर (Mistri)", "हमाली (Hamali)", "SQM", "जूनियर इंजीनियर (Jr. Engineer)",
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
const YOJANA_LEVELS = ["ZP स्तर", "ग्रा. पं. स्तर", "पं. स. स्तर"];
const WORK_MODES = ["मटेरियल सहित काम दिले", "आपण स्वतः"];
const DEFAULT_FIRM = "Rahul Mahale";

// AUTO UNIT MAPPING PER CATEGORY
const CATEGORY_UNIT_MAP = {
  "रेती (Reti)": { def: "Trip", ph: "e.g. 4", opts: ["Trip", "Brass", "Tractor", "Hyva", "Bag"] },
  "खड़ी (Khadi)": { def: "Trip", ph: "e.g. 3", opts: ["Trip", "Brass", "Tractor", "Hyva", "Ton"] },
  "सीमेंट (Cement)": { def: "Bag", ph: "e.g. 50", opts: ["Bag", "Ton", "Kg"] },
  "लोहा / सरिया (Steel)": { def: "Ton", ph: "e.g. 2", opts: ["Ton", "Kg", "Quintal", "Bundle", "Piece"] },
  "ईंट / वीट (Bricks)": { def: "Nag", ph: "e.g. 5000", opts: ["Nag", "Trip", "Tractor", "Hazar"] },
  "मुरुम (Murum)": { def: "Trip", ph: "e.g. 5", opts: ["Trip", "Brass", "Tractor", "Hyva"] },
  "RMC (Ready-Mix Concrete)": { def: "Brass", ph: "e.g. 4", opts: ["Brass", "Cubic Meter", "Trip"] },
  "वॉटरप्रूफिंग / केमिकल (Waterproofing)": { def: "Litre", ph: "e.g. 20", opts: ["Litre", "Kg", "Bucket", "Bag"] },
  "ठेकेदार (Thekedar)": { def: "Sq.ft", ph: "e.g. 500", opts: ["Sq.ft", "Din", "Bill", "Kam"] },
  "मिस्त्री / लेबर (Mistri)": { def: "Din", ph: "e.g. 5", opts: ["Din", "Hajiri", "Sq.ft"] },
  "हमाली (Hamali)": { def: "Trip", ph: "e.g. 1", opts: ["Trip", "Bag", "Gadi", "Nag", "Ton", "Din", "Kam"] },
  "SQM": { def: "SQM", ph: "e.g. 100", opts: ["SQM", "Sq.ft", "SQM", "Ft", "Nag"] },
  "जूनियर इंजीनियर (Jr. Engineer)": { def: "Visit", ph: "e.g. 1", opts: ["Visit", "Din", "Mahina"] },
  "साइट सुपरवाइज़र (Site Supervisor)": { def: "Din", ph: "e.g. 15", opts: ["Din", "Mahina"] },
  "इंजीनियर / आर्किटेक्ट (Engineer)": { def: "Visit", ph: "e.g. 1", opts: ["Visit", "Map", "Mahina"] },
  "वॉचमैन / गार्ड (Watchman)": { def: "Din", ph: "e.g. 30", opts: ["Din", "Mahina"] },
  "प्लंबर (Plumber)": { def: "Point", ph: "e.g. 10", opts: ["Point", "Din", "Piece", "Ft"] },
  "इलेक्ट्रीशियन (Electrician)": { def: "Point", ph: "e.g. 12", opts: ["Point", "Din", "Piece", "Bundle"] },
  "पेंटर (Painter)": { def: "Litre", ph: "e.g. 20", opts: ["Litre", "Bucket", "Sq.ft", "Din"] },
  "टाइल्स / मार्बल (Tiles & Marble)": { def: "Box", ph: "e.g. 25", opts: ["Box", "Sq.ft", "Nag"] },
  "फैब्रिकेशन / वेल्डिंग (Fabrication)": { def: "Kg", ph: "e.g. 120", opts: ["Kg", "Sq.ft", "Piece", "Ft"] },
  "सेंटरिंग / शटरिंग (Centering)": { def: "Sq.ft", ph: "e.g. 800", opts: ["Sq.ft", "Plate", "Din"] },
  "प्लास्टर / POP (Plaster)": { def: "Sq.ft", ph: "e.g. 600", opts: ["Sq.ft", "Bag", "Din"] },
  "फर्नीचर / कारपेंटर (Carpenter)": { def: "Sq.ft", ph: "e.g. 200", opts: ["Sq.ft", "Piece", "Din"] },
  "JCB / मशीनरी / क्रेन (Machinery)": { def: "Hours", ph: "e.g. 4", opts: ["Hours", "Din", "Trip"] },
  "पेट्रोल / डीज़ल (Fuel)": { def: "Litre", ph: "e.g. 10", opts: ["Litre"] },
  "ट्रांसपोर्ट / भाड़ा (Transport)": { def: "Trip", ph: "e.g. 2", opts: ["Trip", "Fera", "Km"] },
  "बोरिंग / पानी टैंकर (Water)": { def: "Tanker", ph: "e.g. 3", opts: ["Tanker", "Trip", "Ft"] },
  "पगार / साइट खर्च (Pagar / Kharch)": { def: "Din", ph: "e.g. 1", opts: ["Din", "Mahina", "Item"] },
};
const ALL_UNITS = [
  "Bag", "Trip", "Brass", "Ton", "Kg", "Quintal", "Nag", "Hazar",
  "Tractor", "Hyva", "Litre", "Bucket", "Box", "Sq.ft", "SQM", "Ft",
  "Cubic Meter", "Piece", "Bundle", "Plate", "Din", "Hajiri",
  "Hours", "Tanker", "Point", "Visit", "Map", "Mahina", "Fera", "Km", "Bill", "Kam", "Item"
];

function getUnitConfig(cat) {
  return CATEGORY_UNIT_MAP[cat] || { def: "", ph: "e.g. 10", opts: [] };
}

function normalizeUnitName(raw) {
  if (!raw) return "";
  const lower = raw.trim().toLowerCase().replace(/s$/, "");
  const aliases = { bag:"Bag", trip:"Trip", bras:"Brass", brass:"Brass", ton:"Ton", tan:"Ton", tonne:"Ton", kg:"Kg", nag:"Nag", box:"Box", litr:"Litre", litre:"Litre", liter:"Litre", ltr:"Litre", hour:"Hours", hr:"Hours", din:"Din", tanker:"Tanker", sqft:"Sq.ft", "sq.ft":"Sq.ft", sqm:"SQM", ft:"Ft" };
  if (aliases[lower]) return aliases[lower];
  const found = ALL_UNITS.find((u) => u.toLowerCase() === raw.trim().toLowerCase());
  return found || raw.trim();
}

function parseEntryQtyUnit(entry) {
  if (entry && entry.quantity !== undefined && entry.quantity !== null && String(entry.quantity).trim() !== "") {
    return {
      qty: String(entry.quantity).trim(),
      unit: entry.unit || getUnitConfig(entry.category).def,
      note: entry.note || ""
    };
  }
  const detail = (entry?.detail || "").trim();
  const defUnit = getUnitConfig(entry?.category).def;
  if (!detail) return { qty: "", unit: defUnit, note: "" };

  const m = detail.match(/^(\d+(?:\.\d+)?)\s*([a-zA-Z.]+)?(?:\s*[·\-–]\s*(.*)|\s+(.*))?$/);
  if (m) {
    const qty = m[1];
    const maybeUnit = m[2] || "";
    const rest = (m[3] || m[4] || "").trim();
    if (!maybeUnit) return { qty, unit: defUnit, note: rest };
    const norm = normalizeUnitName(maybeUnit);
    if (ALL_UNITS.some((u) => u.toLowerCase() === norm.toLowerCase())) {
      return { qty, unit: norm, note: rest };
    }
    return { qty, unit: defUnit, note: `${maybeUnit}${rest ? " " + rest : ""}`.trim() };
  }
  return { qty: "", unit: defUnit, note: detail };
}

function formatQtyNum(n) {
  const r = Math.round(Number(n || 0) * 100) / 100;
  return Number.isInteger(r) ? r.toLocaleString("en-IN") : r.toLocaleString("en-IN", { maximumFractionDigits: 2 });
}

const state = {
  user: null,
  firmName: localStorage.getItem("sitekhata_firm") || DEFAULT_FIRM,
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
  historyParty: "",
  historyMode: "ALL",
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

function setSync(status) {
  const el = $("sync-pill");
  if (!el) return;
  if (!navigator.onLine || status === "offline") {
    el.className = "sync-pill offline";
    el.textContent = "● Offline";
  } else if (status === "syncing") {
    el.className = "sync-pill syncing";
    el.textContent = "● Syncing...";
  } else {
    el.className = "sync-pill synced";
    el.textContent = "● Synced";
  }
}
window.addEventListener("online", () => setSync("synced"));
window.addEventListener("offline", () => setSync("offline"));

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
$("btn-firm-settings").onclick = openFirmModal;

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
  $("firm-subtitle").textContent = state.firmName;
  setSync("syncing");

  const uid = user.uid;
  state.unsubs.push(
    onSnapshot(doc(db, "users", uid), (snap) => {
      if (snap.exists() && snap.data()?.firmName) {
        state.firmName = snap.data().firmName;
        localStorage.setItem("sitekhata_firm", state.firmName);
        $("firm-subtitle").textContent = state.firmName;
      }
    }),
    onSnapshot(collection(db, "users", uid, "sites"), (snap) => {
      state.sitesRaw = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      if (!state.selectedSiteId || !activeSites().some((s) => s.id === state.selectedSiteId)) {
        state.selectedSiteId = activeSites()[0]?.id || null;
      }
      setSync("synced");
      render();
    }, (e) => { setSync("offline"); toast(e.message, false); }),
    onSnapshot(collection(db, "users", uid, "sub_sites"), (snap) => {
      state.subSitesRaw = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      setSync("synced");
      render();
    }, (e) => { setSync("offline"); toast(e.message, false); }),
    onSnapshot(collection(db, "users", uid, "entries"), (snap) => {
      state.entriesRaw = snap.docs.map((d) => ({ id: d.id, ...d.data() })).sort((a, b) => (b.entryTimeMillis || 0) - (a.entryTimeMillis || 0));
      setSync("synced");
      render();
    }, (e) => { setSync("offline"); toast(e.message, false); })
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

function getAllParties() {
  const map = new Map();
  activeEntries().forEach((e) => {
    const p = (e.party || "").trim();
    if (p && !map.has(p.toLowerCase())) map.set(p.toLowerCase(), p);
  });
  activeSubSites().forEach((ss) => {
    const m = (ss.mistriName || "").trim();
    if (m && !map.has(m.toLowerCase())) map.set(m.toLowerCase(), m);
  });
  return [...map.values()].sort((a, b) => a.localeCompare(b));
}

function getAllUsedCategories() {
  const set = new Set();
  activeEntries().forEach((e) => { if (e.category) set.add(e.category); });
  return [...set].sort((a, b) => a.localeCompare(b));
}

function updatePartyDatalist() {
  const dl = $("party-suggestions");
  if (!dl) return;
  dl.innerHTML = getAllParties().map((p) => `<option value="${esc(p)}"></option>`).join("");
}

function calcTollAmount(ekun, pct) {
  const e = Number(ekun || 0);
  const p = Number(pct || 0);
  return e > 0 && p > 0 ? Math.round((e * p) / 100) : 0;
}

function calcCashOnline(entries) {
  let cash = 0, online = 0;
  entries.forEach((e) => {
    const amt = Number(e.paidAmount || 0);
    if ((e.paymentMode || "CASH").toUpperCase() === "CASH") cash += amt;
    else online += amt;
  });
  return { cash, online };
}

function modeStripHtml(entries) {
  const { cash, online } = calcCashOnline(entries);
  return `
    <div class="mode-strip">
      <div><b>Payment Breakdown:</b> <span class="muted">(${entries.length} entries)</span></div>
      <div class="row" style="gap:18px">
        <span>Cash Diya: <b class="mono">${inr(cash)}</b></span>
        <span>Online (UPI / Bank / Cheque): <b class="mono">${inr(online)}</b></span>
      </div>
    </div>`;
}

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
  updatePartyDatalist();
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
  const subSites = activeSubSites();
  const entries = activeEntries();
  const totalEkun = subSites.reduce((a, ss) => a + Number(ss.ekunAmount || 0), 0);
  const totalPaid = entries.reduce((a, e) => a + Number(e.paidAmount || 0), 0);
  const totalBaaki = totalEkun > 0 ? totalEkun - totalPaid : null;
  const q = state.homeSearch.trim().toLowerCase();

  const filteredSites = sites.filter((s) => !q || (s.name || "").toLowerCase().includes(q) || (s.shortCode || "").toLowerCase().includes(q));

  const partyMap = new Map();
  entries.forEach((e) => {
    const raw = (e.party || "Unknown").trim();
    const k = raw.toLowerCase();
    const cur = partyMap.get(k) || { party: raw, sites: new Set(), count: 0, cash: 0, online: 0, paid: 0 };
    cur.sites.add(e.siteName || "");
    cur.count += 1;
    const amt = Number(e.paidAmount || 0);
    cur.paid += amt;
    if ((e.paymentMode || "CASH").toUpperCase() === "CASH") cur.cash += amt;
    else cur.online += amt;
    partyMap.set(k, cur);
  });
  const parties = [...partyMap.values()].sort((a, b) => b.paid - a.paid);

  root.innerHTML = `
    <div class="page-head">
      <h2>All Sites Dashboard</h2>
      <div class="row">
        <input id="home-search" class="input" style="width:220px" placeholder="Search site..." value="${esc(state.homeSearch)}" />
        <button id="btn-home-pdf" class="btn btn-outline">PDF Report</button>
        <button id="btn-create-site" class="btn btn-primary">+ New Site</button>
      </div>
    </div>
    <div class="grid-3">
      <div class="card">
        <div class="stat-label">Kul Baaki (Sub-Sites Budget)</div>
        <div class="stat-val mono ${totalBaaki === null ? "muted" : (totalBaaki < 0 ? "text-danger" : (totalBaaki > 0 ? "text-warn" : "text-success"))}">
          ${totalBaaki === null ? "-" : (totalBaaki < 0 ? `Over ${inr(Math.abs(totalBaaki))}` : inr(totalBaaki))}
        </div>
      </div>
      <div class="card"><div class="stat-label">Total Ekun Amount (Sub-Sites)</div><div class="stat-val mono">${totalEkun > 0 ? inr(totalEkun) : "-"}</div></div>
      <div class="card"><div class="stat-label">Total Diya (Paid)</div><div class="stat-val mono text-out">${inr(totalPaid)}</div></div>
    </div>
    ${modeStripHtml(entries)}

    <h3 style="margin:0 0 12px">Aapki Sites (${filteredSites.length})</h3>
    <div class="grid-2" style="margin-bottom:24px">
      ${filteredSites.length === 0 ? `<div class="card muted">Koi site nahi hai. "+ New Site" se shuru karein.</div>` : filteredSites.map((s) => {
        const se = entries.filter((e) => e.siteId === s.id);
        const sSubs = activeSubSites(s.id);
        const sEkun = sSubs.reduce((a, ss) => a + Number(ss.ekunAmount || 0), 0);
        const sp = se.reduce((a, e) => a + Number(e.paidAmount || 0), 0);
        const bk = sEkun > 0 ? sEkun - sp : null;
        return `
          <div class="card site-card" data-open-site="${esc(s.id)}">
            <div class="row" style="justify-content:space-between;margin-bottom:8px">
              <div>
                <div style="font-weight:700;font-size:16px">${esc(s.name)}</div>
                <div class="muted">${esc(s.shortCode || s.name)} · ${se.length} entries${sSubs.length ? ` · ${sSubs.length} sub-sites` : ""}</div>
              </div>
              <div class="mono ${bk === null ? "muted" : (bk < 0 ? "text-danger" : (bk > 0 ? "text-warn" : "text-success"))}" style="font-size:16px">
                ${bk === null ? "-" : (bk < 0 ? `Over ${inr(Math.abs(bk))}` : inr(bk))}
              </div>
            </div>
            <div class="row" style="justify-content:space-between">
              <div class="muted">${sEkun > 0 ? `Ekun ${inr(sEkun)} · ` : ""}Diya ${inr(sp)}</div>
              <button class="btn btn-outline btn-sm" data-site-pdf="${esc(s.id)}">Site PDF</button>
            </div>
          </div>`;
      }).join("")}
    </div>

    <h3 style="margin:0 0 12px">Party / Mistri Wise Total Diya (${parties.length})</h3>
    <div class="table-wrap">
      <table>
        <thead><tr><th>Party / Mistri</th><th>Sites</th><th>Entries</th><th>Cash</th><th>Online</th><th>Total Diya</th><th>PDF</th></tr></thead>
        <tbody>
          ${parties.length === 0 ? `<tr><td colspan="7" class="muted">Abhi koi payment entry nahi hai.</td></tr>` : parties.map((p) => `
            <tr>
              <td><b>${esc(p.party)}</b></td>
              <td class="muted">${esc([...p.sites].filter(Boolean).join(", "))}</td>
              <td>${p.count}</td>
              <td class="mono">${inr(p.cash)}</td>
              <td class="mono">${inr(p.online)}</td>
              <td class="mono text-out">${inr(p.paid)}</td>
              <td><button class="btn btn-outline btn-sm" data-party-pdf="${esc(p.party)}">PDF</button></td>
            </tr>`).join("")}
        </tbody>
      </table>
    </div>`;

  $("home-search").oninput = (e) => { state.homeSearch = e.target.value; renderHome(root); };
  $("btn-create-site").onclick = openCreateSiteModal;
  $("btn-home-pdf").onclick = () => openPdfBuilderModal({});
  root.querySelectorAll("[data-site-pdf]").forEach((btn) => {
    btn.onclick = (e) => {
      e.stopPropagation();
      openPdfBuilderModal({ siteId: btn.dataset.sitePdf, subSiteId: "" });
    };
  });
  root.querySelectorAll("[data-open-site]").forEach((el) => {
    el.onclick = () => {
      state.selectedSiteId = el.dataset.openSite;
      state.selectedSubSiteId = null;
      state.view = "ledger";
      document.querySelectorAll(".nav-item").forEach((b) => b.classList.toggle("active", b.dataset.view === "ledger"));
      render();
    };
  });
  root.querySelectorAll("[data-party-pdf]").forEach((el) => {
    el.onclick = () => openPdfBuilderModal({ party: el.dataset.partyPdf });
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
  const selectedSub = subSites.find((ss) => ss.id === state.selectedSubSiteId) || null;
  if (!selectedSub) state.selectedSubSiteId = null;

  const entries = activeEntries().filter((e) => e.siteId === site.id && (!selectedSub || e.subSiteId === selectedSub.id));
  const subEkunSum = subSites.reduce((a, ss) => a + Number(ss.ekunAmount || 0), 0);
  const totalEkun = selectedSub ? Number(selectedSub.ekunAmount || 0) : (subEkunSum > 0 ? subEkunSum : Number(site.ekunAmount || 0));
  const totalPaid = entries.reduce((a, e) => a + Number(e.paidAmount || 0), 0);
  const totalBaaki = totalEkun > 0 ? totalEkun - totalPaid : null;

  const runningMap = new Map();
  if (selectedSub && totalEkun > 0) {
    let rem = totalEkun;
    [...entries].sort((a, b) => (a.entryTimeMillis || 0) - (b.entryTimeMillis || 0)).forEach((e) => {
      rem -= Number(e.paidAmount || 0);
      runningMap.set(e.id, rem);
    });
  }

  const catMap = new Map();
  entries.forEach((e) => {
    const c = catMap.get(e.category) || { name: e.category, paid: 0, count: 0, cash: 0, online: 0, units: {} };
    const amt = Number(e.paidAmount || 0);
    c.paid += amt;
    c.count += 1;
    if ((e.paymentMode || "CASH").toUpperCase() === "CASH") c.cash += amt;
    else c.online += amt;

    const parsed = parseEntryQtyUnit(e);
    const qNum = Number(parsed.qty || 0);
    if (qNum > 0 && parsed.unit) {
      c.units[parsed.unit] = (c.units[parsed.unit] || 0) + qNum;
    }
    catMap.set(e.category, c);
  });
  const cats = [...catMap.values()].sort((a, b) => b.paid - a.paid);

  let subCardHtml = "";
  if (selectedSub) {
    const pct = totalEkun > 0 ? Math.round((totalPaid / totalEkun) * 100) : 0;
    const tollAmt = calcTollAmount(selectedSub.ekunAmount, selectedSub.tollPercent);
    const barClass = pct > 100 ? "over" : (pct >= 80 ? "warn" : "");
    const alertBadge = totalEkun > 0
      ? (pct > 100
          ? `<span class="badge badge-over">Budget Exceeded (+${inr(totalPaid - totalEkun)})</span>`
          : (pct >= 80
              ? `<span class="badge badge-due">Budget Alert (${pct}% Used)</span>`
              : `<span class="badge badge-paid">${pct}% Paid</span>`))
      : `<span class="badge badge-sub">Budget Set Nahi Hai</span>`;

    subCardHtml = `
      <div class="project-card">
        <div class="row" style="justify-content:space-between;margin-bottom:8px">
          <div style="font-weight:700;font-size:15px">${esc(site.name)} — ${esc(selectedSub.name)}</div>
          ${alertBadge}
        </div>
        <div class="project-meta">
          ${selectedSub.yojanaLevel ? `<span>स्तर: <b>${esc(selectedSub.yojanaLevel)}</b></span>` : ""}
          ${selectedSub.yojanaName ? `<span>योजना: <b>${esc(selectedSub.yojanaName)}</b></span>` : ""}
          ${selectedSub.workName ? `<span>काम: <b>${esc(selectedSub.workName)}</b></span>` : ""}
          ${selectedSub.workDetail ? `<span>टक्केवारी / तपशील: <b>${esc(selectedSub.workDetail)}</b></span>` : ""}
          ${Number(selectedSub.tollPercent || 0) > 0 ? `<span>Toll: <b class="mono">${selectedSub.tollPercent}%${tollAmt > 0 ? ` (${inr(tollAmt)})` : ""}</b></span>` : ""}
          ${selectedSub.mistriName ? `<span>मिस्त्री / ठेकेदार: <b>${esc(selectedSub.mistriName)}</b></span>` : ""}
          ${selectedSub.workMode ? `<span>प्रकार: <b>${esc(selectedSub.workMode)}</b></span>` : ""}
        </div>
        ${totalEkun > 0 ? `<div class="progress-bar"><div class="progress-fill ${barClass}" style="width:${Math.min(100, pct)}%"></div></div>` : ""}
      </div>`;
  }

  root.innerHTML = `
    <div class="page-head">
      <div class="row">
        <select id="ledger-site-select" class="select" style="width:240px">
          ${sites.map((s) => `<option value="${esc(s.id)}" ${s.id === site.id ? "selected" : ""}>${esc(s.name)}</option>`).join("")}
        </select>
        <button id="btn-del-site" class="btn btn-danger btn-sm">Delete Site</button>
      </div>
      <div class="row">
        <button id="btn-ledger-pdf" class="btn btn-primary">PDF Report (${esc(selectedSub ? selectedSub.name : `${site.name} - All`)})</button>
      </div>
    </div>

    <div class="chips">
      <button class="chip ${!selectedSub ? "active" : ""}" data-sub="">All</button>
      ${subSites.map((ss) => `
        <button class="chip ${selectedSub?.id === ss.id ? "active" : ""}" data-sub="${esc(ss.id)}">${esc(ss.name)}</button>
      `).join("")}
      <button class="chip" id="btn-add-sub">+ Add Sub-Site</button>
      ${selectedSub ? `
        <button class="btn btn-outline btn-sm" id="btn-edit-sub">Edit Sub-Site</button>
        <button class="btn btn-danger btn-sm" id="btn-del-sub">Delete Sub-Site</button>
      ` : ""}
    </div>

    ${subCardHtml}

    <div class="grid-3">
      <div class="card">
        <div class="stat-label">Kitna Baaki (Pending)</div>
        <div class="stat-val mono ${totalBaaki === null ? "muted" : (totalBaaki < 0 ? "text-danger" : (totalBaaki > 0 ? "text-warn" : "text-success"))}">
          ${totalBaaki === null ? "-" : (totalBaaki < 0 ? `Over ${inr(Math.abs(totalBaaki))}` : inr(totalBaaki))}
        </div>
      </div>
      <div class="card">
        <div class="stat-label">Total Ekun Amount ${selectedSub ? `(${esc(selectedSub.name)})` : "(All Sub-Sites)"}</div>
        <div class="stat-val mono">${totalEkun > 0 ? inr(totalEkun) : "-"}</div>
      </div>
      <div class="card"><div class="stat-label">Kitna Diya (Paid)</div><div class="stat-val mono text-out">${inr(totalPaid)}</div></div>
    </div>
    ${modeStripHtml(entries)}

    <div class="chips">
      <button class="chip ${state.ledgerTab === "entries" ? "active" : ""}" data-ltab="entries">Daily Entries (${entries.length})</button>
      <button class="chip ${state.ledgerTab === "materials" ? "active" : ""}" data-ltab="materials">Materials / Categories (${cats.length})</button>
    </div>

    ${state.ledgerTab === "materials" ? `
      <div class="grid-2">
        ${cats.length === 0 ? `<div class="card muted">Koi material/category entry nahi hai.</div>` : cats.map((c) => {
          const share = totalPaid > 0 ? Math.round((c.paid / totalPaid) * 100) : 0;
          const qtyText = Object.entries(c.units).map(([u, v]) => `${formatQtyNum(v)} ${u}`).join(" · ");
          return `
            <div class="card">
              <div class="row" style="justify-content:space-between">
                <b>${esc(c.name)}</b>
                <span class="mono text-out">${inr(c.paid)}</span>
              </div>
              ${qtyText ? `<div style="margin-top:6px"><span class="badge badge-paid">Total: ${esc(qtyText)}</span></div>` : ""}
              <div class="muted" style="margin-top:6px">${c.count} entries · Cash ${inr(c.cash)} · Online ${inr(c.online)}</div>
              <div class="progress-bar"><div class="progress-fill" style="width:${share}%"></div></div>
              <div class="muted">${share}% of total spend</div>
            </div>`;
        }).join("")}
      </div>
    ` : `
      <div class="table-wrap">
        <table>
          <thead><tr><th>Date</th><th>Category / Party</th><th>Sub-Site</th><th>Mode</th><th>Kitna Diya</th><th>Baaki</th><th>Actions</th></tr></thead>
          <tbody>
            ${entries.length === 0 ? `<tr><td colspan="7" class="muted">Abhi koi entry nahi hai.</td></tr>` : entries.map((e) => {
              const hasPic = e.hasReceipt || (e.receiptImageBase64 && e.receiptImageBase64.length > 0);
              const rb = runningMap.has(e.id) ? runningMap.get(e.id) : null;
              return `
                <tr>
                  <td class="mono">${fmtDate(e.entryTimeMillis)}</td>
                  <td><b>${esc(e.category)}</b><div class="muted">${esc(e.party)}${e.detail ? " · " + esc(e.detail) : ""}</div></td>
                  <td><span class="badge badge-sub">${esc(e.subSiteName || "Main / General")}</span></td>
                  <td>${esc(e.paymentMode || "CASH")}</td>
                  <td class="mono text-out">${inr(e.paidAmount || 0)}</td>
                  <td class="mono ${rb === null ? "muted" : (rb < 0 ? "text-danger" : (rb > 0 ? "text-warn" : "text-success"))}">
                    ${rb === null ? "-" : (rb < 0 ? `Over ${inr(Math.abs(rb))}` : inr(rb))}
                  </td>
                  <td>
                    <div class="row" style="gap:6px">
                      ${hasPic ? `<button class="btn btn-outline btn-sm" data-view-pic="${esc(e.id)}">Photo</button>` : ""}
                      <button class="btn btn-wa btn-sm" data-wa-entry="${esc(e.id)}">WA</button>
                      <button class="btn btn-outline btn-sm" data-edit-entry="${esc(e.id)}">Edit</button>
                      <button class="btn btn-danger btn-sm" data-del-entry="${esc(e.id)}">Delete</button>
                    </div>
                  </td>
                </tr>`;
            }).join("")}
          </tbody>
        </table>
      </div>
    `}
    <div class="ledger-bottom-action">
      <button id="btn-ledger-add" class="btn btn-success btn-lg">+ Add Site Entry</button>
    </div>`;

  $("ledger-site-select").onchange = (e) => { state.selectedSiteId = e.target.value; state.selectedSubSiteId = null; render(); };
  $("btn-ledger-add").onclick = () => openEntryModal();
  $("btn-ledger-pdf").onclick = () => openPdfBuilderModal({ siteId: site.id, subSiteId: selectedSub?.id || "" });
  $("btn-add-sub").onclick = () => openSubSiteModal(site.id, null);
  $("btn-del-site").onclick = () => softDelete("sites", site.id, `Site "${site.name}" ko Recycle Bin mein bhejein?`);
  if ($("btn-edit-sub")) $("btn-edit-sub").onclick = () => openSubSiteModal(site.id, selectedSub);
  if ($("btn-del-sub")) $("btn-del-sub").onclick = () => softDelete("sub_sites", selectedSub.id, `Sub-Site "${selectedSub.name}" ko Recycle Bin mein bhejein?`);

  root.querySelectorAll("[data-sub]").forEach((b) => b.onclick = () => { state.selectedSubSiteId = b.dataset.sub || null; render(); });
  root.querySelectorAll("[data-ltab]").forEach((b) => b.onclick = () => { state.ledgerTab = b.dataset.ltab; render(); });
  root.querySelectorAll("[data-edit-entry]").forEach((b) => b.onclick = () => openEntryModal(state.entriesRaw.find((x) => x.id === b.dataset.editEntry)));
  root.querySelectorAll("[data-del-entry]").forEach((b) => b.onclick = () => softDelete("entries", b.dataset.delEntry, "Is entry ko Recycle Bin mein bhejein?"));
  root.querySelectorAll("[data-view-pic]").forEach((b) => b.onclick = () => openReceiptModal(b.dataset.viewPic));
  root.querySelectorAll("[data-wa-entry]").forEach((b) => b.onclick = () => openWhatsAppSlip(b.dataset.waEntry));
}

// 3. FULL HISTORY, PARTY-WISE PDF & EXCEL CSV
function renderHistory(root) {
  const sites = activeSites();
  const subSites = state.historySiteId ? activeSubSites(state.historySiteId) : [];
  const allParties = getAllParties();

  let list = activeEntries();
  if (state.historySiteId) list = list.filter((e) => e.siteId === state.historySiteId);
  if (state.historySubSiteId) list = list.filter((e) => e.subSiteId === state.historySubSiteId);
  if (state.historyParty) list = list.filter((e) => (e.party || "").trim().toLowerCase() === state.historyParty.toLowerCase());
  if (state.historyMode !== "ALL") list = list.filter((e) => (e.paymentMode || "CASH").toUpperCase() === state.historyMode);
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

  const selectedSub = state.historySubSiteId ? subSites.find((ss) => ss.id === state.historySubSiteId) : null;
  let totalEkun = 0;
  if (!state.historyParty) {
    if (selectedSub) totalEkun = Number(selectedSub.ekunAmount || 0);
    else if (state.historySiteId) totalEkun = subSites.reduce((a, ss) => a + Number(ss.ekunAmount || 0), 0);
    else totalEkun = activeSubSites().reduce((a, ss) => a + Number(ss.ekunAmount || 0), 0);
  }
  const totalPaid = list.reduce((a, e) => a + Number(e.paidAmount || 0), 0);
  const totalBaaki = totalEkun > 0 ? totalEkun - totalPaid : null;

  root.innerHTML = `
    <div class="page-head">
      <h2>Full Hisab History &amp; PDF Report</h2>
      <div class="row">
        <button id="btn-export-csv" class="btn btn-outline">Export Excel (CSV)</button>
        <button id="btn-print-pdf" class="btn btn-success">Custom PDF Builder</button>
      </div>
    </div>
    <div class="card" style="margin-bottom:16px">
      <div class="row">
        <input id="h-search" class="input" style="width:185px" placeholder="Search party, work..." value="${esc(state.historySearch)}" />
        <select id="h-site" class="select" style="width:165px">
          <option value="">All Sites</option>
          ${sites.map((s) => `<option value="${esc(s.id)}" ${state.historySiteId === s.id ? "selected" : ""}>${esc(s.name)}</option>`).join("")}
        </select>
        ${state.historySiteId ? `
          <select id="h-sub" class="select" style="width:160px">
            <option value="">All Sub-Sites</option>
            ${subSites.map((ss) => `<option value="${esc(ss.id)}" ${state.historySubSiteId === ss.id ? "selected" : ""}>${esc(ss.name)}</option>`).join("")}
          </select>` : ""}
        <select id="h-party" class="select" style="width:165px">
          <option value="">All Parties / Mistri</option>
          ${allParties.map((p) => `<option value="${esc(p)}" ${state.historyParty.toLowerCase() === p.toLowerCase() ? "selected" : ""}>${esc(p)}</option>`).join("")}
        </select>
        <select id="h-mode" class="select" style="width:125px">
          <option value="ALL" ${state.historyMode === "ALL" ? "selected" : ""}>All Modes</option>
          ${["CASH","UPI","BANK","CHEQUE"].map((m) => `<option value="${m}" ${state.historyMode === m ? "selected" : ""}>${m}</option>`).join("")}
        </select>
        <input id="h-from" type="date" class="input" style="width:142px" value="${esc(state.historyFrom)}" />
        <input id="h-to" type="date" class="input" style="width:142px" value="${esc(state.historyTo)}" />
      </div>
    </div>

    <div class="grid-3">
      <div class="card"><div class="stat-label">${state.historyParty ? "Party Statement" : "Total Ekun Amount"}</div><div class="stat-val mono">${totalEkun > 0 ? inr(totalEkun) : (state.historyParty ? esc(state.historyParty) : "-")}</div></div>
      <div class="card"><div class="stat-label">Filtered Diya (Paid)</div><div class="stat-val mono text-out">${inr(totalPaid)}</div></div>
      <div class="card">
        <div class="stat-label">Filtered Baaki</div>
        <div class="stat-val mono ${totalBaaki === null ? "muted" : (totalBaaki < 0 ? "text-danger" : (totalBaaki > 0 ? "text-warn" : "text-success"))}">
          ${totalBaaki === null ? "-" : (totalBaaki < 0 ? `Over ${inr(Math.abs(totalBaaki))}` : inr(totalBaaki))}
        </div>
      </div>
    </div>
    ${modeStripHtml(list)}

    <div class="table-wrap">
      <table>
        <thead><tr><th>Date</th><th>Site / Sub-Site</th><th>Category &amp; Party</th><th>Mode</th><th>Kitna Diya</th><th>Actions</th></tr></thead>
        <tbody>
          ${list.length === 0 ? `<tr><td colspan="6" class="muted">Koi entry nahi mili.</td></tr>` : list.map((e) => `
            <tr>
              <td class="mono">${fmtDate(e.entryTimeMillis)}</td>
              <td><b>${esc(e.siteName)}</b><div class="muted">${esc(e.subSiteName || "Main / General")}</div></td>
              <td><b>${esc(e.category)}</b><div class="muted">${esc(e.party)}${e.detail ? " · " + esc(e.detail) : ""}</div></td>
              <td>${esc(e.paymentMode || "CASH")}</td>
              <td class="mono text-out">${inr(e.paidAmount || 0)}</td>
              <td>
                <div class="row" style="gap:6px">
                  ${(e.hasReceipt || e.receiptImageBase64) ? `<button class="btn btn-outline btn-sm" data-view-pic="${esc(e.id)}">Photo</button>` : ""}
                  <button class="btn btn-wa btn-sm" data-wa-entry="${esc(e.id)}">WA</button>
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
  $("h-party").onchange = (e) => { state.historyParty = e.target.value; renderHistory(root); };
  $("h-mode").onchange = (e) => { state.historyMode = e.target.value; renderHistory(root); };
  $("h-from").onchange = (e) => { state.historyFrom = e.target.value; renderHistory(root); };
  $("h-to").onchange = (e) => { state.historyTo = e.target.value; renderHistory(root); };
  $("btn-print-pdf").onclick = () => openPdfBuilderModal({
    siteId: state.historySiteId,
    subSiteId: state.historySubSiteId,
    party: state.historyParty,
    mode: state.historyMode,
    from: state.historyFrom,
    to: state.historyTo,
    search: state.historySearch,
  });
  $("btn-export-csv").onclick = () => exportCsv(list, state.historyParty || (state.historySubSiteId ? "SubSite" : (state.historySiteId ? "Site" : "All")));
  root.querySelectorAll("[data-edit-entry]").forEach((b) => b.onclick = () => openEntryModal(state.entriesRaw.find((x) => x.id === b.dataset.editEntry)));
  root.querySelectorAll("[data-del-entry]").forEach((b) => b.onclick = () => softDelete("entries", b.dataset.delEntry, "Is entry ko Recycle Bin mein bhejein?"));
  root.querySelectorAll("[data-view-pic]").forEach((b) => b.onclick = () => openReceiptModal(b.dataset.viewPic));
  root.querySelectorAll("[data-wa-entry]").forEach((b) => b.onclick = () => openWhatsAppSlip(b.dataset.waEntry));
}

function exportCsv(entries, tag = "All") {
  if (!entries.length) return toast("Export karne ke liye koi entry nahi hai.", false);
  const sorted = [...entries].sort((a, b) => (a.entryTimeMillis || 0) - (b.entryTimeMillis || 0));
  const q = (v) => `"${String(v ?? "").replace(/"/g, '""')}"`;
  const rows = [
    ["Date", "Site", "Sub-Site", "Category", "Party", "Quantity", "Unit", "Detail", "Payment Mode", "Kitna Diya (INR)"],
    ...sorted.map((e) => {
      const p = parseEntryQtyUnit(e);
      return [
        fmtDate(e.entryTimeMillis), e.siteName || "", e.subSiteName || "Main / General",
        e.category || "", e.party || "", p.qty || "", p.qty ? p.unit : "", e.detail || "", e.paymentMode || "CASH", Number(e.paidAmount || 0)
      ];
    })
  ];
  const csv = "\uFEFF" + rows.map((r) => r.map(q).join(",")).join("\r\n");
  const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = `SiteKhata_${String(tag).replace(/[^a-zA-Z0-9_-]/g, "_")}_${toDateInput(Date.now())}.csv`;
  a.click();
  URL.revokeObjectURL(a.href);
  toast("Excel (CSV) file download ho gayi!");
}

// SMART CUSTOMIZABLE PDF BUILDER MODAL (WITH INLINE MARATHI PROJECT HEADER EDITOR)
function filterEntriesForPdf(cfg) {
  let list = activeEntries();
  if (cfg.siteId) list = list.filter((e) => e.siteId === cfg.siteId);
  if (cfg.subSiteId) list = list.filter((e) => e.subSiteId === cfg.subSiteId);
  if (cfg.party) list = list.filter((e) => (e.party || "").trim().toLowerCase() === cfg.party.toLowerCase());
  if (cfg.category) list = list.filter((e) => (e.category || "") === cfg.category);
  if (cfg.mode && cfg.mode !== "ALL") list = list.filter((e) => (e.paymentMode || "CASH").toUpperCase() === cfg.mode);
  if (cfg.from) {
    const f = new Date(cfg.from + "T00:00:00").getTime();
    list = list.filter((e) => (e.entryTimeMillis || 0) >= f);
  }
  if (cfg.to) {
    const t = new Date(cfg.to + "T23:59:59").getTime();
    list = list.filter((e) => (e.entryTimeMillis || 0) <= t);
  }
  const q = (cfg.search || "").trim().toLowerCase();
  if (q) list = list.filter((e) => `${e.party} ${e.category} ${e.detail} ${e.siteName} ${e.subSiteName || ""}`.toLowerCase().includes(q));
  return list.sort((a, b) => (a.entryTimeMillis || 0) - (b.entryTimeMillis || 0));
}

function buildDefaultHeadline(cfg) {
  const siteObj = cfg.siteId ? activeSites().find((s) => s.id === cfg.siteId) : null;
  const subObj = cfg.subSiteId ? activeSubSites(cfg.siteId).find((ss) => ss.id === cfg.subSiteId) : null;
  if (siteObj && subObj) return `${siteObj.name} — ${subObj.name}`;
  if (siteObj && cfg.party) return `${siteObj.name} — ${cfg.party}`;
  if (siteObj) return `${siteObj.name}`;
  if (cfg.party) return `${cfg.party} — Hisab Statement`;
  return `${state.firmName} — All Sites Hisab`;
}

function loadProjectMetaForCfg(cfg) {
  const siteObj = cfg.siteId ? activeSites().find((s) => s.id === cfg.siteId) : null;
  const subObj = cfg.subSiteId ? activeSubSites(cfg.siteId).find((ss) => ss.id === cfg.subSiteId) : null;
  const src = subObj || siteObj || {};
  const subEkunSum = (!subObj && siteObj) ? activeSubSites(siteObj.id).reduce((a, ss) => a + Number(ss.ekunAmount || 0), 0) : 0;
  const defaultGaav = subObj ? `${siteObj ? siteObj.name + " - " : ""}${subObj.name}` : (siteObj ? siteObj.name : "");
  return {
    gaavSite: src.gaavSite || defaultGaav,
    yojanaName: src.yojanaName || "",
    yojanaLevel: src.yojanaLevel || "",
    workName: src.workName || "",
    workDetail: src.workDetail || "",
    tollPercent: src.tollPercent ? String(src.tollPercent) : "",
    estimatedCost: src.estimatedCost ? String(src.estimatedCost) : "",
    ekunAmount: Number(src.ekunAmount || subEkunSum || 0) > 0 ? String(Number(src.ekunAmount || subEkunSum)) : "",
    mistriName: src.mistriName || "",
    workMode: src.workMode || "",
  };
}

function openPdfBuilderModal(preset = {}) {
  const sites = activeSites();
  const parties = getAllParties();
  const categories = getAllUsedCategories();

  const cfg = {
    siteId: preset.siteId || "",
    subSiteId: preset.subSiteId || "",
    party: preset.party || "",
    category: preset.category || "",
    mode: preset.mode || "ALL",
    from: preset.from || "",
    to: preset.to || "",
    search: preset.search || "",
    headline: "",
    showMarathiBox: true,
    showSubStrip: true,
    showSummary: true,
    showCashOnline: true,
    showSubSiteCol: true,
    showModeCol: true,
    showRunningBaaki: true,
    meta: {}
  };
  cfg.headline = buildDefaultHeadline(cfg);
  cfg.meta = loadProjectMetaForCfg(cfg);
  let headlineTouched = false;

  const currentSiteObj = cfg.siteId ? sites.find((s) => s.id === cfg.siteId) : null;

  showModal(`
    <div class="modal-head">
      <h3>PDF Report Options</h3>
      <button class="btn btn-outline btn-sm" data-close-modal>X</button>
    </div>
    <div class="form-grid">
      <div class="chips" style="margin-bottom:0">
        ${currentSiteObj ? `<button type="button" class="chip" id="p-quick-fullsite">Puri Site: ${esc(currentSiteObj.name)} (All)</button>` : ""}
        <button type="button" class="chip" id="p-quick-allsites">All Sites (Sabhi)</button>
        <button type="button" class="chip" id="p-quick-reset">Reset All</button>
      </div>

      <div>
        <label class="lbl">PDF Headline (Upar bada naam — e.g. Boradi / New Boradi / Shemalya)</label>
        <input id="p-headline" class="input" value="${esc(cfg.headline)}" />
      </div>

      <div class="form-row-2">
        <div>
          <label class="lbl">Site</label>
          <select id="p-site" class="select">
            <option value="">All Sites</option>
            ${sites.map((s) => `<option value="${esc(s.id)}" ${cfg.siteId === s.id ? "selected" : ""}>${esc(s.name)}</option>`).join("")}
          </select>
        </div>
        <div>
          <label class="lbl">Sub-Site</label>
          <select id="p-sub" class="select"></select>
        </div>
      </div>

      <!-- INLINE MARATHI PROJECT HEADER EDITOR (MATCHES HANDWRITTEN PAPER) -->
      <details class="pdf-header-editor" open>
        <summary>PDF Marathi Project Box Details (Auto-Save hoga)</summary>
        <div class="form-row-2">
          <div><label class="lbl">गाव - Site</label><input id="pm-gaav" class="input" placeholder="उदा. शेमल्या / बोराडी" /></div>
          <div><label class="lbl">ESTIMATED COST :- (Upar Right Corner)</label><input id="pm-estimated" class="input mono" placeholder="उदा. 200000" /></div>
        </div>
        <div class="form-row-2">
          <div><label class="lbl">मिस्त्री / ठेकेदार नाव</label><input id="pm-mistri" list="party-suggestions" class="input" placeholder="मिस्त्री / ठेकेदार नाव" /></div>
          <div><label class="lbl">एकूण अमाऊंट (₹) (ठेकेदार / मिस्त्री के आगे)</label><input id="pm-ekun" type="number" min="0" class="input mono" placeholder="उदा. 130000" /></div>
        </div>
        <div class="form-row-2">
          <div>
            <label class="lbl">राज्यशासन - योजना स्तर</label>
            <select id="pm-level" class="select">
              <option value="">-- स्तर निवडा --</option>
              ${YOJANA_LEVELS.map((l) => `<option value="${esc(l)}">${esc(l)}</option>`).join("")}
            </select>
          </div>
          <div><label class="lbl">योजना नाव</label><input id="pm-yojana" class="input" placeholder="उदा. राज्यशासन योजना" /></div>
        </div>
        <div class="form-row-2">
          <div><label class="lbl">कामाचे नाव (Headline ke niche)</label><input id="pm-work" class="input" placeholder="उदा. अंगणवाडी बांधकाम" /></div>
          <div><label class="lbl">काम - टक्केवारी / तपशील</label><input id="pm-detail" class="input" placeholder="उदा. 50% / स्लॅब" /></div>
        </div>
        <div class="form-row-2">
          <div><label class="lbl">Toll (%)</label><input id="pm-toll" type="number" step="0.01" min="0" max="100" class="input mono" placeholder="उदा. 5" /></div>
          <div></div>
        </div>
        <div>
          <label class="lbl">काम - ठेकादारी दिली (मटेरियल सहित | आपण स्वतः)</label>
          <div class="radio-pills">
            <label class="radio-pill"><input type="radio" name="pm-mode" value="${esc(WORK_MODES[0])}" /> मटेरियल सहित</label>
            <label class="radio-pill"><input type="radio" name="pm-mode" value="${esc(WORK_MODES[1])}" /> आपण स्वतः</label>
          </div>
        </div>
      </details>

      <div class="form-row-2">
        <div>
          <label class="lbl">Party / Mistri</label>
          <select id="p-party" class="select">
            <option value="">All Parties</option>
            ${parties.map((p) => `<option value="${esc(p)}" ${cfg.party.toLowerCase() === p.toLowerCase() ? "selected" : ""}>${esc(p)}</option>`).join("")}
          </select>
        </div>
        <div>
          <label class="lbl">Category / Work</label>
          <select id="p-cat" class="select">
            <option value="">All Categories</option>
            ${categories.map((c) => `<option value="${esc(c)}" ${cfg.category === c ? "selected" : ""}>${esc(c)}</option>`).join("")}
          </select>
        </div>
      </div>

      <div class="form-row-2">
        <div>
          <label class="lbl">Payment Mode</label>
          <select id="p-mode" class="select">
            <option value="ALL" ${cfg.mode === "ALL" ? "selected" : ""}>All Modes (Cash + Online)</option>
            ${["CASH","UPI","BANK","CHEQUE"].map((m) => `<option value="${m}" ${cfg.mode === m ? "selected" : ""}>${m}</option>`).join("")}
          </select>
        </div>
        <div>
          <label class="lbl">Quick Date</label>
          <div class="date-quick-row">
            <button type="button" class="btn btn-outline btn-sm" data-pdate="all">All</button>
            <button type="button" class="btn btn-outline btn-sm" data-pdate="today">Aaj</button>
            <button type="button" class="btn btn-outline btn-sm" data-pdate="7d">7 Days</button>
            <button type="button" class="btn btn-outline btn-sm" data-pdate="month">Month</button>
          </div>
        </div>
      </div>

      <div class="form-row-2">
        <div><label class="lbl">From Date (Optional)</label><input id="p-from" type="date" class="input" value="${esc(cfg.from)}" /></div>
        <div><label class="lbl">To Date (Optional)</label><input id="p-to" type="date" class="input" value="${esc(cfg.to)}" /></div>
      </div>

      <div>
        <label class="lbl">PDF Mein Kya-Kya Dikhana Hai (Tick / Untick Karein)</label>
        <div class="pdf-check-grid">
          <label class="pdf-check"><input type="checkbox" id="pc-marathi" checked /> Marathi Project Box (गाव/योजना/Toll)</label>
          <label class="pdf-check"><input type="checkbox" id="pc-summary" checked /> Summary Cards (List ke Niche)</label>
          <label class="pdf-check"><input type="checkbox" id="pc-cash" checked /> Cash vs Online Line</label>
          <label class="pdf-check"><input type="checkbox" id="pc-subcol" checked /> Sub-Site Column</label>
          <label class="pdf-check"><input type="checkbox" id="pc-modecol" checked /> Payment Mode Column</label>
          <label class="pdf-check"><input type="checkbox" id="pc-baakicol" checked /> Running Baaki Column</label>
        </div>
      </div>

      <div id="p-live-preview" class="pdf-preview-bar"></div>

      <div class="row" style="justify-content:space-between">
        <button type="button" id="p-btn-csv" class="btn btn-outline">Download Excel (CSV)</button>
        <button type="button" id="p-btn-print" class="btn btn-success btn-lg">Print / Save A4 PDF</button>
      </div>
    </div>`);

  function syncMetaInputsFromCfg() {
    cfg.meta = loadProjectMetaForCfg(cfg);
    $("pm-gaav").value = cfg.meta.gaavSite;
    $("pm-estimated").value = cfg.meta.estimatedCost || "";
    $("pm-ekun").value = cfg.meta.ekunAmount;
    $("pm-level").value = cfg.meta.yojanaLevel;
    $("pm-yojana").value = cfg.meta.yojanaName;
    $("pm-work").value = cfg.meta.workName;
    $("pm-detail").value = cfg.meta.workDetail;
    $("pm-toll").value = cfg.meta.tollPercent;
    $("pm-mistri").value = cfg.meta.mistriName;
    document.querySelectorAll('input[name="pm-mode"]').forEach((r) => { r.checked = (r.value === cfg.meta.workMode); });
  }

  function readMetaFromInputs() {
    const checkedMode = document.querySelector('input[name="pm-mode"]:checked');
    cfg.meta = {
      gaavSite: $("pm-gaav").value.trim(),
      estimatedCost: $("pm-estimated").value.trim(),
      ekunAmount: $("pm-ekun").value.trim(),
      yojanaLevel: $("pm-level").value.trim(),
      yojanaName: $("pm-yojana").value.trim(),
      workName: $("pm-work").value.trim(),
      workDetail: $("pm-detail").value.trim(),
      tollPercent: $("pm-toll").value.trim(),
      mistriName: $("pm-mistri").value.trim(),
      workMode: checkedMode ? checkedMode.value : "",
    };
  }

  function fillPdfSubs() {
    const subs = cfg.siteId ? activeSubSites(cfg.siteId) : [];
    const sel = $("p-sub");
    if (!cfg.siteId) {
      sel.innerHTML = `<option value="">All Sub-Sites</option>`;
      sel.disabled = true;
      cfg.subSiteId = "";
    } else {
      sel.disabled = false;
      sel.innerHTML = `<option value="">All Sub-Sites (Puri Site)</option>` + subs.map((ss) => `<option value="${esc(ss.id)}" ${cfg.subSiteId === ss.id ? "selected" : ""}>${esc(ss.name)}</option>`).join("");
    }
  }

  function refreshPreview() {
    if (!headlineTouched) {
      cfg.headline = buildDefaultHeadline(cfg);
      $("p-headline").value = cfg.headline;
    }
    const list = filterEntriesForPdf(cfg);
    const totalPaid = list.reduce((a, e) => a + Number(e.paidAmount || 0), 0);
    const { cash, online } = calcCashOnline(list);
    $("p-live-preview").innerHTML = `
      <div><b>${list.length} entries</b> ready for PDF</div>
      <div>Diya: <b class="mono text-out">${inr(totalPaid)}</b> <span class="muted">(Cash ${inr(cash)} · Online ${inr(online)})</span></div>`;
    $("p-btn-print").disabled = list.length === 0;
    $("p-btn-csv").disabled = list.length === 0;
  }

  fillPdfSubs();
  syncMetaInputsFromCfg();
  refreshPreview();

  $("p-headline").oninput = (e) => { headlineTouched = true; cfg.headline = e.target.value; };
  $("p-site").onchange = (e) => { cfg.siteId = e.target.value; cfg.subSiteId = ""; headlineTouched = false; fillPdfSubs(); syncMetaInputsFromCfg(); refreshPreview(); };
  $("p-sub").onchange = (e) => { cfg.subSiteId = e.target.value; headlineTouched = false; syncMetaInputsFromCfg(); refreshPreview(); };
  $("p-party").onchange = (e) => { cfg.party = e.target.value; headlineTouched = false; refreshPreview(); };
  $("p-cat").onchange = (e) => { cfg.category = e.target.value; refreshPreview(); };
  $("p-mode").onchange = (e) => { cfg.mode = e.target.value; refreshPreview(); };
  $("p-from").onchange = (e) => { cfg.from = e.target.value; refreshPreview(); };
  $("p-to").onchange = (e) => { cfg.to = e.target.value; refreshPreview(); };

  $("pc-marathi").onchange = (e) => { cfg.showMarathiBox = e.target.checked; };
  $("pc-summary").onchange = (e) => { cfg.showSummary = e.target.checked; };
  $("pc-cash").onchange = (e) => { cfg.showCashOnline = e.target.checked; };
  $("pc-subcol").onchange = (e) => { cfg.showSubSiteCol = e.target.checked; };
  $("pc-modecol").onchange = (e) => { cfg.showModeCol = e.target.checked; };
  $("pc-baakicol").onchange = (e) => { cfg.showRunningBaaki = e.target.checked; };

  if ($("p-quick-fullsite")) {
    $("p-quick-fullsite").onclick = () => {
      cfg.siteId = currentSiteObj.id;
      cfg.subSiteId = ""; cfg.party = ""; cfg.category = "";
      cfg.mode = "ALL"; cfg.from = ""; cfg.to = "";
      headlineTouched = false;
      $("p-site").value = cfg.siteId; $("p-party").value = ""; $("p-cat").value = "";
      $("p-mode").value = "ALL"; $("p-from").value = ""; $("p-to").value = "";
      fillPdfSubs(); syncMetaInputsFromCfg(); refreshPreview();
    };
  }
  $("p-quick-allsites").onclick = () => {
    cfg.siteId = ""; cfg.subSiteId = ""; headlineTouched = false;
    $("p-site").value = ""; fillPdfSubs(); syncMetaInputsFromCfg(); refreshPreview();
  };
  $("p-quick-reset").onclick = () => {
    cfg.siteId = ""; cfg.subSiteId = ""; cfg.party = ""; cfg.category = "";
    cfg.mode = "ALL"; cfg.from = ""; cfg.to = ""; cfg.search = "";
    headlineTouched = false;
    $("p-site").value = ""; $("p-party").value = ""; $("p-cat").value = "";
    $("p-mode").value = "ALL"; $("p-from").value = ""; $("p-to").value = "";
    fillPdfSubs(); syncMetaInputsFromCfg(); refreshPreview();
  };

  document.querySelectorAll("[data-pdate]").forEach((btn) => {
    btn.onclick = () => {
      const k = btn.dataset.pdate;
      const now = new Date();
      if (k === "all") { cfg.from = ""; cfg.to = ""; }
      else if (k === "today") { cfg.from = toDateInput(now); cfg.to = toDateInput(now); }
      else if (k === "7d") { cfg.from = toDateInput(Date.now() - 6 * 86400000); cfg.to = toDateInput(now); }
      else if (k === "month") {
        const first = new Date(now.getFullYear(), now.getMonth(), 1);
        cfg.from = toDateInput(first); cfg.to = toDateInput(now);
      }
      $("p-from").value = cfg.from;
      $("p-to").value = cfg.to;
      refreshPreview();
    };
  });

  $("p-btn-csv").onclick = () => {
    const list = filterEntriesForPdf(cfg);
    exportCsv(list, cfg.headline || "Report");
  };

  $("p-btn-print").onclick = async () => {
    cfg.headline = $("p-headline").value.trim() || buildDefaultHeadline(cfg);
    readMetaFromInputs();

    // Auto-save Marathi project box details to active Sub-Site (or Site) in Firestore
    if (state.user && (cfg.subSiteId || cfg.siteId)) {
      const targetCol = cfg.subSiteId ? "sub_sites" : "sites";
      const targetId = cfg.subSiteId || cfg.siteId;
      const savePayload = {
        gaavSite: cfg.meta.gaavSite,
        estimatedCost: cfg.meta.estimatedCost,
        yojanaName: cfg.meta.yojanaName,
        yojanaLevel: cfg.meta.yojanaLevel,
        workName: cfg.meta.workName,
        workDetail: cfg.meta.workDetail,
        tollPercent: Math.max(0, Number(cfg.meta.tollPercent || 0)),
        mistriName: cfg.meta.mistriName,
        workMode: cfg.meta.workMode,
        updatedAt: serverTimestamp(),
      };
      if (cfg.subSiteId || Number(cfg.meta.ekunAmount || 0) > 0) {
        savePayload.ekunAmount = Math.max(0, Math.round(Number(cfg.meta.ekunAmount || 0)));
      }
      setDoc(doc(db, "users", state.user.uid, targetCol, targetId), savePayload, { merge: true }).catch(() => {});
    }

    closeModal();
    printPdfWithConfig(cfg);
  };
}

// EXACT HANDWRITTEN MARATHI HEADER + CLEAN A4 PDF (NO BROWSER URL/SITEKHATA TITLE, NO BOTTOM TOTALS)
function printPdfWithConfig(cfg) {
  const sorted = filterEntriesForPdf(cfg);
  if (!sorted.length) return toast("Print karne ke liye koi entry nahi hai.", false);

  const siteObj = cfg.siteId ? activeSites().find((s) => s.id === cfg.siteId) : null;
  const siteSubs = siteObj ? activeSubSites(siteObj.id) : [];
  const selectedSub = cfg.subSiteId ? siteSubs.find((ss) => ss.id === cfg.subSiteId) : null;
  const meta = cfg.meta || loadProjectMetaForCfg(cfg);

  const metaEkun = Number(meta.ekunAmount || 0);
  let totalEkun = metaEkun;
  if (!totalEkun && !cfg.party && !cfg.category) {
    if (selectedSub) totalEkun = Number(selectedSub.ekunAmount || 0);
    else if (siteObj) totalEkun = siteSubs.reduce((a, ss) => a + Number(ss.ekunAmount || 0), 0);
    else totalEkun = activeSubSites().reduce((a, ss) => a + Number(ss.ekunAmount || 0), 0);
  }
  const totalPaid = sorted.reduce((a, e) => a + Number(e.paidAmount || 0), 0);
  const totalBaaki = totalEkun > 0 ? totalEkun - totalPaid : null;
  const { cash, online } = calcCashOnline(sorted);

  const period = cfg.from || cfg.to ? `${cfg.from || "Start"} to ${cfg.to || "Today"}` : "All Dates";
  const filterTags = [
    `Period: ${period}`,
    cfg.party ? `Party: ${cfg.party}` : "",
    cfg.category ? `Category: ${cfg.category}` : "",
    cfg.mode !== "ALL" ? `Mode: ${cfg.mode}` : ""
  ].filter(Boolean).join(" | ");

  // 1. EXACT MARATHI HANDWRITTEN BOX (ALWAYS RENDERED WHEN ENABLED)
  let marathiBoxHtml = "";
  if (cfg.showMarathiBox) {
    const tollPct = Number(meta.tollPercent || 0);
    const tollAmt = calcTollAmount(totalEkun, tollPct);
    const tollStr = tollPct > 0 ? `${tollPct}%${tollAmt > 0 ? ` (${inr(tollAmt)})` : ""}` : "__________";
    const m1 = meta.workMode === WORK_MODES[0];
    const m2 = meta.workMode === WORK_MODES[1];
    const gaavDisplay = meta.gaavSite || (selectedSub ? selectedSub.name : (siteObj ? siteObj.name : "__________"));
    const workDisplay = meta.workName || "कामाचे नाव : __________";
    const ekunDisplay = totalEkun > 0 ? inr(totalEkun) : "__________";
    const estRaw = String(meta.estimatedCost || "").trim();
    const estDisplay = !estRaw ? "__________" : (/^\d+(\.\d+)?$/.test(estRaw) ? inr(Number(estRaw)) : estRaw);

    marathiBoxHtml = `
      <div class="pdf-marathi-box">
        <div class="pdf-m-top">
          <div>
            <div><b>गाव - Site =</b> ${esc(gaavDisplay)}</div>
            <div style="margin-top:5px"><b>राज्यशासन - योजना -</b> ${esc(meta.yojanaName || "")}</div>
            <div class="pdf-m-levels">
              ${YOJANA_LEVELS.map((lvl) => {
                const isSel = meta.yojanaLevel === lvl;
                return `<div class="pdf-m-lvl ${isSel ? "active" : ""}">${isSel ? "☑" : "☐"} ${esc(lvl)}</div>`;
              }).join("")}
            </div>
          </div>
          <div class="pdf-m-center">
            <div class="pdf-m-work">${esc(workDisplay)}</div>
            <div><b>काम - टक्केवारी =</b> ${esc(meta.workDetail || "__________")}</div>
            <div><b>Toll =</b> <span class="mono">${esc(tollStr)}</span></div>
          </div>
          <div class="pdf-m-right">
            <div style="font-size:12px;font-weight:800;color:#0f2537;letter-spacing:0.3px">ESTIMATED COST :-</div>
            <div class="pdf-m-ekun-val mono">${esc(estDisplay)}</div>
          </div>
        </div>
        <div class="pdf-m-bot">
          <div class="pdf-m-bot-left">
            <div><b>मिस्त्री / ठेकेदार नाव =</b> ${esc(meta.mistriName || "______________")}</div>
            <div class="pdf-m-total-inline"><b>एकूण अमाऊंट =</b> <span class="mono">${esc(ekunDisplay)}</span></div>
          </div>
          <div class="pdf-m-contract">
            <div><b>काम - ठेकादारी दिली</b></div>
            <div class="pdf-m-mode-row">
              <span class="pdf-m-opt ${m1 ? "active" : ""}">${m1 ? "☑ " : ""}मटेरियल सहित</span>
              <span class="pdf-m-sep">|</span>
              <span class="pdf-m-opt ${m2 ? "active" : ""}">${m2 ? "☑ " : ""}आपण स्वतः</span>
            </div>
          </div>
        </div>
      </div>`;
  }

  // Optional Sub-Site breakdown strip when printing a Full Site with multiple sub-sites
  let subStripHtml = "";
  if (cfg.showSubStrip && siteObj && !selectedSub && siteSubs.length > 0 && !cfg.party) {
    subStripHtml = `
      <div class="pdf-sub-strip">
        <div><b>${esc(siteObj.name)} — Sub-Sites (${siteSubs.length}):</b></div>
        <div class="pdf-sub-grid">
          ${siteSubs.map((ss) => {
            const ssPaid = sorted.filter((e) => e.subSiteId === ss.id).reduce((a, e) => a + Number(e.paidAmount || 0), 0);
            const ssEkun = Number(ss.ekunAmount || 0);
            const ssBk = ssEkun > 0 ? ssEkun - ssPaid : null;
            return `
              <div class="pdf-sub-item">
                <div style="font-weight:700">${esc(ss.name)}${ss.workName ? ` · ${esc(ss.workName)}` : ""}</div>
                <div class="mono" style="margin-top:2px">
                  ${ssEkun > 0 ? `Ekun ${inr(ssEkun)} | ` : ""}Diya ${inr(ssPaid)}${ssBk !== null ? ` | Baaki ${ssBk < 0 ? `Over ${inr(Math.abs(ssBk))}` : inr(ssBk)}` : ""}
                </div>
              </div>`;
          }).join("")}
        </div>
      </div>`;
  }

  const showRunning = Boolean(cfg.showRunningBaaki && totalEkun > 0 && !cfg.party && !cfg.category);
  let rem = totalEkun;

  $("print-area").innerHTML = `
    <table class="pdf-sheet-wrap">
      <thead><tr><td class="pdf-spacer"></td></tr></thead>
      <tbody>
        <tr>
          <td class="pdf-sheet-body">
            <div class="pdf-banner">
              <div>
                <div style="font-size:21px;font-weight:800;letter-spacing:0.3px">${esc(cfg.headline)}</div>
                <div style="font-size:11px;opacity:0.9;margin-top:3px">${esc(filterTags)}</div>
              </div>
              <div style="text-align:right;font-size:11px">
                <div style="font-weight:700;font-size:13.5px">${esc(state.firmName)}</div>
                <div style="opacity:0.85">${fmtDateTime(Date.now())}</div>
              </div>
            </div>

            ${marathiBoxHtml}
            ${subStripHtml}

            <table class="pdf-data-table">
              <thead>
                <tr>
                  <th>#</th>
                  <th>Date</th>
                  ${cfg.showSubSiteCol ? `<th>${siteObj ? "Sub-Site" : "Site / Sub-Site"}</th>` : ""}
                  <th>Party &amp; Detail</th>
                  <th>Work / Category</th>
                  ${cfg.showModeCol ? "<th>Mode</th>" : ""}
                  <th>Kitna Diya</th>
                  ${showRunning ? "<th>Baaki</th>" : ""}
                </tr>
              </thead>
              <tbody>
                ${sorted.map((e, i) => {
                  if (showRunning) rem -= Number(e.paidAmount || 0);
                  return `
                    <tr>
                      <td>${i + 1}</td>
                      <td class="mono">${fmtDate(e.entryTimeMillis)}</td>
                      ${cfg.showSubSiteCol ? `<td>${siteObj ? esc(e.subSiteName || "Main / General") : `${esc(e.siteName)}${e.subSiteName ? " / " + esc(e.subSiteName) : ""}`}</td>` : ""}
                      <td><b>${esc(e.party)}</b>${e.detail ? " — " + esc(e.detail) : ""}</td>
                      <td>${esc(e.category)}</td>
                      ${cfg.showModeCol ? `<td>${esc(e.paymentMode || "CASH")}</td>` : ""}
                      <td class="mono">${inr(e.paidAmount || 0)}</td>
                      ${showRunning ? `<td class="mono">${rem < 0 ? `Over ${inr(Math.abs(rem))}` : inr(rem)}</td>` : ""}
                    </tr>`;
                }).join("")}
              </tbody>
            </table>

            ${cfg.showSummary ? `
              <div class="pdf-summary-row">
                <div class="pdf-sum-card">
                  <div style="font-size:10px;color:#475569">TOTAL EKUN AMOUNT</div>
                  <div class="mono" style="font-size:15px;margin-top:2px">${totalEkun > 0 ? inr(totalEkun) : "-"}</div>
                </div>
                <div class="pdf-sum-card">
                  <div style="font-size:10px;color:#475569">TOTAL DIYA (PAID) · ${sorted.length} Entries</div>
                  <div class="mono" style="font-size:15px;color:#b91c1c;margin-top:2px">${inr(totalPaid)}</div>
                  ${cfg.showCashOnline ? `<div style="font-size:10px;color:#475569;margin-top:2px">Cash: ${inr(cash)} | Online: ${inr(online)}</div>` : ""}
                </div>
                <div class="pdf-sum-card">
                  <div style="font-size:10px;color:#475569">KITNA BAAKI (PENDING)</div>
                  <div class="mono" style="font-size:15px;color:#c2410c;margin-top:2px">
                    ${totalBaaki === null ? "-" : (totalBaaki < 0 ? `Over ${inr(Math.abs(totalBaaki))}` : inr(totalBaaki))}
                  </div>
                </div>
              </div>
            ` : (cfg.showCashOnline ? `
              <div style="border:1px solid #cbd5e1;border-radius:6px;padding:6px 10px;margin-top:12px;page-break-inside:avoid;font-size:11px;display:flex;justify-content:space-between">
                <span>Total Entries: <b>${sorted.length}</b></span>
                <span>Total Diya: <b class="mono">${inr(totalPaid)}</b> (Cash: ${inr(cash)} | Online: ${inr(online)})</span>
              </div>` : "")}
          </td>
        </tr>
      </tbody>
      <tfoot><tr><td class="pdf-spacer"></td></tr></tfoot>
    </table>`;

  const prevTitle = document.title;
  document.title = cfg.headline;
  window.onafterprint = () => { document.title = prevTitle; window.onafterprint = null; };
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
      ${state.binTab === "entries" ? (de.length === 0 ? `<div class="card muted">Koi deleted entry nahi hai.</div>` : de.map((e) => binCard(`${e.category} · ${e.party}`, `${e.siteName} · ${inr(e.paidAmount || 0)}`, e.deletedAt, "entries", e.id)).join("")) : ""}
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

// 1-TAP WHATSAPP PAYMENT SLIP
function openWhatsAppSlip(entryId) {
  const e = state.entriesRaw.find((x) => x.id === entryId);
  if (!e) return;
  const sub = e.subSiteId ? state.subSitesRaw.find((ss) => ss.id === e.subSiteId) : null;
  const ekun = Number(sub?.ekunAmount || 0);
  let baakiLine = "";
  if (sub && ekun > 0) {
    const subPaid = activeEntries().filter((x) => x.subSiteId === sub.id).reduce((a, x) => a + Number(x.paidAmount || 0), 0);
    const bk = ekun - subPaid;
    baakiLine = `\nSub-Site Total: ${inr(ekun)} | Baaki: ${bk < 0 ? `Over ${inr(Math.abs(bk))}` : inr(bk)}`;
  }
  const lines = [
    `*Payment Slip — ${state.firmName}*`,
    `Date: ${fmtDate(e.entryTimeMillis)}`,
    `Site: ${e.siteName}${e.subSiteName ? ` (${e.subSiteName})` : ""}`,
    `Kaam: ${e.category}`,
    `Party: ${e.party}`,
    e.detail ? `Detail: ${e.detail}` : "",
    `Kitna Diya: *${inr(e.paidAmount || 0)}* (${e.paymentMode || "CASH"})${baakiLine}`
  ].filter(Boolean).join("\n");
  window.open(`https://wa.me/?text=${encodeURIComponent(lines)}`, "_blank");
}

// FIRESTORE MUTATIONS
async function softDelete(col, id, msg) {
  if (!confirm(msg)) return;
  try {
    setSync("syncing");
    const uid = state.user.uid;
    await setDoc(doc(db, "users", uid, col, id), { isDeleted: true, deletedAt: Date.now(), deletedBy: uid }, { merge: true });
    setSync("synced");
    toast("Recycle Bin mein move ho gaya.");
  } catch (e) { setSync("offline"); toast(e.message, false); }
}

async function restoreItem(col, id) {
  try {
    setSync("syncing");
    await setDoc(doc(db, "users", state.user.uid, col, id), { isDeleted: false, deletedAt: null, deletedBy: null }, { merge: true });
    setSync("synced");
    toast("Item restore ho gaya!");
  } catch (e) { setSync("offline"); toast(e.message, false); }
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
    setSync("syncing");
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
    setSync("synced");
    toast("Permanently delete ho gaya.");
  } catch (e) { setSync("offline"); toast(e.message, false); }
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

function openFirmModal() {
  showModal(`
    <div class="modal-head"><h3>Firm / PDF Prepared By Name</h3><button class="btn btn-outline btn-sm" data-close-modal>X</button></div>
    <form id="f-firm" class="form-grid">
      <div><label class="lbl">Naam / Construction Firm Name</label><input name="firmName" class="input" required value="${esc(state.firmName)}" placeholder="Rahul Mahale" /></div>
      <button class="btn btn-success full">Save Name</button>
    </form>`);
  $("f-firm").onsubmit = async (e) => {
    e.preventDefault();
    const val = new FormData(e.target).get("firmName").trim() || DEFAULT_FIRM;
    try {
      setSync("syncing");
      await setDoc(doc(db, "users", state.user.uid), { firmName: val, updatedAt: serverTimestamp() }, { merge: true });
      state.firmName = val;
      localStorage.setItem("sitekhata_firm", val);
      $("firm-subtitle").textContent = val;
      setSync("synced");
      closeModal();
      toast("Naam update ho gaya!");
    } catch (err) { setSync("offline"); toast(err.message, false); }
  };
}

function openCreateSiteModal() {
  showModal(`
    <div class="modal-head"><h3>Nayi Site Banayein</h3><button class="btn btn-outline btn-sm" data-close-modal>X</button></div>
    <form id="f-site" class="form-grid">
      <div><label class="lbl">Site / Taluka / Main Name</label><input name="name" class="input" required placeholder="e.g. Shirpur, Boradi" /></div>
      <div><label class="lbl">Short Code (Optional)</label><input name="code" class="input" placeholder="e.g. SHR" /></div>
      <button class="btn btn-success full">Create Site</button>
    </form>`);
  $("f-site").onsubmit = async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const name = fd.get("name").trim();
    const shortCode = (fd.get("code").trim() || name.split(" ")[0]).slice(0, 24);
    try {
      setSync("syncing");
      const ref = doc(collection(db, "users", state.user.uid, "sites"));
      await setDoc(ref, { name, shortCode, iconType: "apartment", isDeleted: false, createdAt: serverTimestamp(), updatedAt: serverTimestamp() });
      setSync("synced");
      closeModal();
      toast("Nayi site ban gayi!");
    } catch (err) { setSync("offline"); toast(err.message, false); }
  };
}

function openSubSiteModal(parentSiteId, existing = null) {
  const initEkun = existing?.ekunAmount ? Number(existing.ekunAmount) : "";
  const initToll = existing?.tollPercent ? Number(existing.tollPercent) : "";
  showModal(`
    <div class="modal-head"><h3>${existing ? "Edit Sub-Site &amp; Project Details" : "Add Sub-Site &amp; Project Details"}</h3><button class="btn btn-outline btn-sm" data-close-modal>X</button></div>
    <form id="f-sub" class="form-grid">
      <div class="form-row-2">
        <div><label class="lbl">Sub-Site / गाव नाव *</label><input name="name" class="input" required value="${esc(existing?.name || "")}" placeholder="e.g. शेमल्या, Kharde, Boradi" /></div>
        <div><label class="lbl">एकूण अमाऊंट / Fixed Total Bill (₹)</label><input type="number" min="0" name="ekunAmount" id="ss-ekun" class="input mono" value="${initEkun}" placeholder="e.g. 130000" /></div>
      </div>
      <div class="form-row-2">
        <div>
          <label class="lbl">राज्यशासन - योजना स्तर</label>
          <select name="yojanaLevel" class="select">
            <option value="">-- स्तर निवडा (Optional) --</option>
            ${YOJANA_LEVELS.map((l) => `<option value="${esc(l)}" ${existing?.yojanaLevel === l ? "selected" : ""}>${esc(l)}</option>`).join("")}
          </select>
        </div>
        <div><label class="lbl">योजना नाव</label><input name="yojanaName" class="input" value="${esc(existing?.yojanaName || "")}" placeholder="उदा. राज्यशासन योजना" /></div>
      </div>
      <div class="form-row-2">
        <div><label class="lbl">कामाचे नाव (Work)</label><input name="workName" class="input" value="${esc(existing?.workName || "")}" placeholder="उदा. अंगणवाडी बांधकाम" /></div>
        <div><label class="lbl">काम - टक्केवारी / तपशील</label><input name="workDetail" class="input" value="${esc(existing?.workDetail || "")}" placeholder="उदा. 50% / स्लॅब" /></div>
      </div>
      <div class="form-row-2">
        <div>
          <label class="lbl">Toll (%)</label>
          <input type="number" step="0.01" min="0" max="100" name="tollPercent" id="ss-toll" class="input mono" value="${initToll}" placeholder="e.g. 5" />
          <div id="ss-toll-preview" class="muted" style="margin-top:4px"></div>
        </div>
        <div><label class="lbl">मिस्त्री / ठेकेदार नाव</label><input name="mistriName" list="party-suggestions" class="input" value="${esc(existing?.mistriName || "")}" placeholder="Mistri / Thekedar name" /></div>
      </div>
      <div>
        <label class="lbl">काम - ठेकादारी दिली (Material Option)</label>
        <div class="radio-pills">
          <label class="radio-pill"><input type="radio" name="workMode" value="${esc(WORK_MODES[0])}" ${existing?.workMode === WORK_MODES[0] ? "checked" : ""} /> मटेरियल सहित काम दिले</label>
          <label class="radio-pill"><input type="radio" name="workMode" value="${esc(WORK_MODES[1])}" ${existing?.workMode === WORK_MODES[1] ? "checked" : ""} /> आपण स्वतः</label>
        </div>
      </div>
      <button id="btn-save-sub" class="btn btn-success btn-lg full">${existing ? "Save Sub-Site Changes" : "Create Sub-Site"}</button>
    </form>`);

  function updateTollPreview() {
    const e = Number($("ss-ekun").value || 0);
    const p = Number($("ss-toll").value || 0);
    const amt = calcTollAmount(e, p);
    $("ss-toll-preview").textContent = amt > 0 ? `Auto-calculated Toll: ${p}% = ${inr(amt)}` : (p > 0 ? `Toll: ${p}%` : "");
  }
  updateTollPreview();
  $("ss-ekun").oninput = updateTollPreview;
  $("ss-toll").oninput = updateTollPreview;

  $("f-sub").onsubmit = async (e) => {
    e.preventDefault();
    const btn = $("btn-save-sub");
    const fd = new FormData(e.target);
    const name = fd.get("name").trim();
    if (!name) return;
    btn.disabled = true;
    btn.textContent = "Saving...";
    try {
      setSync("syncing");
      const uid = state.user.uid;
      const ref = existing ? doc(db, "users", uid, "sub_sites", existing.id) : doc(collection(db, "users", uid, "sub_sites"));
      const payload = {
        parentSiteId,
        name,
        ekunAmount: Math.max(0, Math.round(Number(fd.get("ekunAmount") || 0))),
        yojanaLevel: (fd.get("yojanaLevel") || "").trim(),
        yojanaName: (fd.get("yojanaName") || "").trim(),
        workName: (fd.get("workName") || "").trim(),
        workDetail: (fd.get("workDetail") || "").trim(),
        tollPercent: Math.max(0, Number(fd.get("tollPercent") || 0)),
        mistriName: (fd.get("mistriName") || "").trim(),
        workMode: (fd.get("workMode") || "").trim(),
        isDeleted: false,
        updatedAt: serverTimestamp(),
      };
      if (!existing) payload.createdAt = serverTimestamp();
      await setDoc(ref, payload, { merge: true });
      setSync("synced");
      closeModal();
      toast(existing ? "Sub-Site update ho gaya!" : "Sub-Site add ho gaya!");
    } catch (err) {
      setSync("offline");
      btn.disabled = false;
      btn.textContent = existing ? "Save Sub-Site Changes" : "Create Sub-Site";
      toast(err.message, false);
    }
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
        resolve((c.toDataURL("image/jpeg", 0.72).split(",")[1]) || "");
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
  const isKnownCat = existing ? DEFAULT_CATEGORIES.includes(existing.category) : true;
  const initCatVal = existing ? (isKnownCat ? existing.category : CUSTOM_CAT) : "";
  const parsed = existing ? parseEntryQtyUnit(existing) : { qty: "", unit: "", note: "" };
  let newReceiptBase64 = null;
  let removeReceipt = false;

  showModal(`
    <div class="modal-head">
      <h3>${existing ? "Edit Hisab Entry" : "Add Hisab Entry"}</h3>
      <div class="row" style="gap:6px">
        ${existing ? `<button type="button" id="m-wa-btn" class="btn btn-wa btn-sm">WhatsApp Slip</button>` : ""}
        <button class="btn btn-outline btn-sm" data-close-modal>X</button>
      </div>
    </div>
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
        <div>
          <label class="lbl">Entry Date</label>
          <div class="date-quick-row">
            <input type="date" name="date" id="m-date" class="input" max="${toDateInput(Date.now())}" value="${toDateInput(existing?.entryTimeMillis || Date.now())}" required />
            <button type="button" id="m-today" class="btn btn-outline btn-sm">Aaj</button>
            <button type="button" id="m-yest" class="btn btn-outline btn-sm">Kal</button>
          </div>
        </div>
        <div>
          <label class="lbl">Payment Mode</label>
          <select name="mode" class="select">
            ${["CASH","UPI","BANK","CHEQUE"].map((m) => `<option value="${m}" ${(existing?.paymentMode || "CASH") === m ? "selected" : ""}>${m}</option>`).join("")}
          </select>
        </div>
      </div>
      <div>
        <label class="lbl">Category / Work *</label>
        <select name="category" id="m-cat" class="select" required>
          <option value="" disabled ${!initCatVal ? "selected" : ""}>-- Category / Kaam Chunein --</option>
          ${[...DEFAULT_CATEGORIES, CUSTOM_CAT].map((c) => `<option value="${esc(c)}" ${initCatVal === c ? "selected" : ""}>${esc(c)}</option>`).join("")}
        </select>
      </div>
      <div id="m-custom-wrap" class="${initCatVal === CUSTOM_CAT ? "" : "hidden"}">
        <label class="lbl">Custom Category Name *</label>
        <input name="customCat" class="input" value="${esc(existing && !isKnownCat ? existing.category : "")}" placeholder="Category naam likhein" />
      </div>
      <div class="form-row-2">
        <div>
          <label class="lbl">Quantity &amp; Unit (Auto)</label>
          <div class="qty-unit-row">
            <input type="number" step="any" min="0" name="qty" id="m-qty" class="input mono" value="${esc(parsed.qty)}" placeholder="e.g. 50" />
            <select name="unit" id="m-unit" class="select"></select>
          </div>
        </div>
        <div>
          <label class="lbl">Party / Person (Auto-Suggest)</label>
          <input name="party" list="party-suggestions" class="input" value="${esc(existing?.party || "")}" placeholder="Supplier / Mistri name" />
        </div>
      </div>
      <div class="form-row-2">
        <div>
          <label class="lbl">Kitna Diya (₹) *</label>
          <input type="number" min="1" name="paid" id="m-paid" class="input mono" value="${existing && existing.paidAmount ? existing.paidAmount : ""}" placeholder="Amount likhein" required />
        </div>
        <div>
          <label class="lbl">Extra Note (Optional)</label>
          <input name="note" id="m-note" class="input" value="${esc(parsed.note)}" placeholder="e.g. UltraTech, 12mm, etc." />
        </div>
      </div>
      <div>
        <label class="lbl">Receipt / Screenshot (Optional)</label>
        <input type="file" id="m-file" accept="image/*" class="input" />
        ${existing?.hasReceipt ? `<button type="button" id="m-rm-pic" class="btn-link danger">Remove existing photo</button>` : ""}
      </div>
      <button id="btn-save-entry" class="btn btn-success btn-lg full">${existing ? "Save Changes" : "Save Hisab"}</button>
    </form>`);

  function fillSubs(sId, preId) {
    const subs = activeSubSites(sId);
    $("m-sub").innerHTML = `<option value="">Main Site / General</option>` + subs.map((ss) => `<option value="${esc(ss.id)}" ${ss.id === preId ? "selected" : ""}>${esc(ss.name)}</option>`).join("");
  }

  function fillUnitsForCategory(catVal, preUnit = null) {
    const cfg = getUnitConfig(catVal);
    const chosen = preUnit !== null ? preUnit : cfg.def;
    const primary = cfg.opts.length ? cfg.opts : [];
    const others = ALL_UNITS.filter((u) => !primary.includes(u));
    let html = `<option value="">-- Unit --</option>`;
    if (primary.length) {
      html += `<optgroup label="Suggested">` + primary.map((u) => `<option value="${esc(u)}" ${chosen === u ? "selected" : ""}>${esc(u)}</option>`).join("") + `</optgroup>`;
    }
    html += `<optgroup label="All Units">` + others.map((u) => `<option value="${esc(u)}" ${chosen === u ? "selected" : ""}>${esc(u)}</option>`).join("") + `</optgroup>`;
    if (chosen && !ALL_UNITS.includes(chosen) && !primary.includes(chosen)) {
      html += `<option value="${esc(chosen)}" selected>${esc(chosen)}</option>`;
    }
    $("m-unit").innerHTML = html;
    $("m-qty").placeholder = cfg.ph || "Quantity";
  }

  fillSubs(initSiteId, existing?.subSiteId || state.selectedSubSiteId || "");
  fillUnitsForCategory(initCatVal, existing ? parsed.unit : null);

  $("m-site").onchange = (e) => fillSubs(e.target.value, "");
  $("m-today").onclick = () => { $("m-date").value = toDateInput(Date.now()); };
  $("m-yest").onclick = () => { $("m-date").value = toDateInput(Date.now() - 86400000); };
  $("m-cat").onchange = (e) => {
    const val = e.target.value;
    $("m-custom-wrap").classList.toggle("hidden", val !== CUSTOM_CAT);
    fillUnitsForCategory(val, null);
  };
  if ($("m-wa-btn")) $("m-wa-btn").onclick = () => openWhatsAppSlip(existing.id);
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
    const selectedCat = fd.get("category") || "";
    if (!selectedCat) return toast("Pehle Category / Kaam chunein.", false);
    const cat = selectedCat === CUSTOM_CAT ? (fd.get("customCat") || "").trim() : selectedCat;
    if (!cat) return toast("Custom Category naam likhein.", false);

    const paidAmt = Math.max(0, Math.round(Number(fd.get("paid") || 0)));
    if (paidAmt <= 0) return toast("Kitna Diya ₹0 se zyada hona chahiye.", false);

    let qtyStr = (fd.get("qty") || "").trim();
    let unitStr = (fd.get("unit") || "").trim();
    let noteStr = (fd.get("note") || "").trim();

    if (!qtyStr && /^\d+(\.\d+)?$/.test(noteStr)) {
      qtyStr = noteStr;
      noteStr = "";
      if (!unitStr) unitStr = getUnitConfig(selectedCat).def;
    }

    const qtyNum = qtyStr ? Number(qtyStr) : 0;
    const qtyLabel = qtyNum > 0 ? `${qtyStr}${unitStr ? " " + unitStr : ""}` : "";
    const detailFinal = [qtyLabel, noteStr].filter(Boolean).join(" · ");

    const pickedDate = new Date(fd.get("date") + "T12:00:00").getTime();
    const entryTimeMillis = Math.min(pickedDate, Date.now());
    const hasReceipt = removeReceipt ? false : (newReceiptBase64 ? true : Boolean(existing?.hasReceipt || existing?.receiptImageBase64));

    const btn = $("btn-save-entry");
    btn.disabled = true;
    btn.textContent = "Saving...";
    try {
      setSync("syncing");
      const batch = writeBatch(db);
      const entryRef = existing ? doc(db, "users", uid, "entries", existing.id) : doc(collection(db, "users", uid, "entries"));
      const receiptRef = doc(db, "users", uid, "receipts", entryRef.id);
      const payload = {
        siteId,
        siteName: existing ? existing.siteName : (site?.shortCode || site?.name || "Site"),
        subSiteId: subId,
        subSiteName: subName,
        category: cat,
        party: (fd.get("party") || "").trim() || "Supplier",
        quantity: qtyNum > 0 ? qtyNum : null,
        unit: qtyNum > 0 ? unitStr : "",
        note: noteStr,
        detail: detailFinal,
        entryType: "PAYMENT",
        billAmount: 0,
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
      setSync("synced");
      closeModal();
      toast(existing ? "Entry update ho gayi!" : "Hisab save ho gaya!");
    } catch (err) {
      setSync("offline");
      btn.disabled = false;
      btn.textContent = existing ? "Save Changes" : "Save Hisab";
      toast(err.message, false);
    }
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
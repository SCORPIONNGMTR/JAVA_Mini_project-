const state = {
  token: localStorage.getItem("bdms_auth_token") || "",
  session: null,
  donorSearchVersion: 0,
  lastTrackedQuery: "",
  trackRenderVersion: 0,
  trackMaps: new Map(),
  geocodeCache: new Map(),
  hospitalRequestsCache: [],
  userGeo: null,
  geoAttempted: false,
  hospitalCache: new Map(),
  citySearchCache: new Map(),
  selectedHospitalCoords: new Map()
};

const INDIA_CENTER = [20.5937, 78.9629];
const INDIA_DEFAULT_ZOOM = 5;
const INDIA_BOUNDS = [
  [6.4, 68.0],
  [37.6, 97.5]
];

const INDIA_CITY_ALIASES = {
  mysore: "mysuru",
  bangalore: "bengaluru",
  mangalore: "mangaluru",
  hubli: "hubballi",
  belgaum: "belagavi",
  tumkur: "tumakuru",
  shimoga: "shivamogga",
  gulbarga: "kalaburagi",
  bellary: "ballari",
  bombay: "mumbai",
  madras: "chennai",
  calcutta: "kolkata",
  trivandrum: "thiruvananthapuram",
  cochin: "kochi",
  gurgaon: "gurugram",
  baroda: "vadodara",
  benares: "varanasi",
  pondicherry: "puducherry",
  vizag: "visakhapatnam",
  trichy: "tiruchirappalli",
  calicut: "kozhikode"
};

const INDIA_LOCATIONS_DICT = {
  mysuru: [12.2958, 76.6394],
  bengaluru: [12.9716, 77.5946],
  mandya: [12.5218, 76.8951],
  mangaluru: [12.9141, 74.856],
  hubballi: [15.3647, 75.124],
  belagavi: [15.8497, 74.4977],
  hassan: [13.0068, 76.0996],
  tumakuru: [13.3379, 77.1173],
  shivamogga: [13.9299, 75.5681],
  udupi: [13.3409, 74.7421],
  davangere: [14.4644, 75.9218],
  ballari: [15.1394, 76.9214],
  kalaburagi: [17.3297, 76.8343],
  mumbai: [19.076, 72.8777],
  delhi: [28.6139, 77.209],
  "new delhi": [28.6139, 77.209],
  chennai: [13.0827, 80.2707],
  hyderabad: [17.385, 78.4867],
  kolkata: [22.5726, 88.3639],
  pune: [18.5204, 73.8567],
  ahmedabad: [23.0225, 72.5714],
  jaipur: [26.9124, 75.7873],
  lucknow: [26.8467, 80.9462],
  kochi: [9.9312, 76.2673],
  thiruvananthapuram: [8.5241, 76.9366],
  coimbatore: [11.0168, 76.9558],
  madurai: [9.9252, 78.1198],
  visakhapatnam: [17.6868, 83.2185],
  vijayawada: [16.5062, 80.648],
  chandigarh: [30.7333, 76.7794],
  bhopal: [23.2599, 77.4126],
  indore: [22.7196, 75.8577],
  nagpur: [21.1458, 79.0882],
  surat: [21.1702, 72.8311],
  vadodara: [22.3072, 73.1812],
  patna: [25.5941, 85.1376],
  bhubaneswar: [20.2961, 85.8245],
  guwahati: [26.1445, 91.7362],
  ranchi: [23.3441, 85.3096],
  raipur: [21.2514, 81.6296],
  dehradun: [30.3165, 78.0322],
  amritsar: [31.634, 74.8723],
  varanasi: [25.3176, 82.9739],
  agra: [27.1767, 78.0081],
  kanpur: [26.4499, 80.3319],
  nashik: [19.9975, 73.7898],
  udaipur: [24.5854, 73.7125],
  jodhpur: [26.2389, 73.0243],
  noida: [28.5355, 77.391],
  gurugram: [28.4595, 77.0266],
  thane: [19.2183, 72.9781],
  "navi mumbai": [19.033, 73.0297],
  vellore: [12.9165, 79.1325],
  tiruchirappalli: [10.7905, 78.7047],
  kozhikode: [11.2588, 75.7804],
  panaji: [15.4909, 73.8278],
  goa: [15.4909, 73.8278],
  srinagar: [34.0837, 74.7973],
  jammu: [32.7266, 74.857],
  puducherry: [11.9416, 79.8083],
  rajkot: [22.3039, 70.8022],
  tirupati: [13.6288, 79.4192],
  warangal: [17.9689, 79.5941],
  guntur: [16.3067, 80.4365],
  salem: [11.6643, 78.146],
  thrissur: [10.5276, 76.2144],
  siliguri: [26.7271, 88.3953],
  jamshedpur: [22.8046, 86.2029],
  jabalpur: [23.1815, 79.9864],
  gwalior: [26.2183, 78.1828],
  kota: [25.2138, 75.8648],
  ludhiana: [30.901, 75.8573],
  shimla: [31.1048, 77.1734],
  gangtok: [27.3314, 88.6138],
  imphal: [24.817, 93.9368],
  shillong: [25.5788, 91.8933],
  itanagar: [27.0844, 93.6053],
  agartala: [23.8315, 91.2868],
  aizawl: [23.7271, 92.7176],
  kohima: [25.6751, 94.1086],
  aurangabad: [19.8762, 75.3433],
  solapur: [17.6599, 75.9064],
  kolhapur: [16.705, 74.2433],
  allahabad: [25.4358, 81.8463],
  prayagraj: [25.4358, 81.8463],
  meerut: [28.9845, 77.7064],
  bareilly: [28.367, 79.4304],
  aligarh: [27.8974, 78.088],
  gorakhpur: [26.7606, 83.3732],
  rourkela: [22.2604, 84.8536],
  cuttack: [20.4625, 85.883],
  dhanbad: [23.7957, 86.4304],
  gaya: [24.7914, 85.0002],
  bilaspur: [22.0797, 82.1409],
  ajmer: [26.4499, 74.6399],
  bikaner: [28.0229, 73.3119],
  "jss hospital mysuru": [12.2958, 76.6552],
  "apollo bgs hospital mysuru": [12.2889, 76.6258],
  "k r hospital mysuru": [12.3133, 76.6512],
  "nie hospital mysuru": [12.2837, 76.6413]
};

function showToast(message, type = "success") {
  const toast = document.getElementById("toast");
  toast.textContent = message;
  toast.className = `toast ${type}`;
  clearTimeout(showToast._timer);
  showToast._timer = setTimeout(() => {
    toast.classList.add("hidden");
  }, 4200);
}

async function apiFetch(url, options = {}) {
  const headers = { "Content-Type": "application/json", ...(options.headers || {}) };
  if (state.token) {
    headers["Authorization"] = `Bearer ${state.token}`;
  }
  const resp = await fetch(url, { ...options, headers });
  const data = await resp.json().catch(() => ({}));
  if (!resp.ok) {
    throw new Error(data.error || `Request failed (${resp.status})`);
  }
  return data;
}

function escapeHtml(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function setSession(token, session) {
  state.token = token || "";
  state.session = session || null;
  if (state.token) {
    localStorage.setItem("bdms_auth_token", state.token);
  } else {
    localStorage.removeItem("bdms_auth_token");
  }
  updateSessionUI();
}

function updateSessionUI() {
  const pill = document.getElementById("sessionStatus");
  const badge = document.getElementById("sessionRoleBadge");
  const logoutBtn = document.getElementById("globalLogoutBtn");
  const s = state.session;

  if (!s) {
    pill.classList.remove("authenticated");
    badge.textContent = "Guest / Emergency";
    logoutBtn.classList.add("hidden");
  } else {
    pill.classList.add("authenticated");
    const extra = s.role === "HOSPITAL_STAFF" && s.hospitalName ? s.hospitalName : s.fullName;
    badge.textContent = `${s.roleLabel}: ${extra}`;
    logoutBtn.classList.remove("hidden");
  }

  const isDonor = s && s.role === "DONOR";
  document.getElementById("donorAuthCard").classList.toggle("hidden", Boolean(isDonor));
  document.getElementById("donorWorkspace").classList.toggle("hidden", !isDonor);

  const isRequester = s && s.role === "REQUESTER";
  document.getElementById("requesterAuthCard").classList.toggle("hidden", Boolean(isRequester));
  document.getElementById("requesterWorkspace").classList.toggle("hidden", !isRequester);

  const isHospital = s && s.role === "HOSPITAL_STAFF";
  document.getElementById("hospitalAuthCard").classList.toggle("hidden", Boolean(isHospital));
  document.getElementById("hospitalWorkspace").classList.toggle("hidden", !isHospital);

  const isAdmin = s && s.role === "ADMIN";
  document.getElementById("adminLoginCard").classList.toggle("hidden", Boolean(isAdmin));
  document.getElementById("adminWorkspace").classList.toggle("hidden", !isAdmin);
}

async function logoutCurrentSession() {
  try {
    if (state.token) {
      await apiFetch("/api/auth/logout", { method: "POST" });
    }
  } catch {
    // ignore
  }
  setSession("", null);
  showToast("Signed out. Switched to Guest / Emergency mode.");
  runGuestDonorSearch();
}

async function restoreSessionOnLoad() {
  if (!state.token) {
    updateSessionUI();
    return;
  }
  try {
    const data = await apiFetch("/api/auth/me");
    setSession(state.token, data.session);
    const role = data.session?.role;
    if (role === "DONOR") switchTab("donor");
    else if (role === "REQUESTER") switchTab("requester");
    else if (role === "HOSPITAL_STAFF") switchTab("hospital");
    else if (role === "ADMIN") switchTab("admin");
  } catch {
    setSession("", null);
  }
}

function switchTab(tabName) {
  document.querySelectorAll(".nav-tab").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.tab === tabName);
  });
  document.querySelectorAll(".tab-panel").forEach((panel) => {
    panel.classList.toggle("active", panel.id === `tab-${tabName}`);
  });

  requestAnimationFrame(() => {
    state.trackMaps.forEach((entry) => entry.map?.invalidateSize());
  });

  if (tabName === "guest") {
    runGuestDonorSearch();
    if (state.lastTrackedQuery) {
      trackRequestsInContainer(state.lastTrackedQuery, "guestTrackResults", "guest-map");
    }
  } else if (tabName === "donor" && state.session?.role === "DONOR") {
    loadDonorPortal();
  } else if (tabName === "requester" && state.session?.role === "REQUESTER") {
    loadRequesterPortal();
  } else if (tabName === "hospital" && state.session?.role === "HOSPITAL_STAFF") {
    loadHospitalPortal();
  } else if (tabName === "admin" && state.session?.role === "ADMIN") {
    loadAdminDashboard();
  }
}

document.querySelectorAll(".nav-tab").forEach((btn) => {
  btn.addEventListener("click", () => switchTab(btn.dataset.tab));
});

document.querySelectorAll("[data-jump]").forEach((btn) => {
  btn.addEventListener("click", () => switchTab(btn.dataset.jump));
});

document.getElementById("globalLogoutBtn").addEventListener("click", logoutCurrentSession);
document.querySelectorAll("[data-role-logout]").forEach((btn) => {
  btn.addEventListener("click", logoutCurrentSession);
});

// Auth card Sign In / Add New tab switching
document.querySelectorAll(".auth-mode-tabs").forEach((group) => {
  group.querySelectorAll(".auth-mode-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
      const card = group.closest(".auth-card");
      group.querySelectorAll(".auth-mode-btn").forEach((b) => b.classList.toggle("active", b === btn));
      card.querySelectorAll(".auth-panel").forEach((panel) => {
        panel.classList.toggle("active", panel.id === btn.dataset.authPanel);
      });
    });
  });
});

async function checkServerHealth() {
  try {
    const data = await apiFetch("/api/health");
    const el = document.getElementById("serverStatus");
    el.innerHTML = `<span class="dot"></span><span>Java ${escapeHtml(data.javaVersion)} Online</span>`;
  } catch {
    const el = document.getElementById("serverStatus");
    el.innerHTML = `<span>Offline</span>`;
  }
}

// --- SHARED DONOR RENDERER ---
function renderDonorCards(gridEl, donors, allowFullContactHint = false) {
  if (!donors.length) {
    gridEl.innerHTML = `<div class="card">No matching donors found. Try enabling "Include Compatible Groups" or broadening your city search.</div>`;
    return;
  }
  gridEl.innerHTML = donors.map((d) => {
    const statusBadge = d.readyToDonate
      ? `<span class="badge badge-green">Ready to Donate</span>`
      : `<span class="badge badge-amber">${escapeHtml(d.statusLabel)}</span>`;
    const matchBadge = d.exactMatch === true
      ? `<span class="badge badge-blue">Exact Group</span>`
      : (d.exactMatch === false ? `<span class="badge badge-amber">Compatible</span>` : "");
    const verifiedBadge = d.verified ? `<span class="badge badge-green">Verified</span>` : "";
    const phoneNote = d.phoneMasked && allowFullContactHint
      ? ` <span class="hint" style="margin:0;">(Sign in as Requester/Hospital for full contact)</span>`
      : "";

    return `
      <article class="donor-card" id="donor-${escapeHtml(d.id)}" tabindex="-1">
        <div class="donor-card-top">
          <div>
            <strong>${escapeHtml(d.fullName)}</strong>
            <div class="hint" style="margin:2px 0 0;">ID: ${escapeHtml(d.id)} &bull; Age ${escapeHtml(d.age)}</div>
          </div>
          <div class="blood-badge">${escapeHtml(d.bloodGroup)}</div>
        </div>
        <div style="display:flex;gap:6px;flex-wrap:wrap;">
          ${statusBadge} ${verifiedBadge} ${matchBadge}
        </div>
        <div class="donor-meta">
          <span><strong>Location:</strong> ${escapeHtml(d.location)}</span>
          <span><strong>Mobile:</strong> ${escapeHtml(d.phoneNumber)}${phoneNote}</span>
          <span><strong>Donations:</strong> ${escapeHtml(d.totalDonations)} &bull; <strong>Next Eligible:</strong> ${escapeHtml(d.nextEligibleDate)}</span>
        </div>
      </article>
    `;
  }).join("");
}

function renderCompatibleBannerEl(banner, bg, groups, includeCompatible) {
  if (!banner) return;
  if (!bg || bg === "ALL") {
    banner.classList.add("hidden");
    return;
  }
  banner.classList.remove("hidden");
  banner.innerHTML = includeCompatible
    ? `Showing donors compatible with <strong>${escapeHtml(bg)}</strong>: ${groups.map(escapeHtml).join(", ")}`
    : `Showing exact <strong>${escapeHtml(bg)}</strong> donors only.`;
}

// --- LIVE INDIA LEAFLET MAP ENGINE ---
function cleanupMapsWithPrefix(prefix) {
  for (const [key, entry] of state.trackMaps.entries()) {
    if (!prefix || key.startsWith(prefix)) {
      (entry.timers || []).forEach((id) => clearInterval(id));
      (entry.timeouts || []).forEach((id) => clearTimeout(id));
      if (entry.rafId) cancelAnimationFrame(entry.rafId);
      try {
        entry.map?.remove();
      } catch {
        // ignore
      }
      state.trackMaps.delete(key);
    }
  }
}

function isWithinIndia(lat, lng) {
  return Number.isFinite(lat) && Number.isFinite(lng) && lat >= 6.4 && lat <= 37.6 && lng >= 68.0 && lng <= 97.5;
}

function normalizeCityName(raw) {
  const clean = String(raw || "").trim().toLowerCase().replace(/\s+/g, " ");
  return INDIA_CITY_ALIASES[clean] || clean;
}

function lookupLocalIndiaDict(hospitalName, city, locality) {
  const normCity = normalizeCityName(city);
  const normHospital = String(hospitalName || "").trim().toLowerCase().replace(/\s+/g, " ");
  const normLocality = String(locality || "").trim().toLowerCase().replace(/\s+/g, " ");

  const candidates = [
    normHospital && normCity ? `${normHospital} ${normCity}` : "",
    normLocality && normCity ? `${normLocality} ${normCity}` : "",
    normCity
  ].filter(Boolean);

  for (const key of candidates) {
    if (INDIA_LOCATIONS_DICT[key]) {
      const [lat, lng] = INDIA_LOCATIONS_DICT[key];
      return { lat, lng, source: "dictionary" };
    }
  }
  return null;
}

async function queryNominatimIndia(queryText) {
  const cacheKey = `bdms_geo_${queryText.toLowerCase()}`;
  if (state.geocodeCache.has(cacheKey)) {
    return state.geocodeCache.get(cacheKey);
  }
  try {
    const cachedRaw = sessionStorage.getItem(cacheKey);
    if (cachedRaw) {
      const parsed = JSON.parse(cachedRaw);
      state.geocodeCache.set(cacheKey, parsed);
      return parsed;
    }
  } catch {
    // ignore
  }

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 2800);
  try {
    const url = `https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&countrycodes=in&q=${encodeURIComponent(queryText)}`;
    const resp = await fetch(url, {
      headers: { Accept: "application/json" },
      signal: controller.signal
    });
    if (!resp.ok) return null;
    const results = await resp.json();
    if (Array.isArray(results) && results.length > 0) {
      const lat = Number(results[0].lat);
      const lng = Number(results[0].lon);
      if (isWithinIndia(lat, lng)) {
        const hit = { lat, lng, source: "nominatim", displayName: results[0].display_name || queryText };
        state.geocodeCache.set(cacheKey, hit);
        try {
          sessionStorage.setItem(cacheKey, JSON.stringify(hit));
        } catch {
          // ignore
        }
        return hit;
      }
    }
  } catch {
    // offline or timeout
  } finally {
    clearTimeout(timer);
  }
  return null;
}

async function resolveLocationCoordinates(hospitalName, city, locality, backendLat, backendLng) {
  if (backendLat != null && backendLng != null) {
    const lat = Number(backendLat);
    const lng = Number(backendLng);
    if (isWithinIndia(lat, lng)) {
      return { lat, lng, source: "backend" };
    }
  }

  const hosp = String(hospitalName || "").trim();
  const loc = String(locality || "").trim();
  const cty = String(city || "").trim();

  if (hosp && cty) {
    const hospHit = await queryNominatimIndia(`${hosp}, ${cty}, India`);
    if (hospHit) return hospHit;
  }

  const dictHit = lookupLocalIndiaDict(hosp, cty, loc);
  if (dictHit) return dictHit;

  const extraQueries = [];
  if (loc && cty) extraQueries.push(`${loc}, ${cty}, India`);
  if (cty) extraQueries.push(`${cty}, India`);
  else if (hosp) extraQueries.push(`${hosp}, India`);

  for (const q of extraQueries) {
    const hit = await queryNominatimIndia(q);
    if (hit) return hit;
  }

  return { lat: INDIA_CENTER[0], lng: INDIA_CENTER[1], source: "india-default", fallback: true };
}

function haversineKm(a, b) {
  const toRad = (deg) => (deg * Math.PI) / 180;
  const R = 6371;
  const dLat = toRad(b[0] - a[0]);
  const dLng = toRad(b[1] - a[1]);
  const s1 = Math.sin(dLat / 2);
  const s2 = Math.sin(dLng / 2);
  const h = s1 * s1 + Math.cos(toRad(a[0])) * Math.cos(toRad(b[0])) * s2 * s2;
  return 2 * R * Math.asin(Math.min(1, Math.sqrt(h)));
}

function buildCurvedRoute(origin, dest, steps = 36) {
  const dLat = dest[0] - origin[0];
  const dLng = dest[1] - origin[1];
  const ctrlLat = (origin[0] + dest[0]) / 2 - dLng * 0.14;
  const ctrlLng = (origin[1] + dest[1]) / 2 + dLat * 0.14;
  const pts = [];
  for (let i = 0; i <= steps; i++) {
    const t = i / steps;
    const inv = 1 - t;
    const lat = inv * inv * origin[0] + 2 * inv * t * ctrlLat + t * t * dest[0];
    const lng = inv * inv * origin[1] + 2 * inv * t * ctrlLng + t * t * dest[1];
    pts.push([lat, lng]);
  }
  return pts;
}

function computePolylineKm(pts) {
  let total = 0;
  for (let i = 1; i < pts.length; i++) {
    total += haversineKm(pts[i - 1], pts[i]);
  }
  return total;
}

function estimateTravelMinutes(distanceKm) {
  const speedKmh = distanceKm > 25 ? 48 : 30;
  return Math.max(4, Math.round((distanceKm / speedKmh) * 60));
}

function formatCountdown(totalSeconds) {
  const clamped = Math.max(0, Math.round(totalSeconds));
  const mins = Math.floor(clamped / 60);
  const secs = clamped % 60;
  return `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
}

function normalizeTrackingMode(status) {
  const s = String(status || "").toUpperCase();
  if (s === "FULFILLED" || s === "COMPLETED") return "FULFILLED";
  if (s === "IN_TRANSIT" || s === "DISPATCHED") return "IN_TRANSIT";
  if (s === "APPROVED" || s === "MATCHED") return "ASSIGNED";
  if (s === "CANCELLED") return "CANCELLED";
  return "PENDING";
}

function getStageDisplayInfo(mode, statusLabel, hasAssignedDonor) {
  switch (mode) {
    case "PENDING":
      return {
        stageTitle: statusLabel || "Pending Review",
        pillClass: "stage-pending",
        pillText: "Searching / Matching Nearby Donors"
      };
    case "ASSIGNED":
      return {
        stageTitle: statusLabel || "Donor Assigned",
        pillClass: "stage-assigned",
        pillText: hasAssignedDonor ? "Donor Assigned • Route Ready" : "Approved • Dispatch Route Ready"
      };
    case "IN_TRANSIT":
      return {
        stageTitle: "In Transit / Dispatched",
        pillClass: "stage-transit",
        pillText: "Live GPS Active"
      };
    case "FULFILLED":
      return {
        stageTitle: "Completed / Fulfilled",
        pillClass: "stage-fulfilled",
        pillText: "✓ Delivered & Fulfilled"
      };
    default:
      return {
        stageTitle: statusLabel || "Cancelled",
        pillClass: "stage-cancelled",
        pillText: "Request Cancelled"
      };
  }
}

function makePinIcon(className, symbolHtml, size = 28) {
  return L.divIcon({
    className: "bdms-marker-wrap",
    html: `<div class="bdms-pin ${className}">${symbolHtml}</div>`,
    iconSize: [size, size],
    iconAnchor: [size / 2, size / 2],
    popupAnchor: [0, -size / 2]
  });
}

function makeTransitIcon() {
  return L.divIcon({
    className: "bdms-marker-wrap",
    html: `<div class="bdms-pin-transit" title="Blood Unit In Transit">
      <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
        <path d="M12 2.5C12 2.5 5 10.2 5 15a7 7 0 0 0 14 0c0-4.8-7-12.5-7-12.5zm0 16.5a4 4 0 0 1-4-4c0-.6.4-1 1-1s1 .4 1 1a2 2 0 0 0 2 2c.6 0 1 .4 1 1s-.4 1-1 1z"/>
      </svg>
    </div>`,
    iconSize: [32, 32],
    iconAnchor: [16, 16],
    popupAnchor: [0, -16]
  });
}

function generateRegionalBloodBanks(dest, cityName) {
  const labelCity = cityName ? `${cityName} ` : "";
  const offsets = [
    { dLat: 0.018, dLng: -0.021, name: `${labelCity}Red Cross Blood Centre`, type: "Blood Bank", color: "blue" },
    { dLat: -0.016, dLng: 0.022, name: `${labelCity}District Blood Bank Hub`, type: "Blood Bank", color: "green" },
    { dLat: 0.014, dLng: 0.019, name: `${labelCity}Medical Volunteer Unit`, type: "Compatible Donor Pool", color: "blue" }
  ];
  return offsets
    .map((o) => ({
      lat: dest[0] + o.dLat,
      lng: dest[1] + o.dLng,
      name: o.name,
      sub: o.type,
      color: o.color
    }))
    .filter((pt) => isWithinIndia(pt.lat, pt.lng));
}

async function initRequestTrackingMap(req, mapKey, fallbackSuggestedDonors, renderVersion) {
  const mapEl = document.getElementById(`${mapKey}-canvas`);
  const metaEl = document.getElementById(`${mapKey}-meta`);
  const pillTextEl = document.getElementById(`${mapKey}-pill`);
  const wrapEl = document.getElementById(`${mapKey}-wrap`);
  if (!mapEl) return;

  if (typeof L === "undefined") {
    mapEl.innerHTML = `<div style="display:grid;place-items:center;height:100%;padding:16px;text-align:center;color:#64748b;font-size:0.86rem;">
      Map tiles require Leaflet.js (check internet connection to load Leaflet CDN).
    </div>`;
    if (metaEl) metaEl.textContent = `${req.hospitalName}, ${req.city}`;
    return;
  }

  const map = L.map(mapEl, {
    center: INDIA_CENTER,
    zoom: INDIA_DEFAULT_ZOOM,
    minZoom: 4,
    maxZoom: 18,
    maxBounds: INDIA_BOUNDS,
    maxBoundsViscosity: 0.9,
    zoomControl: false
  });
  L.control.zoom({ position: "bottomright" }).addTo(map);
  L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
    attribution: "&copy; OpenStreetMap contributors",
    maxZoom: 19
  }).addTo(map);

  const entry = { map, timers: [], timeouts: [], rafId: null };
  state.trackMaps.set(mapKey, entry);

  requestAnimationFrame(() => map.invalidateSize());

  const resolvedDest = await resolveLocationCoordinates(
    req.hospitalName,
    req.city,
    req.locality,
    req.latitude,
    req.longitude
  );

  if (renderVersion !== state.trackRenderVersion && !mapKey.startsWith("hosp-preview")) return;

  const dest = [resolvedDest.lat, resolvedDest.lng];
  const mode = normalizeTrackingMode(req.status);
  const donors = Array.isArray(req.nearbyDonors) ? req.nearbyDonors : (fallbackSuggestedDonors || []);
  let focusBounds = null;
  let focusZoom = resolvedDest.fallback ? INDIA_DEFAULT_ZOOM : 13;

  const hospPopup = `
    <div style="min-width:170px;">
      <strong>${escapeHtml(req.hospitalName)}</strong><br/>
      <span style="color:#475569;">${escapeHtml(req.city)}${req.locality ? `, ${escapeHtml(req.locality)}` : ""}</span><br/>
      <span style="color:#C62828;font-weight:700;">Need ${escapeHtml(req.unitsRequired)}u ${escapeHtml(req.requiredBloodGroup)}</span>
    </div>
  `;

  if (mode === "PENDING") {
    const hospitalMarker = L.marker(dest, {
      icon: makePinIcon("bdms-pin-crimson bdms-pin-pulse", "+"),
      zIndexOffset: 600
    }).addTo(map).bindPopup(hospPopup);

    L.circle(dest, {
      radius: 3200,
      color: "#C62828",
      weight: 1.5,
      dashArray: "5, 6",
      fillColor: "#C62828",
      fillOpacity: 0.08
    }).addTo(map);

    const plotPoints = [dest];
    let donorCount = 0;

    donors.forEach((d, idx) => {
      let dLat = d.latitude != null ? Number(d.latitude) : null;
      let dLng = d.longitude != null ? Number(d.longitude) : null;
      if (!isWithinIndia(dLat, dLng) || haversineKm(dest, [dLat, dLng]) > 80) {
        const angle = (idx * 2.1) + 0.6;
        dLat = dest[0] + Math.sin(angle) * 0.019;
        dLng = dest[1] + Math.cos(angle) * 0.021;
      }
      if (!isWithinIndia(dLat, dLng)) return;
      donorCount++;
      const isGreen = d.verified || d.exactMatch;
      const pinClass = isGreen ? "bdms-pin-green" : "bdms-pin-blue";
      L.marker([dLat, dLng], {
        icon: makePinIcon(pinClass, escapeHtml(d.bloodGroup || "D"), 26)
      }).addTo(map).bindPopup(`
        <strong>${escapeHtml(d.fullName)}</strong> (${escapeHtml(d.bloodGroup)})<br/>
        <span>${escapeHtml(d.location || req.city)}</span><br/>
        <span style="color:${isGreen ? "#0f766e" : "#1d4ed8"};font-weight:600;">
          ${d.verified ? "Verified Compatible Donor" : "Compatible Donor"}
        </span>
      `);
      L.polyline([[dLat, dLng], dest], {
        color: isGreen ? "#0f766e" : "#1d4ed8",
        weight: 1.5,
        opacity: 0.45,
        dashArray: "4, 6"
      }).addTo(map);
      plotPoints.push([dLat, dLng]);
    });

    const bankHubs = generateRegionalBloodBanks(dest, req.city).slice(0, donorCount >= 3 ? 1 : 3);
    bankHubs.forEach((hub) => {
      L.marker([hub.lat, hub.lng], {
        icon: makePinIcon(hub.color === "green" ? "bdms-pin-green" : "bdms-pin-blue", "B", 26)
      }).addTo(map).bindPopup(`<strong>${escapeHtml(hub.name)}</strong><br/><span>${escapeHtml(hub.sub)}</span>`);
      plotPoints.push([hub.lat, hub.lng]);
    });

    if (!resolvedDest.fallback && plotPoints.length > 1) {
      focusBounds = L.latLngBounds(plotPoints);
    }
    if (metaEl) {
      const geoNote = resolvedDest.fallback ? "City fallback (India view)" : `Via ${resolvedDest.source === "nominatim" ? "OpenStreetMap" : "BDMS Geo"}`;
      metaEl.innerHTML = `
        <div class="live-map-footer-meta">
          <span><strong>${donorCount}</strong> donor(s) &amp; <strong>${bankHubs.length}</strong> blood bank(s) nearby</span>
          <span>&bull; ${escapeHtml(geoNote)}</span>
        </div>
        <button type="button" class="live-map-recenter-btn" data-recenter="1">Re-center</button>
      `;
    }
    hospitalMarker.bindTooltip(`${escapeHtml(req.hospitalName)}`, { direction: "bottom", offset: [0, 14] });
  } else if (mode === "ASSIGNED" || mode === "IN_TRANSIT") {
    let origin = null;
    let originLabel = req.assignedDonorName || `${req.city} Regional Blood Bank`;
    let originSub = req.assignedDonorLocation || req.city;

    if (req.assignedDonorLatitude != null && req.assignedDonorLongitude != null) {
      const oLat = Number(req.assignedDonorLatitude);
      const oLng = Number(req.assignedDonorLongitude);
      if (isWithinIndia(oLat, oLng)) {
        origin = [oLat, oLng];
      }
    }
    if (!origin && req.assignedDonorCity) {
      const resolvedDonor = await resolveLocationCoordinates("", req.assignedDonorCity, req.assignedDonorLocality, null, null);
      if (!resolvedDonor.fallback) {
        origin = [resolvedDonor.lat, resolvedDonor.lng];
      }
    }
    if (!origin && donors.length > 0 && isWithinIndia(Number(donors[0].latitude), Number(donors[0].longitude))) {
      origin = [Number(donors[0].latitude), Number(donors[0].longitude)];
      originLabel = `${donors[0].fullName} (${donors[0].bloodGroup})`;
      originSub = donors[0].location || req.city;
    }
    if (!origin || haversineKm(origin, dest) < 0.3) {
      const bank = generateRegionalBloodBanks(dest, req.city)[0];
      origin = bank ? [bank.lat, bank.lng] : [dest[0] - 0.022, dest[1] - 0.024];
      originLabel = req.assignedDonorName ? `${req.assignedDonorName} (Dispatch Hub)` : `${req.city} Central Blood Bank`;
    }

    const routePts = buildCurvedRoute(origin, dest, 48);
    const routeKm = Math.max(0.8, computePolylineKm(routePts));
    const etaMinutes = estimateTravelMinutes(routeKm);

    L.marker(origin, {
      icon: makePinIcon("bdms-pin-blue", "D", 28),
      zIndexOffset: 500
    }).addTo(map).bindPopup(`<strong>Origin: ${escapeHtml(originLabel)}</strong><br/><span>${escapeHtml(originSub)}</span>`);

    L.marker(dest, {
      icon: makePinIcon("bdms-pin-crimson", "+", 28),
      zIndexOffset: 550
    }).addTo(map).bindPopup(hospPopup);

    focusBounds = L.latLngBounds([origin, dest]);

    if (mode === "ASSIGNED") {
      L.polyline(routePts, { color: "#ffffff", weight: 7, opacity: 0.85 }).addTo(map);
      L.polyline(routePts, { color: "#C62828", weight: 4, opacity: 0.9, dashArray: "8, 6" }).addTo(map);

      const midPt = routePts[Math.floor(routePts.length / 2)];
      L.marker(midPt, {
        interactive: false,
        icon: L.divIcon({
          className: "bdms-marker-wrap",
          html: `<div class="bdms-route-label">${routeKm.toFixed(1)} km &bull; ~${etaMinutes} min</div>`,
          iconSize: [120, 24],
          iconAnchor: [60, 12]
        })
      }).addTo(map);

      if (metaEl) {
        metaEl.innerHTML = `
          <div class="live-map-footer-meta">
            <span><strong>Origin:</strong> ${escapeHtml(originLabel)}</span>
            <span class="live-map-eta-chip">${routeKm.toFixed(1)} km &bull; Est. ${etaMinutes} mins</span>
          </div>
          <button type="button" class="live-map-recenter-btn" data-recenter="1">Re-center</button>
        `;
      }
    } else {
      const remainingLine = L.polyline(routePts, {
        color: "#94a3b8",
        weight: 4,
        opacity: 0.75,
        dashArray: "7, 7"
      }).addTo(map);
      const traveledLine = L.polyline([routePts[0]], {
        color: "#C62828",
        weight: 5,
        opacity: 0.95
      }).addTo(map);

      const unitMarker = L.marker(routePts[0], {
        icon: makeTransitIcon(),
        zIndexOffset: 900
      }).addTo(map).bindPopup(`
        <strong>Blood Unit In Transit</strong><br/>
        <span>${escapeHtml(req.unitsRequired)}u ${escapeHtml(req.requiredBloodGroup)} &rarr; ${escapeHtml(req.hospitalName)}</span>
      `);

      const initialEtaSeconds = Math.min(25 * 60, Math.max(120, etaMinutes * 60));
      let stepFloat = Math.floor(routePts.length * 0.15);
      const lastIdx = routePts.length - 1;

      const updateTransitFrame = () => {
        const idx = Math.min(lastIdx, Math.floor(stepFloat));
        const nextIdx = Math.min(lastIdx, idx + 1);
        const frac = stepFloat - idx;
        const curLat = routePts[idx][0] + (routePts[nextIdx][0] - routePts[idx][0]) * frac;
        const curLng = routePts[idx][1] + (routePts[nextIdx][1] - routePts[idx][1]) * frac;

        unitMarker.setLatLng([curLat, curLng]);
        traveledLine.setLatLngs([...routePts.slice(0, idx + 1), [curLat, curLng]]);
        remainingLine.setLatLngs([[curLat, curLng], ...routePts.slice(nextIdx)]);

        const progress = Math.min(1, stepFloat / lastIdx);
        const remRatio = Math.max(0, 1 - progress);
        const remSeconds = Math.max(5, Math.round(initialEtaSeconds * remRatio));
        const remKm = (routeKm * remRatio).toFixed(1);

        if (pillTextEl) {
          pillTextEl.textContent = `Live GPS Active • ETA ${formatCountdown(remSeconds)}`;
        }
        if (metaEl) {
          const etaChip = metaEl.querySelector("[data-live-eta]");
          if (etaChip) {
            etaChip.textContent = `ETA ${formatCountdown(remSeconds)} • ${remKm} km away`;
          }
        }
      };

      if (metaEl) {
        metaEl.innerHTML = `
          <div class="live-map-footer-meta">
            <span><strong>Dispatched From:</strong> ${escapeHtml(originLabel)}</span>
            <span class="live-map-eta-chip" data-live-eta="1">ETA ${formatCountdown(initialEtaSeconds)} &bull; ${routeKm.toFixed(1)} km</span>
          </div>
          <button type="button" class="live-map-recenter-btn" data-recenter="1">Re-center</button>
        `;
      }

      updateTransitFrame();
      const transitTimer = setInterval(() => {
        stepFloat += 0.22;
        if (stepFloat >= lastIdx) {
          stepFloat = Math.floor(routePts.length * 0.1);
        }
        updateTransitFrame();
      }, 250);
      entry.timers.push(transitTimer);
    }
  } else if (mode === "FULFILLED") {
    const fulfilledMarker = L.marker(dest, {
      icon: makePinIcon("bdms-pin-green", "&#10003;", 30),
      zIndexOffset: 700
    }).addTo(map).bindPopup(`
      <strong>Delivered &amp; Fulfilled</strong><br/>
      <span>${escapeHtml(req.hospitalName)}, ${escapeHtml(req.city)}</span><br/>
      ${req.assignedDonorName ? `<span style="color:#0f766e;">Donor: ${escapeHtml(req.assignedDonorName)}</span>` : ""}
    `);
    focusZoom = resolvedDest.fallback ? INDIA_DEFAULT_ZOOM : 14;
    if (metaEl) {
      metaEl.innerHTML = `
        <div class="live-map-footer-meta">
          <span style="color:#0f766e;font-weight:700;">&#10003; Blood unit delivered to ${escapeHtml(req.hospitalName)}</span>
          ${req.assignedDonorName ? `<span>&bull; Donor: ${escapeHtml(req.assignedDonorName)}</span>` : ""}
        </div>
        <button type="button" class="live-map-recenter-btn" data-recenter="1">Re-center</button>
      `;
    }
    fulfilledMarker.bindTooltip("Delivered & Fulfilled", { direction: "bottom", offset: [0, 14], permanent: true });
  } else {
    L.marker(dest, {
      icon: makePinIcon("bdms-pin-muted", "&times;", 28)
    }).addTo(map).bindPopup(hospPopup);
    if (metaEl) {
      metaEl.innerHTML = `
        <div class="live-map-footer-meta">
          <span>Request cancelled for ${escapeHtml(req.hospitalName)}, ${escapeHtml(req.city)}</span>
        </div>
        <button type="button" class="live-map-recenter-btn" data-recenter="1">Re-center</button>
      `;
    }
  }

  const flyToTarget = () => {
    const headerEl = wrapEl?.querySelector(".live-map-overlay-header");
    const topPad = (headerEl ? headerEl.offsetHeight : 56) + 28;
    if (focusBounds && !resolvedDest.fallback) {
      map.flyToBounds(focusBounds, {
        paddingTopLeft: [30, topPad],
        paddingBottomRight: [30, 30],
        maxZoom: 14,
        duration: 1.05
      });
    } else if (!resolvedDest.fallback) {
      const singleBounds = L.latLngBounds(
        [dest[0] - 0.008, dest[1] - 0.012],
        [dest[0] + 0.008, dest[1] + 0.012]
      );
      map.flyToBounds(singleBounds, {
        paddingTopLeft: [24, topPad],
        paddingBottomRight: [24, 24],
        maxZoom: focusZoom,
        duration: 1.05
      });
    } else {
      map.setView(INDIA_CENTER, INDIA_DEFAULT_ZOOM);
    }
  };

  const flyTimeout = setTimeout(flyToTarget, 140);
  entry.timeouts.push(flyTimeout);

  if (metaEl) {
    const recenterBtn = metaEl.querySelector("[data-recenter]");
    if (recenterBtn) {
      recenterBtn.addEventListener("click", flyToTarget);
    }
  }
}

function renderTrackedRequestCards(containerId, list, fallbackDonors, mapPrefix, renderVersion) {
  const container = document.getElementById(containerId);
  cleanupMapsWithPrefix(mapPrefix);
  if (!list.length) {
    container.innerHTML = `<div class="info-box">No blood requests found.</div>`;
    return;
  }

  container.innerHTML = list.map((r, idx) => {
    const mapKey = `${mapPrefix}-${idx}`;
    const mode = normalizeTrackingMode(r.status);
    const stageInfo = getStageDisplayInfo(mode, r.statusLabel, Boolean(r.assignedDonorName));
    const badgeClass = mode === "FULFILLED"
      ? "badge-green"
      : (mode === "IN_TRANSIT" || r.urgency === "CRITICAL" ? "badge-red" : "badge-blue");

    return `
      <div class="info-box track-result-card">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
          <strong>${escapeHtml(r.trackingCode)} &mdash; ${escapeHtml(r.patientName)}</strong>
          <span class="badge ${badgeClass}">${escapeHtml(r.statusLabel)}</span>
        </div>
        <div class="donor-meta" style="margin-top:6px;">
          <span><strong>Blood Needed:</strong> ${escapeHtml(r.requiredBloodGroup)} (${escapeHtml(r.unitsRequired)} unit(s)) &bull; ${escapeHtml(r.urgency)}</span>
          <span><strong>Hospital:</strong> ${escapeHtml(r.hospitalName)}, ${escapeHtml(r.city)}</span>
          ${r.assignedDonorName ? `<span><strong>Matched Donor:</strong> ${escapeHtml(r.assignedDonorName)}</span>` : ""}
        </div>
        <ul class="timeline-list">
          ${(r.timeline || []).map((t) => `<li>${escapeHtml(t)}</li>`).join("")}
        </ul>
        <div class="live-map-card" id="${mapKey}-wrap">
          <div class="live-map-overlay-header">
            <div class="live-map-dest">
              <span class="live-map-label">Destination Hospital</span>
              <strong class="live-map-hospital">${escapeHtml(r.hospitalName)}, ${escapeHtml(r.city)}</strong>
            </div>
            <div class="live-map-stage-wrap">
              <span class="live-map-stage-pill ${stageInfo.pillClass}">
                ${mode !== "FULFILLED" && mode !== "CANCELLED" ? `<span class="live-dot"></span>` : ""}
                <span id="${mapKey}-pill">${escapeHtml(stageInfo.pillText)}</span>
              </span>
              <span class="live-map-submeta">Stage: ${escapeHtml(stageInfo.stageTitle)}</span>
            </div>
          </div>
          <div class="live-map-canvas" id="${mapKey}-canvas" aria-label="Live tracking map for ${escapeHtml(r.trackingCode)}"></div>
          <div class="live-map-footer-bar" id="${mapKey}-meta">
            <span>Resolving ${escapeHtml(r.hospitalName)}, ${escapeHtml(r.city)}...</span>
          </div>
        </div>
      </div>
    `;
  }).join("");

  list.forEach((r, idx) => {
    initRequestTrackingMap(r, `${mapPrefix}-${idx}`, fallbackDonors, renderVersion);
  });
}

async function trackRequestsInContainer(query, containerId, mapPrefix) {
  const container = document.getElementById(containerId);
  state.lastTrackedQuery = query;
  const renderVersion = ++state.trackRenderVersion;
  const isPhone = /^\d{10}$/.test(query.replace(/[\s-]/g, ""));
  const url = isPhone
    ? `/api/requests/track?phone=${encodeURIComponent(query)}`
    : `/api/requests/track?code=${encodeURIComponent(query)}`;
  try {
    const data = await apiFetch(url);
    if (query !== state.lastTrackedQuery || renderVersion !== state.trackRenderVersion) return;
    renderTrackedRequestCards(containerId, data.requests || [], data.suggestedDonors || [], mapPrefix, renderVersion);
  } catch (err) {
    if (query === state.lastTrackedQuery) {
      cleanupMapsWithPrefix(mapPrefix);
      container.textContent = err.message;
    }
  }
}

// --- ROLE 1: GUEST / EMERGENCY ---
async function runGuestDonorSearch(e) {
  if (e) e.preventDefault();
  const version = ++state.donorSearchVersion;
  const bg = document.getElementById("guestSearchBloodGroup").value;
  const location = document.getElementById("guestSearchLocation").value.trim();
  const compatible = document.getElementById("guestSearchCompatible").checked;
  const readyOnly = document.getElementById("guestSearchReadyOnly").checked;
  const params = new URLSearchParams({ bloodGroup: bg, location, compatible: String(compatible), readyOnly: String(readyOnly) });

  try {
    const data = await apiFetch(`/api/donors?${params.toString()}`);
    if (version !== state.donorSearchVersion) return;
    renderCompatibleBannerEl(document.getElementById("guestCompatBanner"), bg, data.compatibleGroups || [], compatible);
    const hidden = data.hiddenByReadiness || 0;
    document.getElementById("guestReadinessNotice").classList.toggle("hidden", hidden === 0);
    document.getElementById("guestReadinessNoticeText").textContent = hidden
      ? `Ready & Eligible Only is hiding ${hidden} matching ${hidden === 1 ? "donor" : "donors"}. `
      : "";
    renderDonorCards(document.getElementById("guestDonorResultsGrid"), data.donors || [], true);
  } catch (err) {
    if (version === state.donorSearchVersion) showToast(err.message, "error");
  }
}

document.getElementById("guestSearchForm").addEventListener("submit", runGuestDonorSearch);
document.getElementById("guestShowAllStatuses").addEventListener("click", () => {
  document.getElementById("guestSearchReadyOnly").checked = false;
  runGuestDonorSearch();
});

document.getElementById("guestSubmitRequestForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const hospNameVal = document.getElementById("gReqHospital").value.trim();
    const selCoords = state.selectedHospitalCoords.get("gReqHospital");
    const payload = {
      patientName: document.getElementById("gReqPatient").value,
      requiredBloodGroup: document.getElementById("gReqBloodGroup").value,
      unitsRequired: Number(document.getElementById("gReqUnits").value),
      urgency: document.getElementById("gReqUrgency").value,
      hospitalName: hospNameVal,
      city: document.getElementById("gReqCity").value,
      locality: document.getElementById("gReqLocality").value,
      contactPhone: document.getElementById("gReqPhone").value,
      requesterName: document.getElementById("gReqRequester").value,
      notes: document.getElementById("gReqNotes").value
    };
    if (selCoords && selCoords.name === hospNameVal) {
      payload.latitude = selCoords.lat;
      payload.longitude = selCoords.lng;
    }
    const data = await apiFetch("/api/requests", { method: "POST", body: JSON.stringify(payload) });
    const req = data.request;
    const box = document.getElementById("guestRequestCreatedBox");
    box.classList.remove("hidden");
    box.innerHTML = `<strong>Emergency Request Submitted!</strong> Tracking Code: <strong>${escapeHtml(req.trackingCode)}</strong><br/>Status: ${escapeHtml(req.statusLabel)}`;
    document.getElementById("guestTrackQuery").value = req.trackingCode;
    trackRequestsInContainer(req.trackingCode, "guestTrackResults", "guest-map");
    showToast(`Tracking Code: ${req.trackingCode}`);
    state.selectedHospitalCoords.delete("gReqHospital");
    e.target.reset();
  } catch (err) {
    showToast(err.message, "error");
  }
});

document.getElementById("guestTrackForm").addEventListener("submit", (e) => {
  e.preventDefault();
  trackRequestsInContainer(document.getElementById("guestTrackQuery").value.trim(), "guestTrackResults", "guest-map");
});

// --- ROLE 2: BLOOD DONOR PORTAL ---
document.querySelectorAll('input[name="donorSetupMode"]').forEach((radio) => {
  radio.addEventListener("change", (e) => {
    const isClaim = e.target.value === "claim";
    document.getElementById("donorRegisterNewForm").classList.toggle("hidden", isClaim);
    document.getElementById("donorClaimExistingForm").classList.toggle("hidden", !isClaim);
  });
});

document.getElementById("fillDemoDonorBtn").addEventListener("click", () => {
  document.getElementById("donorLoginId").value = "8660238809";
  document.getElementById("donorLoginPass").value = "donor2026";
});

document.getElementById("donorLoginForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const data = await apiFetch("/api/auth/login", {
      method: "POST",
      body: JSON.stringify({
        role: "DONOR",
        identifier: document.getElementById("donorLoginId").value.trim(),
        password: document.getElementById("donorLoginPass").value
      })
    });
    setSession(data.token, data.session);
    showToast(data.message);
    loadDonorPortal();
  } catch (err) {
    showToast(err.message, "error");
  }
});

document.getElementById("donorRegisterNewForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const data = await apiFetch("/api/auth/register", {
      method: "POST",
      body: JSON.stringify({
        role: "DONOR",
        claimExisting: false,
        fullName: document.getElementById("dRegName").value,
        phoneNumber: document.getElementById("dRegPhone").value,
        bloodGroup: document.getElementById("dRegBloodGroup").value,
        age: Number(document.getElementById("dRegAge").value),
        city: document.getElementById("dRegCity").value,
        locality: document.getElementById("dRegLocality").value,
        email: document.getElementById("dRegEmail").value,
        lastDonationDate: document.getElementById("dRegLastDonation").value,
        username: document.getElementById("dRegUsername").value,
        password: document.getElementById("dRegPassword").value
      })
    });
    setSession(data.token, data.session);
    showToast(data.message);
    e.target.reset();
    loadDonorPortal();
  } catch (err) {
    showToast(err.message, "error");
  }
});

document.getElementById("donorClaimExistingForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const data = await apiFetch("/api/auth/register", {
      method: "POST",
      body: JSON.stringify({
        role: "DONOR",
        claimExisting: true,
        existingDonorQuery: document.getElementById("dClaimQuery").value,
        username: document.getElementById("dClaimUsername").value,
        password: document.getElementById("dClaimPassword").value
      })
    });
    setSession(data.token, data.session);
    showToast(data.message);
    e.target.reset();
    loadDonorPortal();
  } catch (err) {
    showToast(err.message, "error");
  }
});

async function loadDonorPortal() {
  try {
    const data = await apiFetch("/api/donor/me");
    const d = data.donor;
    document.getElementById("donorWelcomeTitle").textContent = `Welcome, ${d.fullName} (${d.id})`;
    document.getElementById("donorProfileBanner").innerHTML = `
      <div>
        <span class="pill-tag">${escapeHtml(d.id)} &bull; ${d.verified ? "Verified Donor" : "Pending Verification"}</span>
        <h2 style="margin:4px 0;">Blood Group ${escapeHtml(d.bloodGroup)} &mdash; ${d.readyToDonate ? "Ready to Donate" : escapeHtml(d.statusLabel)}</h2>
        <p>${escapeHtml(d.location)} &bull; Total Donations: <strong>${escapeHtml(d.totalDonations)}</strong> &bull; Next Eligible: <strong>${escapeHtml(d.nextEligibleDate)}</strong></p>
      </div>
      <div class="blood-badge" style="font-size:1.3rem;padding:10px 18px;">${escapeHtml(d.bloodGroup)}</div>
    `;

    document.getElementById("myDonorStatus").value = d.status;
    document.getElementById("myDonorCity").value = d.city || "";
    document.getElementById("myDonorLocality").value = d.locality || "";
    document.getElementById("myDonorLastDate").value = d.lastDonationDate || "";

    const reqList = data.matchingRequests || [];
    document.getElementById("donorMatchingRequestsList").innerHTML = reqList.length
      ? `<div class="match-req-list">${reqList.map((r) => `
          <div class="match-req-card">
            <div>
              <strong>${escapeHtml(r.hospitalName)}, ${escapeHtml(r.city)}</strong>
              <div class="hint" style="margin:2px 0 0;">Code: <code>${escapeHtml(r.trackingCode)}</code> &bull; Need ${escapeHtml(r.unitsRequired)}u <strong>${escapeHtml(r.requiredBloodGroup)}</strong></div>
            </div>
            <span class="badge ${r.urgency === "CRITICAL" ? "badge-red" : "badge-blue"}">${escapeHtml(r.urgency)}</span>
          </div>
        `).join("")}</div>`
      : `<div class="info-box">No active compatible requests right now.</div>`;

    const tbody = document.querySelector("#donorMyDonationsTable tbody");
    const donations = data.donations || [];
    tbody.innerHTML = donations.length
      ? donations.map((rec) => `
          <tr>
            <td>${escapeHtml(rec.id)}</td>
            <td>${escapeHtml(rec.donationDate)}</td>
            <td><span class="badge badge-red">${escapeHtml(rec.bloodGroup)}</span></td>
            <td>${escapeHtml(rec.unitsDonated)}</td>
            <td>${escapeHtml(rec.trackingCode)}</td>
            <td>${escapeHtml(rec.hospitalName)}, ${escapeHtml(rec.city)}</td>
          </tr>
        `).join("")
      : `<tr><td colspan="6" class="hint">No completed donations recorded yet.</td></tr>`;
  } catch (err) {
    showToast(err.message, "error");
  }
}

document.getElementById("refreshDonorPortalBtn").addEventListener("click", loadDonorPortal);
document.getElementById("myDonorUpdateForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const data = await apiFetch("/api/donor/me/status", {
      method: "POST",
      body: JSON.stringify({
        status: document.getElementById("myDonorStatus").value,
        city: document.getElementById("myDonorCity").value,
        locality: document.getElementById("myDonorLocality").value,
        lastDonationDate: document.getElementById("myDonorLastDate").value
      })
    });
    showToast(data.message);
    loadDonorPortal();
  } catch (err) {
    showToast(err.message, "error");
  }
});

// --- ROLE 3: REQUESTER / PATIENT PORTAL ---
document.getElementById("fillDemoRequesterBtn").addEventListener("click", () => {
  document.getElementById("reqLoginId").value = "9845123450";
  document.getElementById("reqLoginPass").value = "patient2026";
});

document.getElementById("requesterLoginForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const data = await apiFetch("/api/auth/login", {
      method: "POST",
      body: JSON.stringify({
        role: "REQUESTER",
        identifier: document.getElementById("reqLoginId").value.trim(),
        password: document.getElementById("reqLoginPass").value
      })
    });
    setSession(data.token, data.session);
    showToast(data.message);
    loadRequesterPortal();
  } catch (err) {
    showToast(err.message, "error");
  }
});

document.getElementById("requesterRegisterForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const data = await apiFetch("/api/auth/register", {
      method: "POST",
      body: JSON.stringify({
        role: "REQUESTER",
        fullName: document.getElementById("rRegName").value,
        phoneNumber: document.getElementById("rRegPhone").value,
        city: document.getElementById("rRegCity").value,
        username: document.getElementById("rRegUsername").value,
        password: document.getElementById("rRegPassword").value
      })
    });
    setSession(data.token, data.session);
    showToast(data.message);
    e.target.reset();
    loadRequesterPortal();
  } catch (err) {
    showToast(err.message, "error");
  }
});

async function loadRequesterPortal() {
  const s = state.session;
  if (!s) return;
  document.getElementById("requesterWelcomeTitle").textContent = `${s.fullName}'s Requests & Live Tracking`;
  document.getElementById("rpPhone").value = s.phoneNumber || "";
  document.getElementById("rpRequester").value = s.fullName || "";
  if (s.city && !document.getElementById("rpCity").value) {
    document.getElementById("rpCity").value = s.city;
  }

  try {
    const renderVersion = ++state.trackRenderVersion;
    const data = await apiFetch("/api/requester/my-requests");
    renderTrackedRequestCards("requesterMyRequestsResults", data.requests || [], [], "req-map", renderVersion);
    runRequesterDonorSearch();
  } catch (err) {
    showToast(err.message, "error");
  }
}

document.getElementById("refreshRequesterBtn").addEventListener("click", loadRequesterPortal);

document.getElementById("reqPortalSubmitForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const hospNameVal = document.getElementById("rpHospital").value.trim();
    const selCoords = state.selectedHospitalCoords.get("rpHospital");
    const payload = {
      patientName: document.getElementById("rpPatient").value,
      requiredBloodGroup: document.getElementById("rpBloodGroup").value,
      unitsRequired: Number(document.getElementById("rpUnits").value),
      urgency: document.getElementById("rpUrgency").value,
      hospitalName: hospNameVal,
      city: document.getElementById("rpCity").value,
      locality: document.getElementById("rpLocality").value,
      contactPhone: document.getElementById("rpPhone").value,
      requesterName: document.getElementById("rpRequester").value,
      notes: document.getElementById("rpNotes").value
    };
    if (selCoords && selCoords.name === hospNameVal) {
      payload.latitude = selCoords.lat;
      payload.longitude = selCoords.lng;
    }
    const data = await apiFetch("/api/requests", { method: "POST", body: JSON.stringify(payload) });
    const req = data.request;
    const box = document.getElementById("rpCreatedBox");
    box.classList.remove("hidden");
    box.innerHTML = `<strong>Request Submitted!</strong> Tracking Code: <strong>${escapeHtml(req.trackingCode)}</strong> &bull; Status: ${escapeHtml(req.statusLabel)}`;
    showToast(`Created ${req.trackingCode}`);
    state.selectedHospitalCoords.delete("rpHospital");
    e.target.reset();
    loadRequesterPortal();
  } catch (err) {
    showToast(err.message, "error");
  }
});

async function runRequesterDonorSearch(e) {
  if (e) e.preventDefault();
  const bg = document.getElementById("reqSearchBg").value;
  const location = document.getElementById("reqSearchLoc").value.trim();
  const compatible = document.getElementById("reqSearchCompat").checked;
  const readyOnly = document.getElementById("reqSearchReady").checked;
  const params = new URLSearchParams({ bloodGroup: bg, location, compatible: String(compatible), readyOnly: String(readyOnly) });
  try {
    const data = await apiFetch(`/api/donors?${params.toString()}`);
    renderDonorCards(document.getElementById("reqDonorResultsGrid"), data.donors || [], false);
  } catch (err) {
    showToast(err.message, "error");
  }
}

document.getElementById("reqSearchDonorsForm").addEventListener("submit", runRequesterDonorSearch);

// --- ROLE 4: HOSPITAL / BLOOD BANK STAFF PORTAL ---
document.getElementById("fillDemoHospitalBtn").addEventListener("click", () => {
  document.getElementById("hospLoginId").value = "jss.mysuru";
  document.getElementById("hospLoginPass").value = "hospital2026";
});

document.getElementById("hospitalLoginForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const data = await apiFetch("/api/auth/login", {
      method: "POST",
      body: JSON.stringify({
        role: "HOSPITAL_STAFF",
        identifier: document.getElementById("hospLoginId").value.trim(),
        password: document.getElementById("hospLoginPass").value
      })
    });
    setSession(data.token, data.session);
    showToast(data.message);
    loadHospitalPortal();
  } catch (err) {
    showToast(err.message, "error");
  }
});

document.getElementById("hospitalRegisterForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const data = await apiFetch("/api/auth/register", {
      method: "POST",
      body: JSON.stringify({
        role: "HOSPITAL_STAFF",
        fullName: document.getElementById("hRegName").value,
        phoneNumber: document.getElementById("hRegPhone").value,
        hospitalName: document.getElementById("hRegHospital").value,
        city: document.getElementById("hRegCity").value,
        username: document.getElementById("hRegUsername").value,
        password: document.getElementById("hRegPassword").value
      })
    });
    setSession(data.token, data.session);
    showToast(data.message);
    e.target.reset();
    loadHospitalPortal();
  } catch (err) {
    showToast(err.message, "error");
  }
});

async function loadHospitalPortal() {
  try {
    const data = await apiFetch("/api/hospital/dashboard");
    const sum = data.summary || {};
    state.hospitalRequestsCache = data.requests || [];
    document.getElementById("hospitalWelcomeTitle").textContent = `${sum.hospitalName || "Hospital"} (${sum.city || ""}) — Dispatch Console`;

    const kpis = [
      ["My Hospital Requests", sum.hospitalRequests ?? 0],
      ["Active Requests", sum.activeRequests ?? 0],
      ["In Transit (Live GPS)", sum.inTransitRequests ?? 0],
      ["Ready City Donors", sum.readyCityDonors ?? 0]
    ];
    document.getElementById("hospitalKpiGrid").innerHTML = kpis.map(([label, val]) => `
      <div class="kpi-card">
        <div class="kpi-value">${escapeHtml(val)}</div>
        <div class="kpi-label">${escapeHtml(label)}</div>
      </div>
    `).join("");

    const readyDonors = (data.donors || []).filter((d) => d.readyToDonate);
    const reqBody = document.querySelector("#hospitalRequestsTable tbody");
    reqBody.innerHTML = state.hospitalRequestsCache.map((r) => {
      const donorOptions = readyDonors.filter((d) => r.compatibleDonorGroups.includes(d.bloodGroup)).map((d) =>
        `<option value="${escapeHtml(d.id)}">${escapeHtml(d.fullName)} (${escapeHtml(d.bloodGroup)} - ${escapeHtml(d.city)})</option>`
      ).join("");
      const isTerminal = r.status === "FULFILLED" || r.status === "CANCELLED";

      return `
        <tr>
          <td>
            <strong>${escapeHtml(r.trackingCode)}</strong>
            ${r.isMyHospital ? `<div><span class="badge badge-red">My Hospital</span></div>` : ""}
          </td>
          <td><strong>${escapeHtml(r.patientName)}</strong><br/>Need: <span class="badge badge-red">${escapeHtml(r.requiredBloodGroup)}</span> (${escapeHtml(r.unitsRequired)} u)</td>
          <td>${escapeHtml(r.hospitalName)}<br/><span class="hint">${escapeHtml(r.city)}</span></td>
          <td><span class="badge ${r.urgency === "CRITICAL" ? "badge-red" : "badge-amber"}">${escapeHtml(r.urgency)}</span></td>
          <td><span class="badge ${r.status === "FULFILLED" ? "badge-green" : "badge-blue"}">${escapeHtml(r.statusLabel)}</span></td>
          <td>${r.assignedDonorName ? escapeHtml(r.assignedDonorName) : `<span class="hint">Unassigned</span>`}</td>
          <td>
            <div style="display:flex;flex-direction:column;gap:6px;min-width:205px;">
              ${isTerminal ? "" : `
                <div style="display:flex;gap:4px;">
                  <select id="hosp-assign-${escapeHtml(r.id)}" style="padding:4px 6px;font-size:0.78rem;flex:1;">
                    <option value="">${donorOptions ? "Select Donor..." : "No ready compatible donors"}</option>
                    ${donorOptions}
                  </select>
                  <button class="btn btn-outline btn-sm" ${donorOptions ? "" : "disabled"} onclick="hospAssignDonor('${escapeHtml(r.id)}')">Match</button>
                </div>
                <div style="display:flex;gap:4px;flex-wrap:wrap;">
                  <button class="btn btn-outline btn-sm" onclick="hospUpdateReqStatus('${escapeHtml(r.id)}', 'APPROVED')">Approve</button>
                  <button class="btn btn-outline btn-sm" onclick="hospUpdateReqStatus('${escapeHtml(r.id)}', 'IN_TRANSIT')">Dispatch</button>
                  <button class="btn btn-primary btn-sm" onclick="hospUpdateReqStatus('${escapeHtml(r.id)}', 'FULFILLED')">Fulfill</button>
                </div>
              `}
              <button class="btn btn-outline btn-sm" onclick="hospPreviewMap('${escapeHtml(r.trackingCode)}')">View Live Map</button>
            </div>
          </td>
        </tr>
      `;
    }).join("");

    const donorBody = document.querySelector("#hospitalDonorsTable tbody");
    donorBody.innerHTML = (data.donors || []).map((d) => `
      <tr>
        <td>${escapeHtml(d.id)}</td>
        <td><strong>${escapeHtml(d.fullName)}</strong></td>
        <td><span class="badge badge-red">${escapeHtml(d.bloodGroup)}</span></td>
        <td>${escapeHtml(d.location)}</td>
        <td>${escapeHtml(d.phoneNumber)}</td>
        <td><span class="badge ${d.readyToDonate ? "badge-green" : "badge-amber"}">${escapeHtml(d.statusLabel)}</span></td>
        <td>
          <button class="btn btn-outline btn-sm" onclick="hospToggleVerify('${escapeHtml(d.id)}', ${!d.verified})">
            ${d.verified ? "Verified (Unverify)" : "Verify Donor"}
          </button>
        </td>
      </tr>
    `).join("");
  } catch (err) {
    showToast(err.message, "error");
  }
}

document.getElementById("refreshHospitalBtn").addEventListener("click", loadHospitalPortal);
document.getElementById("closeHospitalMapBtn").addEventListener("click", () => {
  cleanupMapsWithPrefix("hosp-preview");
  document.getElementById("hospitalMapPreviewCard").classList.add("hidden");
});

window.hospPreviewMap = function (trackingCode) {
  const req = state.hospitalRequestsCache.find((r) => r.trackingCode === trackingCode);
  if (!req) return;
  const card = document.getElementById("hospitalMapPreviewCard");
  card.classList.remove("hidden");
  renderTrackedRequestCards("hospitalMapPreviewResults", [req], req.nearbyDonors || [], "hosp-preview", ++state.trackRenderVersion);
  card.scrollIntoView({ behavior: "smooth", block: "nearest" });
};

window.hospAssignDonor = async function (requestId) {
  const select = document.getElementById(`hosp-assign-${requestId}`);
  const donorId = select ? select.value : "";
  if (!donorId) {
    showToast("Please select a donor to match.", "error");
    return;
  }
  try {
    const data = await apiFetch("/api/hospital/requests/assign", {
      method: "POST",
      body: JSON.stringify({ requestId, donorId })
    });
    showToast(data.message);
    loadHospitalPortal();
  } catch (err) {
    showToast(err.message, "error");
  }
};

window.hospUpdateReqStatus = async function (requestId, status) {
  try {
    const data = await apiFetch("/api/hospital/requests/status", {
      method: "POST",
      body: JSON.stringify({ requestId, status })
    });
    showToast(data.message);
    loadHospitalPortal();
  } catch (err) {
    showToast(err.message, "error");
  }
};

window.hospToggleVerify = async function (donorId, verified) {
  try {
    await apiFetch("/api/hospital/donors/verify", {
      method: "POST",
      body: JSON.stringify({ donorId, verified })
    });
    showToast(`Donor ${donorId} verification updated.`);
    loadHospitalPortal();
  } catch (err) {
    showToast(err.message, "error");
  }
};

// --- ROLE 5: ADMIN DASHBOARD ---
document.getElementById("adminLoginForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const data = await apiFetch("/api/auth/login", {
      method: "POST",
      body: JSON.stringify({
        role: "ADMIN",
        identifier: document.getElementById("adminUser").value,
        password: document.getElementById("adminPass").value
      })
    });
    setSession(data.token, data.session);
    showToast("Signed in as Administrator.");
    loadAdminDashboard();
  } catch (err) {
    showToast(err.message, "error");
  }
});

document.getElementById("adminLogoutBtn").addEventListener("click", logoutCurrentSession);
document.getElementById("refreshAdminBtn").addEventListener("click", loadAdminDashboard);

async function loadAdminDashboard() {
  try {
    const data = await apiFetch("/api/admin/dashboard");
    const donors = data.donors || [];
    renderKpis(data.stats);
    renderBarChart("bloodGroupChart", data.stats.availableDonorsByBloodGroup);
    renderBarChart("cityChart", data.stats.donorsByCity);
    renderAdminRequests(data.requests || [], donors);
    renderAdminDonors(donors);
    renderAdminDonations(data.donations || []);
  } catch (err) {
    setSession("", null);
    showToast(err.message, "error");
  }
}

function renderKpis(s) {
  const items = [
    ["Total Donors", s.totalDonors],
    ["Ready & Eligible", s.eligibleDonors],
    ["Verified Donors", s.verifiedDonors],
    ["Pending Requests", s.pendingRequests],
    ["Critical Active", s.activeCriticalRequests],
    ["Units Donated", s.totalUnitsDonated]
  ];
  document.getElementById("kpiGrid").innerHTML = items.map(([label, val]) => `
    <div class="kpi-card">
      <div class="kpi-value">${escapeHtml(val)}</div>
      <div class="kpi-label">${escapeHtml(label)}</div>
    </div>
  `).join("");
}

function renderBarChart(containerId, mapObj) {
  const entries = Object.entries(mapObj || {});
  const maxVal = Math.max(1, ...entries.map(([, v]) => Number(v)));
  document.getElementById(containerId).innerHTML = entries.map(([label, val]) => {
    const pct = Math.round((Number(val) / maxVal) * 100);
    return `
      <div class="bar-row">
        <strong>${escapeHtml(label)}</strong>
        <div class="bar-track"><div class="bar-fill" style="width:${pct}%"></div></div>
        <span>${escapeHtml(val)}</span>
      </div>
    `;
  }).join("");
}

function renderAdminRequests(requests, donors) {
  const tbody = document.querySelector("#adminRequestsTable tbody");
  const readyDonors = donors.filter((d) => d.readyToDonate);
  tbody.innerHTML = requests.map((r) => {
    const donorOptions = readyDonors.filter((d) => r.compatibleDonorGroups.includes(d.bloodGroup)).map((d) =>
      `<option value="${escapeHtml(d.id)}">${escapeHtml(d.fullName)} (${escapeHtml(d.bloodGroup)} - ${escapeHtml(d.city)})</option>`
    ).join("");
    const isTerminal = r.status === "FULFILLED" || r.status === "CANCELLED";

    return `
      <tr>
        <td><strong>${escapeHtml(r.trackingCode)}</strong><br/><span class="hint">${escapeHtml(r.createdAt)}</span></td>
        <td><strong>${escapeHtml(r.patientName)}</strong><br/>Need: <span class="badge badge-red">${escapeHtml(r.requiredBloodGroup)}</span> (${escapeHtml(r.unitsRequired)} u)</td>
        <td>${escapeHtml(r.hospitalName)}<br/><span class="hint">${escapeHtml(r.city)}</span></td>
        <td><span class="badge ${r.urgency === "CRITICAL" ? "badge-red" : "badge-amber"}">${escapeHtml(r.urgency)}</span></td>
        <td><span class="badge ${r.status === "FULFILLED" ? "badge-green" : "badge-blue"}">${escapeHtml(r.statusLabel)}</span></td>
        <td>${r.assignedDonorName ? escapeHtml(r.assignedDonorName) : `<span class="hint">Unassigned</span>`}</td>
        <td>
          ${isTerminal ? `<span class="hint">Closed</span>` : `
            <div style="display:flex;flex-direction:column;gap:6px;min-width:190px;">
              <div style="display:flex;gap:4px;">
                <select id="assign-${escapeHtml(r.id)}" style="padding:4px 6px;font-size:0.78rem;flex:1;">
                  <option value="">${donorOptions ? "Select Donor..." : "No ready compatible donors"}</option>
                  ${donorOptions}
                </select>
                <button class="btn btn-outline btn-sm" ${donorOptions ? "" : "disabled"} onclick="assignDonor('${escapeHtml(r.id)}')">Match</button>
              </div>
              <div style="display:flex;gap:4px;flex-wrap:wrap;">
                <button class="btn btn-outline btn-sm" onclick="updateReqStatus('${escapeHtml(r.id)}', 'APPROVED')">Approve</button>
                <button class="btn btn-outline btn-sm" onclick="updateReqStatus('${escapeHtml(r.id)}', 'IN_TRANSIT')">Dispatch</button>
                <button class="btn btn-primary btn-sm" onclick="updateReqStatus('${escapeHtml(r.id)}', 'FULFILLED')">Fulfill</button>
                <button class="btn btn-outline btn-sm" onclick="updateReqStatus('${escapeHtml(r.id)}', 'CANCELLED')">Cancel</button>
              </div>
            </div>
          `}
        </td>
      </tr>
    `;
  }).join("");
}

function renderAdminDonors(donors) {
  const tbody = document.querySelector("#adminDonorsTable tbody");
  tbody.innerHTML = donors.map((d) => `
    <tr>
      <td>${escapeHtml(d.id)}</td>
      <td><strong>${escapeHtml(d.fullName)}</strong></td>
      <td><span class="badge badge-red">${escapeHtml(d.bloodGroup)}</span></td>
      <td>${escapeHtml(d.location)}</td>
      <td>${escapeHtml(d.phoneNumber)}</td>
      <td><span class="badge ${d.readyToDonate ? "badge-green" : "badge-amber"}">${escapeHtml(d.statusLabel)}</span></td>
      <td>${escapeHtml(d.totalDonations)}</td>
      <td>
        <button class="btn btn-outline btn-sm" onclick="toggleVerify('${escapeHtml(d.id)}', ${!d.verified})">
          ${d.verified ? "Verified (Unverify)" : "Verify"}
        </button>
      </td>
      <td>
        <button class="btn btn-outline btn-sm" onclick="removeDonor('${escapeHtml(d.id)}')">Delete</button>
      </td>
    </tr>
  `).join("");
}

function renderAdminDonations(donations) {
  const tbody = document.querySelector("#adminDonationsTable tbody");
  tbody.innerHTML = donations.map((rec) => `
    <tr>
      <td>${escapeHtml(rec.id)}</td>
      <td>${escapeHtml(rec.donationDate)}</td>
      <td>${escapeHtml(rec.donorName)} (${escapeHtml(rec.donorId)})</td>
      <td><span class="badge badge-red">${escapeHtml(rec.bloodGroup)}</span></td>
      <td>${escapeHtml(rec.unitsDonated)}</td>
      <td>${escapeHtml(rec.trackingCode)}</td>
      <td>${escapeHtml(rec.hospitalName)}, ${escapeHtml(rec.city)}</td>
    </tr>
  `).join("");
}

window.assignDonor = async function (requestId) {
  const select = document.getElementById(`assign-${requestId}`);
  const donorId = select ? select.value : "";
  if (!donorId) {
    showToast("Please select a donor to match.", "error");
    return;
  }
  try {
    const data = await apiFetch("/api/admin/requests/assign", {
      method: "POST",
      body: JSON.stringify({ requestId, donorId })
    });
    showToast(data.message);
    loadAdminDashboard();
  } catch (err) {
    showToast(err.message, "error");
  }
};

window.updateReqStatus = async function (requestId, status) {
  try {
    const data = await apiFetch("/api/admin/requests/status", {
      method: "POST",
      body: JSON.stringify({ requestId, status, note: "Updated via Admin Dashboard" })
    });
    showToast(data.message);
    loadAdminDashboard();
  } catch (err) {
    showToast(err.message, "error");
  }
};

window.toggleVerify = async function (donorId, verified) {
  try {
    await apiFetch("/api/admin/donors/verify", {
      method: "POST",
      body: JSON.stringify({ donorId, verified })
    });
    showToast(`Donor ${donorId} verification updated.`);
    loadAdminDashboard();
  } catch (err) {
    showToast(err.message, "error");
  }
};

window.removeDonor = async function (donorId) {
  try {
    await apiFetch(`/api/admin/donors?id=${encodeURIComponent(donorId)}`, { method: "DELETE" });
    showToast(`Donor ${donorId} deleted.`);
    loadAdminDashboard();
  } catch (err) {
    showToast(err.message, "error");
  }
};

// --- SMART CITY & HOSPITAL AUTOCOMPLETE (GEOLOCATION + NOMINATIM) ---
const RECOMMENDED_CITIES = [
  { name: "Mysuru", state: "Karnataka" },
  { name: "Shivamogga", alt: "Shimoga", state: "Karnataka" },
  { name: "Bengaluru", alt: "Bangalore", state: "Karnataka" },
  { name: "Mangaluru", alt: "Mangalore", state: "Karnataka" },
  { name: "Hubballi-Dharwad", alt: "Hubli", state: "Karnataka" },
  { name: "Belagavi", alt: "Belgaum", state: "Karnataka" },
  { name: "Tumakuru", alt: "Tumkur", state: "Karnataka" },
  { name: "Hassan", state: "Karnataka" },
  { name: "Mandya", state: "Karnataka" },
  { name: "Davanagere", state: "Karnataka" },
  { name: "Udupi", state: "Karnataka" },
  { name: "Ballari", alt: "Bellary", state: "Karnataka" },
  { name: "Kalaburagi", alt: "Gulbarga", state: "Karnataka" },
  { name: "Mumbai", state: "Maharashtra" },
  { name: "New Delhi", alt: "Delhi", state: "Delhi" },
  { name: "Chennai", state: "Tamil Nadu" },
  { name: "Hyderabad", state: "Telangana" },
  { name: "Kolkata", state: "West Bengal" },
  { name: "Pune", state: "Maharashtra" },
  { name: "Kochi", state: "Kerala" },
  { name: "Jaipur", state: "Rajasthan" },
  { name: "Ahmedabad", state: "Gujarat" },
  { name: "Chandigarh", state: "Chandigarh" },
  { name: "Lucknow", state: "Uttar Pradesh" }
];

const CITY_HOSPITALS_DICT = {
  mysuru: [
    { name: "Apollo BGS Hospital", locality: "Kuvempunagar", lat: 12.2889, lng: 76.6258 },
    { name: "JSS Hospital", locality: "MG Road", lat: 12.2958, lng: 76.6552 },
    { name: "Manipal Hospital Mysuru", locality: "Ring Road", lat: 12.3238, lng: 76.6660 },
    { name: "Columbia Asia / Manipal", locality: "Hebbal", lat: 12.3238, lng: 76.6660 },
    { name: "Narayana Multispeciality Hospital", locality: "Devanoor", lat: 12.3455, lng: 76.6285 },
    { name: "NIE Hospital", locality: "Manandavadi Road", lat: 12.2837, lng: 76.6413 },
    { name: "Krishna Rajendra (K.R.) Hospital", locality: "Irwin Road", lat: 12.3133, lng: 76.6512 },
    { name: "Kamakshi Hospital", locality: "Kuvempunagar", lat: 12.2954, lng: 76.6345 },
    { name: "Cauvery Hospital", locality: "Bannimantap", lat: 12.3105, lng: 76.6590 }
  ],
  shivamogga: [
    { name: "McGann District Hospital (SIMS)", locality: "Sagar Road", lat: 13.9324, lng: 75.5656 },
    { name: "Nanjappa Hospital", locality: "Kuvempu Road", lat: 13.9278, lng: 75.5684 },
    { name: "Sahyadri Narayana Multispeciality Hospital", locality: "NT Road", lat: 13.9165, lng: 75.5862 },
    { name: "Sarji Hospital", locality: "Nehru Road", lat: 13.9345, lng: 75.5620 },
    { name: "Vaatsalya Hospital", locality: "Jail Road", lat: 13.9301, lng: 75.5731 },
    { name: "Subbaiah Medical College Hospital", locality: "Purle", lat: 13.9514, lng: 75.5245 }
  ],
  bengaluru: [
    { name: "Manipal Hospital", locality: "HAL Old Airport Road", lat: 12.9583, lng: 77.6488 },
    { name: "St. John's Medical College Hospital", locality: "Koramangala", lat: 12.9293, lng: 77.6203 },
    { name: "Victoria Hospital", locality: "KR Market", lat: 12.9634, lng: 77.5737 },
    { name: "NIMHANS", locality: "Hosur Road", lat: 12.9432, lng: 77.5968 },
    { name: "Narayana Health City", locality: "Bommasandra", lat: 12.8096, lng: 77.6946 },
    { name: "Fortis Hospital", locality: "Bannerghatta Road", lat: 12.8944, lng: 77.5988 },
    { name: "Apollo Hospitals", locality: "Bannerghatta Road", lat: 12.8962, lng: 77.5986 }
  ],
  mangaluru: [
    { name: "KMC Hospital", locality: "Ambedkar Circle", lat: 12.8712, lng: 74.8470 },
    { name: "Father Muller Medical College Hospital", locality: "Kankanady", lat: 12.8632, lng: 74.8559 },
    { name: "A.J. Hospital & Research Centre", locality: "Kuntikana", lat: 12.9001, lng: 74.8438 },
    { name: "Yenepoya Specialty Hospital", locality: "Kodialbail", lat: 12.8780, lng: 74.8482 },
    { name: "Wenlock District Hospital", locality: "Hampankatta", lat: 12.8665, lng: 74.8421 }
  ],
  "hubballi-dharwad": [
    { name: "KIMS Hospital (Karnataka Institute of Medical Sciences)", locality: "Vidyanagar", lat: 15.3597, lng: 75.1342 },
    { name: "SDM Medical College & Hospital", locality: "Sattur", lat: 15.4290, lng: 75.0419 },
    { name: "Tatwadarsha Hospital", locality: "Unkal", lat: 15.3690, lng: 75.1255 }
  ],
  belagavi: [
    { name: "KLE Dr. Prabhakar Kore Hospital", locality: "Nehru Nagar", lat: 15.8825, lng: 74.5162 },
    { name: "BIMS District Hospital", locality: "Civil Hospital Road", lat: 15.8620, lng: 74.5048 }
  ],
  tumakuru: [
    { name: "Siddaganga Hospital", locality: "BH Road", lat: 13.3292, lng: 77.1251 },
    { name: "District General Hospital", locality: "MG Road", lat: 13.3408, lng: 77.1016 }
  ],
  hassan: [
    { name: "HIMS Teaching Hospital", locality: "BM Road", lat: 13.0056, lng: 76.1023 },
    { name: "Mangala Hospital", locality: "Salagame Road", lat: 13.0085, lng: 76.0982 }
  ],
  mandya: [
    { name: "MIMS District Hospital", locality: "BM Road", lat: 12.5260, lng: 76.8981 },
    { name: "G Madegowda Super Speciality Hospital", locality: "Bharathinagara", lat: 12.5480, lng: 76.9210 }
  ],
  davanagere: [
    { name: "SSIMS & RC Hospital", locality: "NH-4 Bypass", lat: 14.4426, lng: 75.9436 },
    { name: "Chigateri District Hospital", locality: "PJ Extension", lat: 14.4648, lng: 75.9209 }
  ]
};

function canonicalCityKey(raw) {
  const norm = normalizeCityName(raw);
  if (norm === "hubballi" || norm === "dharwad" || norm === "hubli-dharwad") return "hubballi-dharwad";
  return norm;
}

function normalizeDetectedCityName(raw) {
  const clean = String(raw || "").trim();
  const lower = clean.toLowerCase();
  if (lower === "shimoga") return "Shivamogga";
  if (lower === "mysore") return "Mysuru";
  if (lower === "bangalore") return "Bengaluru";
  if (lower === "mangalore") return "Mangaluru";
  if (lower === "hubli" || lower === "hubballi" || lower === "dharwad") return "Hubballi-Dharwad";
  if (lower === "belgaum") return "Belagavi";
  if (lower === "tumkur") return "Tumakuru";
  return clean;
}

async function detectBrowserLocation(silent = false) {
  if (state.userGeo && state.userGeo.detectedCity) {
    return state.userGeo;
  }
  if (!navigator.geolocation) {
    if (!silent) showToast("Geolocation is not supported by your browser.", "error");
    return null;
  }
  state.geoAttempted = true;

  return new Promise((resolve) => {
    navigator.geolocation.getCurrentPosition(
      async (pos) => {
        const lat = pos.coords.latitude;
        const lng = pos.coords.longitude;
        let detectedCity = "";
        try {
          const controller = new AbortController();
          const timer = setTimeout(() => controller.abort(), 3500);
          const resp = await fetch(
            `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${encodeURIComponent(lat)}&lon=${encodeURIComponent(lng)}`,
            { headers: { Accept: "application/json" }, signal: controller.signal }
          );
          clearTimeout(timer);
          if (resp.ok) {
            const data = await resp.json();
            const addr = data.address || {};
            const rawCity = addr.city || addr.town || addr.village || addr.state_district || addr.county || "";
            detectedCity = normalizeDetectedCityName(rawCity.replace(/\s+district$/i, "").trim());
          }
        } catch {
          // ignore reverse geocode timeout
        }

        if (!detectedCity) {
          // Nearest fallback from known cities if reverse geocode unavailable
          let bestCity = "";
          let bestDist = Infinity;
          for (const [key, coords] of Object.entries(INDIA_LOCATIONS_DICT)) {
            if (!key.includes(" ")) {
              const d = haversineKm([lat, lng], coords);
              if (d < bestDist) {
                bestDist = d;
                bestCity = normalizeDetectedCityName(key.charAt(0).toUpperCase() + key.slice(1));
              }
            }
          }
          if (bestDist < 60) detectedCity = bestCity;
        }

        state.userGeo = { lat, lng, detectedCity };
        resolve(state.userGeo);
      },
      () => {
        if (!silent) {
          showToast("Location permission denied or unavailable. Please type or select your city.", "error");
        }
        resolve(null);
      },
      { enableHighAccuracy: false, timeout: 6000, maximumAge: 300000 }
    );
  });
}

async function fetchLiveCitiesNominatim(query) {
  const clean = query.trim();
  if (clean.length < 2) return [];
  const cacheKey = clean.toLowerCase();
  if (state.citySearchCache.has(cacheKey)) {
    return state.citySearchCache.get(cacheKey);
  }
  try {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 2500);
    const url = `https://nominatim.openstreetmap.org/search?format=jsonv2&limit=5&countrycodes=in&featuretype=city&q=${encodeURIComponent(clean)}`;
    const resp = await fetch(url, { headers: { Accept: "application/json" }, signal: controller.signal });
    clearTimeout(timer);
    if (!resp.ok) return [];
    const rows = await resp.json();
    const items = (Array.isArray(rows) ? rows : [])
      .map((r) => {
        const parts = String(r.display_name || "").split(",").map((s) => s.trim());
        return {
          name: parts[0] || clean,
          state: parts.slice(1, 3).join(", "),
          lat: Number(r.lat),
          lng: Number(r.lon)
        };
      })
      .filter((item) => isWithinIndia(item.lat, item.lng));
    state.citySearchCache.set(cacheKey, items);
    return items;
  } catch {
    return [];
  }
}

async function fetchHospitalsForCity(city, query) {
  const cleanCity = String(city || "").trim();
  const cleanQuery = String(query || "").trim();
  const cityKey = canonicalCityKey(cleanCity);
  const localList = (CITY_HOSPITALS_DICT[cityKey] || []).map((h) => ({ ...h, source: "local" }));

  let liveList = [];
  if (cleanCity.length >= 2) {
    const cacheKey = `${cleanCity.toLowerCase()}|${cleanQuery.toLowerCase()}`;
    if (state.hospitalCache.has(cacheKey)) {
      liveList = state.hospitalCache.get(cacheKey);
    } else {
      try {
        const controller = new AbortController();
        const timer = setTimeout(() => controller.abort(), 2800);
        const searchQ = cleanQuery
          ? `${cleanQuery} hospital in ${cleanCity}, India`
          : `hospital in ${cleanCity}, India`;
        const url = `https://nominatim.openstreetmap.org/search?format=jsonv2&limit=10&countrycodes=in&q=${encodeURIComponent(searchQ)}`;
        const resp = await fetch(url, { headers: { Accept: "application/json" }, signal: controller.signal });
        clearTimeout(timer);
        if (resp.ok) {
          const rows = await resp.json();
          liveList = (Array.isArray(rows) ? rows : [])
            .map((r) => {
              const parts = String(r.display_name || "").split(",").map((s) => s.trim());
              return {
                name: r.name || parts[0] || "",
                locality: parts[1] && !parts[1].toLowerCase().includes(cleanCity.toLowerCase()) ? parts[1] : "",
                lat: Number(r.lat),
                lng: Number(r.lon),
                source: "nominatim"
              };
            })
            .filter((item) => item.name && isWithinIndia(item.lat, item.lng));
          state.hospitalCache.set(cacheKey, liveList);
        }
      } catch {
        // fallback to local list
      }
    }
  }

  const merged = [];
  const seen = new Set();
  const qLower = cleanQuery.toLowerCase();

  [...localList, ...liveList].forEach((h) => {
    const key = h.name.toLowerCase().replace(/[^a-z0-9]/g, "");
    if (!key || seen.has(key)) return;
    if (qLower && !h.name.toLowerCase().includes(qLower) && !(h.locality || "").toLowerCase().includes(qLower)) {
      return;
    }
    seen.add(key);
    let distKm = null;
    if (state.userGeo && isWithinIndia(h.lat, h.lng)) {
      distKm = haversineKm([state.userGeo.lat, state.userGeo.lng], [h.lat, h.lng]);
    }
    merged.push({ ...h, distKm });
  });

  if (state.userGeo) {
    merged.sort((a, b) => (a.distKm ?? 9999) - (b.distKm ?? 9999));
  }
  return merged;
}

function getOrCreateDropdown(inputEl) {
  const wrap = inputEl.closest(".autocomplete-wrap");
  if (!wrap) return null;
  let dd = wrap.querySelector(".ac-dropdown");
  if (!dd) {
    dd = document.createElement("div");
    dd.className = "ac-dropdown hidden";
    dd.setAttribute("role", "listbox");
    wrap.appendChild(dd);
  }
  return dd;
}

function closeAllAutocompletes(exceptEl = null) {
  document.querySelectorAll(".ac-dropdown").forEach((dd) => {
    if (!exceptEl || !dd.contains(exceptEl)) {
      dd.classList.add("hidden");
    }
  });
}

function attachSmartCityAutocomplete(cityInput) {
  const dd = getOrCreateDropdown(cityInput);
  if (!dd) return;
  let debounceTimer = null;

  const renderCityOptions = async () => {
    const q = cityInput.value.trim().toLowerCase();
    const rows = [];
    const seen = new Set();

    if (state.userGeo && state.userGeo.detectedCity) {
      const det = state.userGeo.detectedCity;
      if (!q || det.toLowerCase().includes(q)) {
        seen.add(det.toLowerCase());
        rows.push({ name: det, sub: "Detected from browser GPS", current: true });
      }
    }

    RECOMMENDED_CITIES.forEach((c) => {
      const match = !q
        || c.name.toLowerCase().includes(q)
        || (c.alt && c.alt.toLowerCase().includes(q))
        || c.state.toLowerCase().includes(q);
      if (match && !seen.has(c.name.toLowerCase())) {
        seen.add(c.name.toLowerCase());
        rows.push({ name: c.name, sub: c.alt ? `${c.alt} • ${c.state}` : c.state, current: false });
      }
    });

    if (q.length >= 2) {
      const liveCities = await fetchLiveCitiesNominatim(q);
      liveCities.forEach((lc) => {
        if (!seen.has(lc.name.toLowerCase())) {
          seen.add(lc.name.toLowerCase());
          rows.push({ name: lc.name, sub: lc.state || "India", current: false });
        }
      });
    }

    if (!rows.length) {
      dd.innerHTML = `<div class="ac-empty">Keep typing or enter custom city name.</div>`;
    } else {
      dd.innerHTML = `<div class="ac-section-label">Recommended Cities</div>` + rows.slice(0, 8).map((item) => `
        <button type="button" class="ac-item" data-city-val="${escapeHtml(item.name)}">
          <span class="ac-item-main">
            <span class="ac-item-title">${escapeHtml(item.name)}</span>
            <span class="ac-item-sub">${escapeHtml(item.sub)}</span>
          </span>
          ${item.current ? `<span class="ac-badge-current">&#128205; Current Location</span>` : ""}
        </button>
      `).join("");
    }
    dd.classList.remove("hidden");

    dd.querySelectorAll("[data-city-val]").forEach((btn) => {
      btn.addEventListener("mousedown", (e) => {
        e.preventDefault();
        const chosen = btn.dataset.cityVal;
        cityInput.value = chosen;
        dd.classList.add("hidden");
        const hospTargetId = cityInput.dataset.hospitalTarget;
        if (hospTargetId) {
          state.selectedHospitalCoords.delete(hospTargetId);
          fetchHospitalsForCity(chosen, "");
        }
      });
    });
  };

  cityInput.addEventListener("focus", async () => {
    closeAllAutocompletes(dd);
    await renderCityOptions();
    if (!state.geoAttempted) {
      const geo = await detectBrowserLocation(true);
      if (geo && geo.detectedCity && document.activeElement === cityInput) {
        renderCityOptions();
      }
    }
  });

  cityInput.addEventListener("input", () => {
    clearTimeout(debounceTimer);
    debounceTimer = setTimeout(renderCityOptions, 240);
  });
}

function attachSmartHospitalAutocomplete(hospInput) {
  const dd = getOrCreateDropdown(hospInput);
  if (!dd) return;
  let debounceTimer = null;

  const renderHospitalOptions = async () => {
    const cityInputId = hospInput.dataset.hospitalFor;
    const cityVal = cityInputId ? document.getElementById(cityInputId)?.value.trim() : "";
    const queryVal = hospInput.value.trim();

    if (!cityVal) {
      dd.innerHTML = `<div class="ac-empty">Select or enter a <strong>City</strong> first to see nearest hospitals &amp; blood banks.</div>`;
      dd.classList.remove("hidden");
      return;
    }

    dd.innerHTML = `<div class="ac-empty">Finding hospitals in ${escapeHtml(cityVal)}...</div>`;
    dd.classList.remove("hidden");

    const hospitals = await fetchHospitalsForCity(cityVal, queryVal);
    if (!hospitals.length) {
      dd.innerHTML = `<div class="ac-empty">No listed matches in ${escapeHtml(cityVal)}. You can type any custom hospital name.</div>`;
      return;
    }

    const headerText = state.userGeo
      ? `Nearest Hospitals in ${cityVal}`
      : `Hospitals & Blood Banks in ${cityVal}`;

    dd.innerHTML = `<div class="ac-section-label">${escapeHtml(headerText)}</div>` + hospitals.slice(0, 8).map((h, idx) => {
      const distBadge = h.distKm != null
        ? `<span class="ac-badge-dist ${idx === 0 ? "nearest" : ""}">${h.distKm.toFixed(1)} km away</span>`
        : "";
      return `
        <button type="button" class="ac-item"
          data-hosp-name="${escapeHtml(h.name)}"
          data-hosp-loc="${escapeHtml(h.locality || "")}"
          data-hosp-lat="${h.lat}"
          data-hosp-lng="${h.lng}">
          <span class="ac-item-main">
            <span class="ac-item-title">${escapeHtml(h.name)}</span>
            <span class="ac-item-sub">${escapeHtml(h.locality ? `${h.locality}, ${cityVal}` : cityVal)}</span>
          </span>
          ${distBadge}
        </button>
      `;
    }).join("");

    dd.querySelectorAll("[data-hosp-name]").forEach((btn) => {
      btn.addEventListener("mousedown", (e) => {
        e.preventDefault();
        const name = btn.dataset.hospName;
        const loc = btn.dataset.hospLoc;
        const lat = Number(btn.dataset.hospLat);
        const lng = Number(btn.dataset.hospLng);

        hospInput.value = name;
        if (isWithinIndia(lat, lng)) {
          state.selectedHospitalCoords.set(hospInput.id, { name, city: cityVal, lat, lng });
        }
        const locTargetId = hospInput.dataset.localityTarget;
        if (locTargetId && loc) {
          const locEl = document.getElementById(locTargetId);
          if (locEl && !locEl.value.trim()) {
            locEl.value = loc;
          }
        }
        dd.classList.add("hidden");
      });
    });
  };

  hospInput.addEventListener("focus", () => {
    closeAllAutocompletes(dd);
    renderHospitalOptions();
  });

  hospInput.addEventListener("input", () => {
    const sel = state.selectedHospitalCoords.get(hospInput.id);
    if (sel && sel.name !== hospInput.value.trim()) {
      state.selectedHospitalCoords.delete(hospInput.id);
    }
    clearTimeout(debounceTimer);
    debounceTimer = setTimeout(renderHospitalOptions, 260);
  });
}

function initSmartLocationAutocompletes() {
  document.querySelectorAll("[data-city-autocomplete]").forEach(attachSmartCityAutocomplete);
  document.querySelectorAll("[data-hospital-for]").forEach(attachSmartHospitalAutocomplete);

  document.querySelectorAll("[data-detect-city]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const targetId = btn.dataset.detectCity;
      const input = document.getElementById(targetId);
      if (!input) return;
      const origHtml = btn.innerHTML;
      btn.disabled = true;
      btn.textContent = "Locating...";
      const geo = await detectBrowserLocation(false);
      btn.disabled = false;
      btn.innerHTML = origHtml;

      if (geo && geo.detectedCity) {
        input.value = geo.detectedCity;
        const hospTargetId = input.dataset.hospitalTarget;
        if (hospTargetId) {
          state.selectedHospitalCoords.delete(hospTargetId);
          fetchHospitalsForCity(geo.detectedCity, "");
        }
        showToast(`Detected city: ${geo.detectedCity}`);
      }
    });
  });

  document.addEventListener("click", (e) => {
    if (!e.target.closest(".autocomplete-field")) {
      closeAllAutocompletes();
    }
  });
}

// Initialize on load
checkServerHealth();
restoreSessionOnLoad();
runGuestDonorSearch();
initSmartLocationAutocompletes();

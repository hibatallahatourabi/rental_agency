'use strict';
/* Car Rental Agency - single-page client. Talks to the Spring Boot REST API (JSON over a session cookie). */

const $ = (s, el = document) => el.querySelector(s);
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const money = n => (Number(n) || 0).toLocaleString('en-US', {minimumFractionDigits: 2, maximumFractionDigits: 2}) + ' MAD';
const pct = x => (x * 100).toFixed(1) + '%';
const today = () => new Date().toISOString().slice(0, 10);
const addDays = (iso, n) => { const d = new Date(iso + 'T00:00:00'); d.setDate(d.getDate() + n); return d.toISOString().slice(0, 10); };
const LABEL = {AVAILABLE:'Available', RENTED:'Rented', MAINTENANCE:'Maintenance', CONFIRMED:'Confirmed', PICKED_UP:'Picked up',
  COMPLETED:'Completed', CANCELLED:'Cancelled', LOW:'Low', MEDIUM:'Medium', HIGH:'High'};
const badge = (st, extra = '') => `<span class="badge st-${esc(st)} ${extra}">${esc(LABEL[st] || st)}</span>`;
const lateBadge = () => '<span class="badge late">Late</span>';
const titleCase = s => s.charAt(0) + s.slice(1).toLowerCase();

let me = null, current = null;
const cache = {vehicles: {}, reservations: {}, rentals: {}, users: {}, cats: {}, equip: {}};
let filters = {};

async function api(method, url, body) {
  const res = await fetch(url, {method, credentials: 'same-origin',
    headers: {'Content-Type': 'application/json'}, body: body === undefined ? undefined : JSON.stringify(body)});
  if (res.status === 204) return null;
  let data = null;
  try { data = await res.json(); } catch (e) { /* no body */ }
  if (!res.ok) {
    const err = new Error((data && data.message) || res.statusText || 'Request failed');
    err.errors = data && data.errors; err.status = res.status;
    throw err;
  }
  return data;
}
const get = url => api('GET', url);

function toast(msg, bad) {
  const t = $('#toast'); t.textContent = msg; t.className = 'show' + (bad ? ' bad' : '');
  clearTimeout(toast.h); toast.h = setTimeout(() => t.className = '', 3500);
}

/* ---------- generic helpers: tables, dialogs, forms ---------- */
function table(cols, rows, empty = 'Nothing here yet.', rowCls) {
  if (!rows.length) return `<p class="empty">${esc(empty)}</p>`;
  const head = cols.map(c => `<th class="${c.num ? 'num' : ''}">${c.h}</th>`).join('');
  const body = rows.map(r => `<tr class="${rowCls ? rowCls(r) : ''}">` +
    cols.map(c => `<td class="${c.num ? 'num' : ''} ${c.cls || ''}">${c.f(r)}</td>`).join('') + '</tr>').join('');
  return `<div class="tablewrap"><table><thead><tr>${head}</tr></thead><tbody>${body}</tbody></table></div>`;
}
const header = (title, sub, actionHtml = '') =>
  `<div class="head"><div><h2>${esc(title)}</h2><p>${esc(sub)}</p></div><div>${actionHtml}</div></div>`;

function showInfo(title, html) {
  const dlg = $('#dlg');
  dlg.innerHTML = `<div class="dinfo"><h3>${esc(title)}</h3>${html}<div class="row end"><button data-close>Close</button></div></div>`;
  dlg.showModal();
}
document.addEventListener('click', e => { if (e.target.closest('[data-close]')) $('#dlg').close(); });

function fieldHtml(f, v) {
  const val = v ?? f.value ?? '';
  const req = f.required === false ? '' : 'required';
  let input;
  if (f.type === 'select') {
    input = `<select name="${f.name}">${f.options.map(o => `<option value="${esc(o[0])}" ${String(o[0]) === String(val) ? 'selected' : ''}>${esc(o[1])}</option>`).join('')}</select>`;
  } else if (f.type === 'checks') {
    const chosen = new Set((v || []).map(String));
    input = `<div class="checks">${f.options.map(o => `<label><input type="checkbox" name="${f.name}" value="${esc(o[0])}" ${chosen.has(String(o[0])) ? 'checked' : ''}>${esc(o[1])}</label>`).join('') || '<span class="muted">None available</span>'}</div>`;
  } else if (f.type === 'checkbox') {
    input = `<span class="inline"><input type="checkbox" name="${f.name}" ${val === true || val === '' && f.value ? 'checked' : ''}></span>`;
  } else {
    input = `<input name="${f.name}" type="${f.type || 'text'}" value="${esc(val)}" ${f.step ? `step="${f.step}"` : ''} ${f.min !== undefined ? `min="${f.min}"` : ''} ${f.max !== undefined ? `max="${f.max}"` : ''} ${req} ${f.type === 'password' ? 'autocomplete="new-password"' : ''}>`;
  }
  return `<label class="${f.full ? 'full' : ''}">${esc(f.label)}${input}<span class="ferr" data-err="${f.name}"></span></label>`;
}
function collect(form, fields) {
  const out = {};
  for (const f of fields) {
    if (f.type === 'checks') out[f.name] = [...form.querySelectorAll(`[name="${f.name}"]:checked`)].map(i => Number(i.value));
    else if (f.type === 'checkbox') out[f.name] = form.elements[f.name].checked;
    else {
      const raw = form.elements[f.name].value.trim();
      out[f.name] = raw === '' ? null : (f.type === 'number' || f.num) ? Number(raw) : raw;
    }
  }
  return out;
}
function openForm({title, fields, values = {}, submitLabel = 'Save', onSubmit, note}) {
  const dlg = $('#dlg');
  dlg.innerHTML = `<form class="dform" novalidate><h3>${esc(title)}</h3>${note ? `<p class="note">${esc(note)}</p>` : ''}
    <div class="fields">${fields.map(f => fieldHtml(f, values[f.name])).join('')}</div><p class="err" id="formErr"></p>
    <div class="row end"><button type="button" class="ghost" data-close>Cancel</button><button type="submit" class="primary">${esc(submitLabel)}</button></div></form>`;
  const form = $('form', dlg);
  form.onsubmit = async e => {
    e.preventDefault();
    form.querySelectorAll('.ferr').forEach(x => x.textContent = ''); $('#formErr').textContent = '';
    try { await onSubmit(collect(form, fields)); dlg.close(); }
    catch (err) {
      $('#formErr').textContent = err.message;
      Object.entries(err.errors || {}).forEach(([k, m]) => { const el = form.querySelector(`[data-err="${k}"]`); if (el) el.textContent = m; });
    }
  };
  dlg.showModal();
}
const reload = () => show(current);

/* ---------- menus per role ---------- */
const MENUS = {
  CUSTOMER: [['vehicles', 'Book a vehicle'], ['myres', 'My reservations'], ['myinv', 'My invoices']],
  AGENT: [['pickups', 'Pick-ups'], ['active', 'Rentals in progress'], ['history', 'Rentals I handled'], ['fleet', 'Fleet']],
  ADMIN: [['dash', 'Revenue'], ['pickups', 'Pick-ups'], ['active', 'Rentals in progress'], ['all', 'All rentals'], ['fleet', 'Fleet'],
          ['users', 'Users'], ['cats', 'Categories'], ['equip', 'Equipment'], ['settings', 'Settings'], ['ml', 'Late-return model']]
};

/* ---------- views ---------- */
const VIEWS = {};

// ===== CUSTOMER =====
VIEWS.vehicles = async () => {
  const [cats] = await Promise.all([get('/api/categories')]);
  const f = filters;
  const q = new URLSearchParams(Object.entries(f).filter(([, v]) => v));
  const list = await get('/api/vehicles' + (q.toString() ? '?' + q : ''));
  list.forEach(v => cache.vehicles[v.id] = v);
  const opt = (arr, sel) => arr.map(o => `<option value="${esc(o[0])}" ${String(o[0]) === String(sel || '') ? 'selected' : ''}>${esc(o[1])}</option>`).join('');
  $('#main').innerHTML = header('Book a vehicle', 'Filter by period to see only the cars that are free on every day of your trip.') +
    `<form id="filterForm" class="panel filters">
      <label>Pick-up<input type="date" name="from" value="${esc(f.from || '')}" min="${today()}"></label>
      <label>Return<input type="date" name="to" value="${esc(f.to || '')}" min="${today()}"></label>
      <label>Category<select name="categoryId"><option value="">Any</option>${opt(cats.map(c => [c.id, c.name]), f.categoryId)}</select></label>
      <label>Fuel<select name="fuelType"><option value="">Any</option>${opt(['PETROL', 'DIESEL', 'HYBRID', 'ELECTRIC'].map(x => [x, titleCase(x)]), f.fuelType)}</select></label>
      <label>Gearbox<select name="gearbox"><option value="">Any</option>${opt(['MANUAL', 'AUTOMATIC'].map(x => [x, titleCase(x)]), f.gearbox)}</select></label>
      <label>Min price<input type="number" name="minPrice" min="0" value="${esc(f.minPrice || '')}"></label>
      <label>Max price<input type="number" name="maxPrice" min="0" value="${esc(f.maxPrice || '')}"></label>
      <button class="primary" type="submit">Search</button></form>
      <p class="err" id="filterErr"></p>` +
    (list.length ? `<div class="grid">${list.map(v => `<article class="vcard"><img src="${esc(v.photoUrl || '/img/car.svg')}" alt="${esc(v.brand + ' ' + v.model)}">
      <div class="vbody"><h3>${esc(v.brand)} ${esc(v.model)}</h3>
      <p class="muted">${esc(v.categoryName)}, ${esc(v.fuelType.toLowerCase())}, ${esc(v.gearbox.toLowerCase())}, ${v.seats} seats</p>
      <div class="vfoot"><strong>${money(v.dailyRate)}</strong><span class="muted">per day</span>${badge(v.status)}
      <button class="primary" data-act="book" data-id="${v.id}" ${v.status === 'MAINTENANCE' ? 'disabled' : ''}>Book</button></div></div></article>`).join('')}</div>`
      : '<p class="empty">No vehicle matches these filters. Try other dates or remove a filter.</p>');
  $('#filterForm').onsubmit = async e => {
    e.preventDefault();
    filters = Object.fromEntries(new FormData(e.target).entries());
    try { await VIEWS.vehicles(); } catch (err) { toast(err.message, true); }
  };
};
VIEWS.myres = async () => {
  const rows = await get('/api/reservations/mine');
  rows.forEach(r => cache.reservations[r.id] = r);
  $('#main').innerHTML = header('My reservations', 'Your bookings and their status.') + table([
    {h: 'Vehicle', f: r => esc(r.vehicleLabel)},
    {h: 'Pick-up', f: r => esc(r.startDate)}, {h: 'Return', f: r => esc(r.endDate)},
    {h: 'Equipment', f: r => esc(r.equipments.map(e => e.name).join(', ') || 'None')},
    {h: 'Status', f: r => badge(r.status)},
    {h: '', cls: 'actions', f: r => r.status === 'CONFIRMED' ? `<button class="sm danger" data-act="cancelRes" data-id="${r.id}">Cancel</button>` : ''}
  ], rows, 'You have no reservation yet. Go to "Book a vehicle".');
};
VIEWS.myinv = async () => {
  const rows = await get('/api/invoices/mine');
  $('#main').innerHTML = header('My invoices', 'Issued when you return the vehicle.') + table([
    {h: 'Date', f: r => esc(r.issuedAt.slice(0, 10))}, {h: 'Vehicle', f: r => esc(r.vehicleLabel)},
    {h: 'Days', num: 1, f: r => r.rentalDays}, {h: 'Rental', num: 1, f: r => money(r.rentalAmount)},
    {h: 'Equipment', num: 1, f: r => money(r.equipmentAmount)},
    {h: 'Late fees', num: 1, f: r => r.lateDays ? `${money(r.lateFees)} (${r.lateDays} d)` : '-'},
    {h: 'VAT', num: 1, f: r => money(r.vatAmount)}, {h: 'Total', num: 1, f: r => `<strong>${money(r.total)}</strong>`}
  ], rows, 'No invoice yet.');
};

// ===== AGENT / ADMIN: counter =====
VIEWS.pickups = async () => {
  const rows = await get('/api/reservations?status=CONFIRMED');
  rows.forEach(r => cache.reservations[r.id] = r);
  $('#main').innerHTML = header('Pick-ups', 'Confirmed reservations waiting at the counter. Check the predicted late-return risk before handing over the keys.') + table([
    {h: 'Customer', f: r => esc(r.customerName)}, {h: 'Vehicle', f: r => esc(r.vehicleLabel)},
    {h: 'Pick-up', f: r => esc(r.startDate)}, {h: 'Return', f: r => esc(r.endDate)},
    {h: 'Equipment', f: r => esc(r.equipments.map(e => e.name).join(', ') || 'None')},
    {h: '', cls: 'actions', f: r => `<button class="sm" data-act="risk" data-id="${r.id}">Late-return risk</button>
      <button class="sm primary" data-act="pickup" data-id="${r.id}">Pick up</button>
      <button class="sm danger" data-act="cancelRes" data-id="${r.id}">Cancel</button>`}
  ], rows, 'No reservation waiting for pick-up.');
};
const rentalCols = withAction => [
  {h: 'Customer', f: r => esc(r.customerName)}, {h: 'Vehicle', f: r => esc(r.vehicleLabel)}, {h: 'Agent', f: r => esc(r.agentName)},
  {h: 'Picked up', f: r => esc(r.pickupDate)}, {h: 'Planned return', f: r => esc(r.plannedReturnDate)},
  {h: 'Returned', f: r => r.returnDate ? esc(r.returnDate) : '<span class="muted">still out</span>'},
  {h: 'Km', num: 1, f: r => r.returnMileage != null ? (r.returnMileage - r.pickupMileage) : '-'},
  {h: 'State', f: r => r.late ? lateBadge() : (r.open ? badge('RENTED') : badge('COMPLETED'))},
  ...(withAction ? [{h: '', cls: 'actions', f: r => `<button class="sm primary" data-act="return" data-id="${r.id}">Record return</button>`}] : [])
];
VIEWS.active = async () => {
  const rows = await get('/api/rentals/active');
  rows.forEach(r => cache.rentals[r.id] = r);
  $('#main').innerHTML = header('Rentals in progress', 'Vehicles currently out. Late ones are highlighted in red.') +
    table(rentalCols(true), rows, 'No vehicle is out right now.', r => r.late ? 'late' : '');
};
VIEWS.history = async () => {
  const rows = await get('/api/rentals/mine');
  $('#main').innerHTML = header('Rentals I handled', 'Your most recent 300 pick-ups.') +
    table(rentalCols(false), rows, 'You have not handled any rental yet.', r => r.late ? 'late' : '');
};
VIEWS.all = async () => {
  const rows = await get('/api/rentals');
  $('#main').innerHTML = header('All rentals', 'The 300 most recent rentals of the agency.') +
    table(rentalCols(false), rows, 'No rental yet.', r => r.late ? 'late' : '');
};

// ===== FLEET =====
VIEWS.fleet = async () => {
  const [rows, cats] = await Promise.all([get('/api/vehicles'), get('/api/categories')]);
  cache.cats = Object.fromEntries(cats.map(c => [c.id, c]));
  rows.forEach(v => cache.vehicles[v.id] = v);
  $('#main').innerHTML = header('Fleet', `${rows.length} vehicles. Status follows the rental cycle; only maintenance is set by hand.`,
    '<button class="primary" data-act="addVehicle">Add vehicle</button>') + table([
    {h: '', f: v => `<img class="thumb" src="${esc(v.photoUrl || '/img/car.svg')}" alt="">`},
    {h: 'Vehicle', f: v => `<strong>${esc(v.brand)} ${esc(v.model)}</strong>`}, {h: 'Plate', f: v => esc(v.licencePlate)},
    {h: 'Category', f: v => esc(v.categoryName)},
    {h: 'Fuel / gearbox', f: v => esc(titleCase(v.fuelType) + ', ' + v.gearbox.toLowerCase())},
    {h: 'Rate', num: 1, f: v => money(v.dailyRate)}, {h: 'Km', num: 1, f: v => v.mileage.toLocaleString('en-US')},
    {h: 'Status', f: v => badge(v.status)},
    {h: '', cls: 'actions', f: v => `<button class="sm" data-act="editVehicle" data-id="${v.id}">Edit</button>
      <button class="sm" data-act="maint" data-id="${v.id}">Maintenance</button>
      <button class="sm danger" data-act="delVehicle" data-id="${v.id}">Delete</button>`}
  ], rows);
};
const vehicleFields = () => [
  {name: 'brand', label: 'Brand'}, {name: 'model', label: 'Model'}, {name: 'licencePlate', label: 'Licence plate'},
  {name: 'categoryId', label: 'Category', type: 'select', num: true, options: Object.values(cache.cats).map(c => [c.id, c.name])},
  {name: 'fuelType', label: 'Fuel', type: 'select', options: ['PETROL', 'DIESEL', 'HYBRID', 'ELECTRIC'].map(x => [x, titleCase(x)])},
  {name: 'gearbox', label: 'Gearbox', type: 'select', options: ['MANUAL', 'AUTOMATIC'].map(x => [x, titleCase(x)])},
  {name: 'seats', label: 'Seats', type: 'number', min: 1, max: 9}, {name: 'dailyRate', label: 'Daily rate (MAD)', type: 'number', step: '0.01', min: 0},
  {name: 'mileage', label: 'Mileage (km)', type: 'number', min: 0}, {name: 'photoUrl', label: 'Photo URL (optional)', required: false}
];

// ===== ADMIN =====
VIEWS.dash = async () => {
  const s = await get('/api/stats/revenue');
  const bars = m => {
    const max = Math.max(1, ...Object.values(m).map(Number));
    return `<div class="bars">${Object.entries(m).map(([k, v]) => `<div class="bar"><span>${esc(k)}</span><i style="width:${(Number(v) / max * 100).toFixed(1)}%"></i><span>${money(v)}</span></div>`).join('')}</div>`;
  };
  $('#main').innerHTML = header('Revenue', 'Invoiced revenue (VAT included).') +
    `<div class="stats"><div class="stat"><b>${money(s.totalRevenue)}</b><span class="muted">total revenue</span></div>
      <div class="stat"><b>${s.invoiceCount}</b><span class="muted">invoices</span></div></div>
     <div class="two"><div class="panel"><h3>Per category</h3>${bars(s.byCategory)}</div>
     <div class="panel"><h3>Per month</h3>${bars(s.byMonth)}</div></div>`;
};
VIEWS.users = async () => {
  const rows = await get('/api/users');
  rows.forEach(u => cache.users[u.id] = u);
  $('#main').innerHTML = header('Users', 'Customers, agents and administrators.', '<button class="primary" data-act="addUser">Add user</button>') + table([
    {h: 'Name', f: u => esc(u.fullName)}, {h: 'Username', f: u => esc(u.username)}, {h: 'Email', f: u => esc(u.email)},
    {h: 'Role', f: u => esc(titleCase(u.role))}, {h: 'Active', f: u => u.enabled ? 'Yes' : '<span class="badge st-CANCELLED">Disabled</span>'},
    {h: '', cls: 'actions', f: u => `<button class="sm" data-act="editUser" data-id="${u.id}">Edit</button><button class="sm danger" data-act="delUser" data-id="${u.id}">Delete</button>`}
  ], rows);
};
const userFields = editing => [
  {name: 'fullName', label: 'Full name'}, {name: 'username', label: 'Username'}, {name: 'email', label: 'Email', type: 'email'},
  {name: 'password', label: editing ? 'New password (leave empty to keep)' : 'Password', type: 'password', required: !editing},
  {name: 'role', label: 'Role', type: 'select', options: ['CUSTOMER', 'AGENT', 'ADMIN'].map(x => [x, titleCase(x)])},
  {name: 'enabled', label: 'Account active', type: 'checkbox', value: true}
];
VIEWS.cats = async () => {
  const rows = await get('/api/categories');
  rows.forEach(c => cache.cats[c.id] = c);
  $('#main').innerHTML = header('Vehicle categories', 'Used to group the fleet and to report revenue.', '<button class="primary" data-act="addCat">Add category</button>') + table([
    {h: 'Name', f: c => `<strong>${esc(c.name)}</strong>`}, {h: 'Description', f: c => esc(c.description || '')},
    {h: '', cls: 'actions', f: c => `<button class="sm" data-act="editCat" data-id="${c.id}">Edit</button><button class="sm danger" data-act="delCat" data-id="${c.id}">Delete</button>`}
  ], rows);
};
VIEWS.equip = async () => {
  const rows = await get('/api/equipment');
  rows.forEach(e => cache.equip[e.id] = e);
  $('#main').innerHTML = header('Optional equipment', 'Each item has its own daily price and can be added to a reservation.', '<button class="primary" data-act="addEquip">Add equipment</button>') + table([
    {h: 'Name', f: e => `<strong>${esc(e.name)}</strong>`}, {h: 'Price per day', num: 1, f: e => money(e.dailyPrice)},
    {h: '', cls: 'actions', f: e => `<button class="sm" data-act="editEquip" data-id="${e.id}">Edit</button><button class="sm danger" data-act="delEquip" data-id="${e.id}">Delete</button>`}
  ], rows);
};
const equipFields = [{name: 'name', label: 'Name'}, {name: 'dailyPrice', label: 'Price per day (MAD)', type: 'number', step: '0.01', min: 0}];
const catFields = [{name: 'name', label: 'Name'}, {name: 'description', label: 'Description', required: false, full: true}];

VIEWS.settings = async () => {
  const s = await get('/api/settings');
  $('#main').innerHTML = header('Settings', 'Global rates used by every invoice from now on.') +
    `<form id="setForm" class="panel stack" style="max-width:420px">
      <label>VAT rate (%)<input name="vat" type="number" step="0.01" min="0" max="100" value="${(s.vatRate * 100).toFixed(2)}" required></label>
      <label>Late-fee rate (daily rate multiplier per late day)<input name="late" type="number" step="0.01" min="0" value="${Number(s.lateFeeRate).toFixed(2)}" required></label>
      <p class="hint">Example: 1.50 means each late day costs 1.5 times the daily rate.</p>
      <p class="err" id="setErr"></p><button class="primary" type="submit">Save settings</button></form>`;
  $('#setForm').onsubmit = async e => {
    e.preventDefault();
    try {
      await api('PUT', '/api/settings', {vatRate: Number(e.target.vat.value) / 100, lateFeeRate: Number(e.target.late.value)});
      toast('Settings saved'); $('#setErr').textContent = '';
    } catch (err) { $('#setErr').textContent = err.message; }
  };
};

VIEWS.ml = async () => {
  const m = await get('/api/ml/metrics');
  const retrainBtn = '<button class="primary" data-act="retrain">Retrain model</button>';
  if (!m) { $('#main').innerHTML = header('Late-return model', 'No model yet.', retrainBtn) + '<p class="empty">The model has not been trained. Click "Retrain model" (needs at least 100 completed rentals).</p>'; return; }
  const row = (label, a, b, fmt = pct) => `<tr><td>${label}</td><td class="num"><strong>${fmt(a)}</strong></td><td class="num">${fmt(b)}</td></tr>`;
  const weights = Object.entries(m.featureWeights).sort((x, y) => Math.abs(y[1]) - Math.abs(x[1]));
  const maxW = Math.max(...weights.map(w => Math.abs(w[1])), 0.001);
  $('#main').innerHTML = header('Late-return model', `${m.task}. Used by agents at pick-up (as a prediction, not a fact).`, retrainBtn) +
    `<div class="two"><div class="panel"><h3>Evaluation on unseen data</h3>
      <p class="muted">${esc(m.model)}, trained ${esc(m.trainedAt.replace('T', ' ').slice(0, 16))}. Train set ${m.trainSize} rentals, test set ${m.testSize} rentals (${pct(m.lateRateTest)} of them were late).</p>
      <div class="tablewrap"><table><thead><tr><th>Metric (late = positive class)</th><th class="num">Model</th><th class="num">Baseline: ${esc(m.baseline.toLowerCase())}</th></tr></thead><tbody>
      ${row('Accuracy', m.accuracy, m.baselineAccuracy)}${row('Precision', m.precision, 0)}${row('Recall', m.recall, 0)}
      ${row('F1 score', m.f1, m.baselineF1)}${row('AUC', m.auc, m.baselineAuc, x => x.toFixed(3))}</tbody></table></div>
      <p class="hint">Decision threshold ${m.threshold.toFixed(2)} (chosen on the training set to maximise F1).</p></div>
     <div class="panel"><h3>What the model learned</h3><p class="muted">Standardised weights: positive pushes towards a late return.</p>
      <div class="bars">${weights.map(([k, v]) => `<div class="bar"><span title="${esc(k)}">${esc(k.replace('category:', ''))}</span><i style="width:${(Math.abs(v) / maxW * 100).toFixed(1)}%;background:${v >= 0 ? 'var(--bad)' : 'var(--ok)'}"></i><span>${v >= 0 ? '+' : ''}${v.toFixed(2)}</span></div>`).join('')}</div></div></div>`;
};

/* ---------- actions (buttons with data-act) ---------- */
const actions = {
  book(id) {
    const v = cache.vehicles[id];
    openForm({title: `Book ${v.brand} ${v.model}`, submitLabel: 'Confirm reservation',
      note: `${money(v.dailyRate)} per day. The booking is refused if the car is not free on every day of the period.`,
      fields: [{name: 'startDate', label: 'Pick-up date', type: 'date', min: today()}, {name: 'endDate', label: 'Return date', type: 'date', min: today()},
        {name: 'equipmentIds', label: 'Optional equipment', type: 'checks', full: true, options: Object.values(cache.equip).map(e => [e.id, `${e.name} (${money(e.dailyPrice)}/day)`])}],
      values: {startDate: filters.from || today(), endDate: filters.to || addDays(today(), 3)},
      onSubmit: async d => { await api('POST', '/api/reservations', {vehicleId: id, ...d}); toast('Reservation confirmed'); show('myres'); }});
  },
  async cancelRes(id) {
    if (!confirm('Cancel this reservation?')) return;
    await api('PUT', `/api/reservations/${id}/cancel`); toast('Reservation cancelled'); reload();
  },
  async risk(id) {
    const r = await get(`/api/ml/late-risk/${id}`), res = cache.reservations[id];
    showInfo('Late-return risk', `<p><span class="badge pred">Prediction</span> for ${esc(res.customerName)}, ${esc(res.vehicleLabel)}</p>
      <p style="font-size:1.4rem;margin:.4rem 0"><span class="badge lvl-${esc(r.level)}">${esc(LABEL[r.level])} risk</span> &nbsp; ${pct(r.probability)} estimated chance of a late return</p>
      ${r.reasons.length ? `<p class="muted">Main factors:</p><ul>${r.reasons.map(x => `<li>${esc(x)}</li>`).join('')}</ul>` : ''}
      <p class="hint">Estimate from the agency's own rental history. It supports your decision (deposit, reminder); it is not a certainty.</p>`);
  },
  pickup(id) {
    const r = cache.reservations[id];
    openForm({title: `Pick-up: ${r.vehicleLabel}`, submitLabel: 'Create rental contract', note: `Customer: ${r.customerName}. Planned return ${r.endDate}.`,
      fields: [{name: 'mileage', label: 'Mileage at departure (km)', type: 'number', min: r.vehicleMileage}, {name: 'fuelLevel', label: 'Fuel level (%)', type: 'number', min: 0, max: 100}],
      values: {mileage: r.vehicleMileage, fuelLevel: 100},
      onSubmit: async d => { await api('POST', `/api/rentals/pickup/${id}`, d); toast('Rental started'); reload(); }});
  },
  return(id) {
    const r = cache.rentals[id];
    openForm({title: `Return: ${r.vehicleLabel}`, submitLabel: 'Close rental and invoice',
      note: `Picked up ${r.pickupDate} at ${r.pickupMileage} km, planned return ${r.plannedReturnDate}.`,
      fields: [{name: 'returnDate', label: 'Return date', type: 'date'}, {name: 'mileage', label: 'Mileage at return (km)', type: 'number', min: r.pickupMileage},
        {name: 'fuelLevel', label: 'Fuel level (%)', type: 'number', min: 0, max: 100}],
      values: {returnDate: today(), mileage: r.pickupMileage, fuelLevel: 50},
      onSubmit: async d => {
        const i = await api('POST', `/api/rentals/${id}/return`, d); reload();
        setTimeout(() => showInfo('Invoice', `<dl class="kv"><dt>Customer</dt><dd>${esc(i.customerName)}</dd><dt>Vehicle</dt><dd>${esc(i.vehicleLabel)}</dd>
          <dt>${i.rentalDays} day(s) x ${money(i.dailyRate)}</dt><dd>${money(i.rentalAmount)}</dd><dt>Equipment</dt><dd>${money(i.equipmentAmount)}</dd>
          <dt>Late fees (${i.lateDays} day(s))</dt><dd>${money(i.lateFees)}</dd><dt>VAT ${(i.vatRate * 100).toFixed(0)}%</dt><dd>${money(i.vatAmount)}</dd>
          <dt class="total">Total</dt><dd class="total">${money(i.total)}</dd></dl>`), 150);
      }});
  },
  addVehicle() {
    openForm({title: 'Add vehicle', fields: vehicleFields(), values: {fuelType: 'PETROL', gearbox: 'MANUAL', seats: 5},
      onSubmit: async d => { await api('POST', '/api/vehicles', d); toast('Vehicle added'); reload(); }});
  },
  editVehicle(id) {
    openForm({title: 'Edit vehicle', fields: vehicleFields(), values: cache.vehicles[id],
      onSubmit: async d => { await api('PUT', `/api/vehicles/${id}`, d); toast('Vehicle saved'); reload(); }});
  },
  async delVehicle(id) {
    if (!confirm('Delete this vehicle?')) return;
    await api('DELETE', `/api/vehicles/${id}`); toast('Vehicle deleted'); reload();
  },
  async maint(id) {
    const v = cache.vehicles[id], log = await get(`/api/vehicles/${id}/maintenance`);
    const btn = v.status === 'MAINTENANCE' ? `<button class="primary" data-act="endMaint" data-id="${id}">Back in service</button>`
      : `<button class="primary" data-act="startMaint" data-id="${id}" ${v.status === 'RENTED' ? 'disabled title="Vehicle is rented"' : ''}>Send to maintenance</button>`;
    showInfo(`Maintenance: ${v.brand} ${v.model}`, `<p>${badge(v.status)} ${btn}</p>` + table([
      {h: 'Date', f: m => esc(m.performedOn)}, {h: 'Type', f: m => esc(m.type)}, {h: 'Cost', num: 1, f: m => money(m.cost)}, {h: 'Km', num: 1, f: m => m.mileage}
    ], log, 'No maintenance recorded.'));
  },
  startMaint(id) {
    const v = cache.vehicles[id];
    openForm({title: 'Log a maintenance operation', submitLabel: 'Send to maintenance', note: 'The vehicle cannot be booked until it is back in service.',
      fields: [{name: 'performedOn', label: 'Date', type: 'date'}, {name: 'type', label: 'Type (oil change, brakes...)'},
        {name: 'cost', label: 'Cost (MAD)', type: 'number', step: '0.01', min: 0}, {name: 'mileage', label: 'Mileage (km)', type: 'number', min: 0}],
      values: {performedOn: today(), mileage: v.mileage, cost: 0},
      onSubmit: async d => { await api('POST', `/api/vehicles/${id}/maintenance`, d); toast('Vehicle under maintenance'); reload(); }});
  },
  async endMaint(id) { await api('POST', `/api/vehicles/${id}/maintenance/end`); $('#dlg').close(); toast('Vehicle back in service'); reload(); },

  addUser() { openForm({title: 'Add user', fields: userFields(false), values: {role: 'CUSTOMER', enabled: true},
    onSubmit: async d => { await api('POST', '/api/users', d); toast('User created'); reload(); }}); },
  editUser(id) { openForm({title: 'Edit user', fields: userFields(true), values: {...cache.users[id], password: ''},
    onSubmit: async d => { await api('PUT', `/api/users/${id}`, d); toast('User saved'); reload(); }}); },
  async delUser(id) { if (!confirm('Delete this user?')) return; await api('DELETE', `/api/users/${id}`); toast('User deleted'); reload(); },

  addCat() { openForm({title: 'Add category', fields: catFields, onSubmit: async d => { await api('POST', '/api/categories', d); toast('Category added'); reload(); }}); },
  editCat(id) { openForm({title: 'Edit category', fields: catFields, values: cache.cats[id], onSubmit: async d => { await api('PUT', `/api/categories/${id}`, d); toast('Category saved'); reload(); }}); },
  async delCat(id) { if (!confirm('Delete this category?')) return; await api('DELETE', `/api/categories/${id}`); toast('Category deleted'); reload(); },

  addEquip() { openForm({title: 'Add equipment', fields: equipFields, onSubmit: async d => { await api('POST', '/api/equipment', d); toast('Equipment added'); reload(); }}); },
  editEquip(id) { openForm({title: 'Edit equipment', fields: equipFields, values: cache.equip[id], onSubmit: async d => { await api('PUT', `/api/equipment/${id}`, d); toast('Equipment saved'); reload(); }}); },
  async delEquip(id) { if (!confirm('Delete this equipment?')) return; await api('DELETE', `/api/equipment/${id}`); toast('Equipment deleted'); reload(); },

  async retrain(id, btn) {
    btn.disabled = true; btn.textContent = 'Training...';
    try { await api('POST', '/api/ml/retrain'); toast('Model retrained and saved'); } finally { reload(); }
  }
};
document.addEventListener('click', async e => {
  const b = e.target.closest('[data-act]'); if (!b || !actions[b.dataset.act]) return;
  try { await actions[b.dataset.act](b.dataset.id ? Number(b.dataset.id) : null, b); } catch (err) { toast(err.message, true); }
});

/* ---------- shell ---------- */
async function show(key) {
  current = key;
  document.querySelectorAll('#nav button').forEach(b => b.classList.toggle('on', b.dataset.view === key));
  $('#main').innerHTML = '<p class="empty">Loading...</p>';
  try {
    if (key === 'vehicles') cache.equip = Object.fromEntries((await get('/api/equipment')).map(e => [e.id, e]));
    await VIEWS[key]();
  } catch (err) {
    if (err.status === 401) return showAuth();
    $('#main').innerHTML = `<p class="err">${esc(err.message)}</p>`;
  }
}
function startApp(user) {
  me = user;
  $('#auth').hidden = true; $('#app').hidden = false;
  $('#whoName').textContent = user.fullName; $('#whoRole').textContent = titleCase(user.role);
  const menu = MENUS[user.role];
  $('#nav').innerHTML = menu.map(([k, l]) => `<button data-view="${k}">${esc(l)}</button>`).join('');
  $('#nav').onclick = e => { const b = e.target.closest('[data-view]'); if (b) show(b.dataset.view); };
  show(menu[0][0]);
}
function showAuth() { me = null; $('#app').hidden = true; $('#auth').hidden = false; }

$('#tabLogin').onclick = () => { $('#loginForm').hidden = false; $('#registerForm').hidden = true; $('#tabLogin').classList.add('on'); $('#tabRegister').classList.remove('on'); };
$('#tabRegister').onclick = () => { $('#loginForm').hidden = true; $('#registerForm').hidden = false; $('#tabRegister').classList.add('on'); $('#tabLogin').classList.remove('on'); };
$('#loginForm').onsubmit = async e => {
  e.preventDefault(); $('#loginErr').textContent = '';
  try { startApp(await api('POST', '/api/auth/login', Object.fromEntries(new FormData(e.target).entries()))); e.target.reset(); }
  catch (err) { $('#loginErr').textContent = err.message; }
};
$('#registerForm').onsubmit = async e => {
  e.preventDefault(); $('#registerErr').textContent = '';
  e.target.querySelectorAll('.ferr').forEach(x => x.textContent = '');
  const d = Object.fromEntries(new FormData(e.target).entries());
  try {
    await api('POST', '/api/auth/register', d);
    startApp(await api('POST', '/api/auth/login', {username: d.username, password: d.password})); e.target.reset();
  } catch (err) {
    $('#registerErr').textContent = err.message;
    Object.entries(err.errors || {}).forEach(([k, m]) => { const el = e.target.querySelector(`[data-err="${k}"]`); if (el) el.textContent = m; });
  }
};
$('#logout').onclick = async () => { try { await api('POST', '/api/auth/logout'); } catch (e) { /* ignore */ } filters = {}; showAuth(); };

(async () => { try { startApp(await get('/api/auth/me')); } catch (e) { showAuth(); } })();

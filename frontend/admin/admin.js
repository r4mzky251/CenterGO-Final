const POLL_MS = 5000;
const DB_POLL_MS = 15000;

const EXPIRY_DAYS = 90;

const el = (id) => document.getElementById(id);

let busy = false;

let latest = {
  summary: {},
  medicines: [],
  restock: [],
  categories: [],
  announcements: [],
  movements: []
};

let currentView = 'overview';

const SESSION_KEY = 'centergo.console.session';
let session = null;

// The 25 barangay stations, and the one the inventory desk is looking at.
// An empty code means "All barangays": the totals of every station added up.
let stations = [];
let stationsRequest = null;
let stationCode = '';

const medFilter = { mode: 'all', query: '' };
const proFilter = { mode: 'all', query: '', station: 'all' };

let selected = new Set();

const editing = { medicine: null, announcement: null };

const ARM_MS = 6000;
let armed = null;
let armTimer = null;

const nf = new Intl.NumberFormat('en-PH');

function today() {
  const now = new Date();
  const pad = (value) => String(value).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

function daysUntil(date) {
  const then = Date.parse(`${date}T00:00:00`);
  return Number.isNaN(then) ? null : Math.round((then - Date.now()) / 86400000);
}

let toastTimer = null;

function say(message, state = 'ok') {
  let toast = el('consoleToast');
  if (!toast) {
    toast = document.createElement('p');
    toast.id = 'consoleToast';
    toast.className = 'console-toast';
    toast.setAttribute('role', 'status');
    toast.setAttribute('aria-live', 'polite');
    document.body.append(toast);
  }
  toast.textContent = message;
  toast.dataset.state = state;
  toast.hidden = false;

  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { toast.hidden = true; }, state === 'bad' ? 6000 : 4000);
}

function arm(button) {
  disarm();
  armed = { button, label: button.textContent };
  button.textContent = 'Confirm';
  button.classList.add('is-armed');
  armTimer = setTimeout(disarm, ARM_MS);
}

function disarm() {
  if (armTimer !== null) {
    clearTimeout(armTimer);
    armTimer = null;
  }
  if (armed && armed.button) {
    armed.button.textContent = armed.label;
    armed.button.classList.remove('is-armed');
  }
  armed = null;
}

function node(tag, className, text) {
  const element = document.createElement(tag);
  if (className) element.className = className;
  if (text !== undefined && text !== null) element.textContent = String(text);
  return element;
}

function statusBadge(item) {
  const map = {
    IN_STOCK: 'ok',
    LOW_STOCK: 'low',
    OUT_OF_STOCK: 'out'
  };
  return node('span', `badge ${map[item.status] || 'idle'}`, item.statusLabel || item.status);
}

// The /api/health answer names MySQL itself, so an operator can tell a
// database outage from a backend or network problem.
async function checkDatabase() {
  const chips = [el('gateDb')].filter(Boolean);
  if (!chips.length) return;

  let database = null;
  let note = '';
  try {
    const response = await fetch('/api/health', {
      headers: { Accept: 'application/json' },
      cache: 'no-store'
    });
    const payload = await response.json().catch(() => ({}));
    database = payload.database || null;
    if (!response.ok) note = payload.error || `HTTP ${response.status}`;
    else if (!payload.ok && !database) note = payload.error || 'The health check did not answer.';
  } catch (error) {
    note = error.message || 'The backend did not answer.';
  }

  if (database && database.connected === true) {
    const latency = typeof database.latencyMs === 'number' ? ` · ${database.latencyMs} ms` : '';
    for (const chip of chips) {
      chip.dataset.state = 'ok';
      chip.textContent = `Database online${latency}`;
      chip.title = database.target ? `MySQL ${database.target}` : 'MySQL is answering.';
    }
    return;
  }

  const why = (database && database.error) || note || 'MySQL did not answer.';
  for (const chip of chips) {
    chip.dataset.state = 'bad';
    chip.textContent = 'Database unreachable';
    chip.title = why;
  }
}

// The station picked in the toolbar, or null for "All barangays".
function currentStation() {
  for (const station of stations) {
    if (station.code === stationCode) return station;
  }
  return null;
}

function stationLabel() {
  const here = currentStation();
  return here ? here.name : 'All barangays';
}

// A barangay staff account is tied to one station, so its picker is locked.
function lockedStation() {
  if (!session || !session.account || !session.account.barangay) return null;
  for (const station of stations) {
    if (station.name === session.account.barangay) return station;
  }
  return null;
}

// Fills the station picker and both "station" chips from the API list.
function paintStations() {
  const select = el('medStation');
  if (!select) return;

  const locked = lockedStation();
  if (locked) stationCode = locked.code;
  else if (stationCode && !currentStation()) stationCode = '';

  const options = [];
  if (!locked) {
    const all = document.createElement('option');
    all.value = '';
    all.textContent = 'All barangays';
    options.push(all);
  }
  for (const station of stations) {
    const option = document.createElement('option');
    option.value = station.code;
    option.textContent = station.mainStation
      ? `${station.name} \u00b7 main station`
      : station.name;
    options.push(option);
  }
  select.replaceChildren(...options);
  select.value = stationCode;
  select.disabled = Boolean(locked);

  const label = stationLabel();
  el('ovStation').textContent = label;
  el('invStation').textContent = label;

  for (const button of [el('bulkRestock'), el('bulkDispense')]) {
    if (!button) continue;
    button.disabled = !currentStation();
    button.title = currentStation() ? '' : 'Pick a barangay station first';
  }

  paintAnnouncementStations();
  paintAnnouncementStationFilter();
}

// The announcement form and list each need the 25 stations.
function paintAnnouncementStations(selected) {
  const select = el('aStation');
  if (!select) return;
  const value = typeof selected === 'string' ? selected : select.value;
  const options = [];
  const all = document.createElement('option');
  all.value = '';
  all.textContent = 'All barangays (station-wide)';
  options.push(all);
  for (const station of stations) {
    const option = document.createElement('option');
    option.value = station.code;
    option.textContent = station.name;
    options.push(option);
  }
  select.replaceChildren(...options);
  select.value = value;
  select.disabled = false;
}

function paintAnnouncementStationFilter() {
  const select = el('proStation');
  if (!select) return;
  const value = proFilter.station;
  const options = [];
  const all = document.createElement('option');
  all.value = 'all';
  all.textContent = 'All stations';
  options.push(all);
  const network = document.createElement('option');
  network.value = 'network';
  network.textContent = 'Station-wide only';
  options.push(network);
  for (const station of stations) {
    const option = document.createElement('option');
    option.value = station.code;
    option.textContent = station.name;
    options.push(option);
  }
  select.replaceChildren(...options);
  select.value = value;
}

// The list is small and changes rarely, so it is fetched once per sign-in.
function loadStations() {
  if (stationsRequest) return stationsRequest;
  stationsRequest = fetch('/api/barangays', { headers: { Accept: 'application/json' } })
    .then((response) => {
      if (!response.ok) throw new Error(`HTTP ${response.status}`);
      return response.json();
    })
    .then((payload) => {
      stations = Array.isArray(payload.barangays) ? payload.barangays : [];
      paintStations();
    })
    .catch(() => {
      // The console still works; it just cannot pick a station yet.
      stationsRequest = null;
    });
  return stationsRequest;
}

async function api(path, options = {}) {
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
  if (session && session.token) headers.Authorization = `Bearer ${session.token}`;
  const response = await fetch(path, { ...options, headers });
  const payload = await response.json().catch(() => ({}));
  if (!response.ok) {
    const error = new Error(payload.error || `${response.status} ${response.statusText}`);
    error.status = response.status;
    if (response.status === 401) lockGate('Your session ended — sign in again.');
    throw error;
  }
  return payload;
}

async function act(button, path, body, describe, narrateTo) {
  const narrate = narrateTo || say;
  if (busy) return false;
  busy = true;
  setControlsDisabled(true);
  button?.setAttribute('aria-busy', 'true');
  let written = false;
  try {
    const result = await api(path, { method: 'POST', body: JSON.stringify(body || {}) });
    narrate(describe(result));
    written = true;
  } catch (error) {
    narrate(`Nothing changed — ${error.message}`, 'bad');
  } finally {
    busy = false;
    button?.removeAttribute('aria-busy');
    await load();
    setControlsDisabled(false);
  }
  return written;
}

// Counter buttons stay off while "All barangays" is showing: a stock change
// always belongs to one station.
const setControlsDisabled = (disabled) => [...document.querySelectorAll('button, input[type="checkbox"]')]
  .forEach((control) => {
    const noStation = control.dataset.needsStation === 'true' && !currentStation();
    control.disabled = disabled || noStation;
    if (control.disabled) control.setAttribute('aria-disabled', 'true');
    else control.removeAttribute('aria-disabled');
  });

function setView(name) {
  currentView = name;

  document.querySelectorAll('section.view').forEach((view) => {
    view.hidden = view.id !== `view-${name}`;
  });
  document.querySelectorAll('[data-view]').forEach((control) => {
    control.classList.toggle('is-active', control.dataset.view === name);
  });

  // The strip scrolls; bring the chosen tab into view and refresh its edge.
  const activeTab = document.querySelector(`.tabs [data-view="${name}"]`);
  if (activeTab) activeTab.scrollIntoView({ inline: 'nearest', block: 'nearest' });
  updateTabOverflow();

  if (name === 'accounts') loadAccounts();
  if (name === 'archive') loadArchive();
}

function renderFigures() {
  const summary = latest.summary;
  const line = el('figLine');
  line.replaceChildren(
    node('b', null, nf.format(summary.tracked ?? '—')), node('span', null, ' tracked · '),
    node('b', null, nf.format(summary.belowReorder ?? '—')), node('span', null, ' below reorder · '),
    node('b', null, nf.format(summary.outOfStock ?? '—')), node('span', null, ' out · '),
    node('b', null, nf.format(summary.unitsOnHand ?? '—')), node('span', null, ' units')
  );

  const health = latest.announcements;
  const proLine = el('proLine');
  proLine.replaceChildren(
    node('b', null, nf.format(health.length)), node('span', null, ' announcements · '),
    node('b', null, nf.format(health.filter((item) => item.pinned).length)), node('span', null, ' featured')
  );
}

let overviewSignature = '';

function renderOverview() {
  const summary = latest.summary;
  const signature = [stationCode, summary.tracked, summary.belowReorder, summary.outOfStock, summary.unitsOnHand,
    latest.restock.map((item) => `${item.code}:${item.stock}`).join(','),
    latest.categories.map((category) => `${category.name}:${(category.children || []).length}`).join(',')].join('|');
  if (signature === overviewSignature) return;
  overviewSignature = signature;

  el('ovLine').replaceChildren(
    node('b', null, nf.format(summary.tracked ?? '—')), node('span', null, ' tracked · '),
    node('b', null, nf.format(summary.belowReorder ?? '—')), node('span', null, ' below reorder · '),
    node('b', null, nf.format(summary.outOfStock ?? '—')), node('span', null, ' out · '),
    node('b', null, nf.format(summary.unitsOnHand ?? '—')), node('span', null, ' units')
  );

  const networkView = !currentStation();
  const cards = [
    ['Medicines tracked', summary.tracked],
    ['Below reorder level', summary.belowReorder],
    [networkView ? 'Out at 1+ stations' : 'Out of stock',
      networkView ? (summary.stationsOut ?? summary.outOfStock) : summary.outOfStock],
    ['Units on hand', summary.unitsOnHand]
  ];
  el('ovCards').replaceChildren(...cards.map(([label, value]) => {
    const card = document.createElement('div');
    card.append(node('dt', null, label), node('dd', null, nf.format(value ?? 0)));
    return card;
  }));

  el('ovRestockBadge').textContent = nf.format(latest.restock.length);
  const restock = el('ovRestock');
  restock.replaceChildren(...(latest.restock.length
    ? latest.restock.map((item) => {
      const line = document.createElement('li');
      line.className = 'is-clickable';
      line.tabIndex = 0;
      line.role = 'button';
      line.dataset.restockCode = item.code;
      if (networkView && item.worstStationCode) {
        line.dataset.restockStation = item.worstStationCode;
      }
      line.title = networkView && item.worstStationName
        ? `Open ${item.name} in Inventory at ${item.worstStationName}`
        : `Open ${item.name} in Inventory`;
      const top = node('div', 'line-top');
      top.append(node('span', 'line-name', item.name), statusBadge(item));
      const detail = networkView && typeof item.stationsOut === 'number'
        ? `${item.category} · ${item.form} · ${nf.format(item.stationsLow)} of 25 stations low`
          + (item.stationsOut > 0 ? ` (${nf.format(item.stationsOut)} out)` : '')
        : `${item.category} · ${item.form}`;
      const codeLine = networkView && item.worstStationName
        ? `${item.code} · ${nf.format(item.stock)} total · lowest at ${item.worstStationName} (${nf.format(item.worstStationStock)})`
        : `${item.code} · ${nf.format(item.stock)} on hand, reorder at ${nf.format(item.reorderLevel)}`;
      line.append(top,
        node('span', 'line-meta', detail),
        node('span', 'line-code', codeLine));
      return line;
    })
    : [node('li', 'empty', 'Every shelf is above its reorder level.')]));

  el('ovCategoryBadge').textContent = nf.format(latest.categories.length);
  const categories = el('ovCategory');
  categories.replaceChildren(...(latest.categories.length
    ? latest.categories.map((category) => {
      const forms = category.children || [];
      const units = forms.reduce((sum, form) => sum + (form.units || 0), 0);
      const line = document.createElement('li');
      const top = node('div', 'line-top');
      top.append(node('span', 'line-name', category.name),
        node('span', 'line-code', `${nf.format(units)} units`));
      line.append(top,
        node('span', 'line-meta', forms.map((form) => `${form.name} ${nf.format(form.units)}`).join(' · ')),
        node('span', 'line-code', `${forms.length} form${forms.length === 1 ? '' : 's'}`));
      return line;
    })
    : [node('li', 'empty', 'The shelves are empty.')]));
}

function counterCell(item) {
  const wrap = node('div', 'row-actions');
  const here = currentStation();

  const add = (label, className, action) => {
    const button = node('button', className, label);
    button.type = 'button';
    button.dataset.action = action;
    button.dataset.code = item.code;
    if (!here) {
      button.disabled = true;
      button.dataset.needsStation = 'true';
      button.title = 'Pick a barangay station first';
    }
    wrap.append(button);
  };
  add('Restock', 'btn small', 'restock');
  add('Dispense', 'btn small warn', 'dispense');

  const cell = node('td', 'counter-col');
  cell.append(wrap);
  return cell;
}

function medicineRow(item) {
  const row = document.createElement('tr');
  if (selected.has(item.code)) row.classList.add('is-selected');

  const checkCell = node('td', 'check-col');
  const check = document.createElement('input');
  check.type = 'checkbox';
  check.checked = selected.has(item.code);
  check.dataset.code = item.code;
  check.setAttribute('aria-label', `Select ${item.name}`);
  checkCell.append(check);
  row.append(checkCell);

  row.append(node('td', 'code', item.code));

  const name = node('td', 'col-name');
  const edit = node('button', 'name-btn');
  edit.type = 'button';
  edit.dataset.action = 'edit-medicine';
  edit.dataset.code = item.code;
  edit.title = `Edit ${item.name}`;
  edit.setAttribute('aria-label', `Edit ${item.name}`);
  edit.append(node('span', 'cell-main', item.name));
  edit.insertAdjacentHTML('beforeend',
    '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 20h4L19.5 8.5a2.1 2.1 0 0 0-3-3L5 17v3z"/><path d="M14.5 6.5l3 3"/></svg>');
  name.append(edit, node('div', 'cell-sub', `${item.form} · ${item.unit}`));
  row.append(name);

  row.append(node('td', null, item.category));

  const here = currentStation();
  const stock = node('td', 'mono');
  stock.append(node('b', null, nf.format(item.stock)),
    node('span', 'cell-sub', ` ${here ? 'here' : 'across 25 stations'} \u00b7 reorder ${nf.format(item.reorderLevel)}`));
  row.append(stock);

  const expiry = node('td', 'mono', item.expiry);
  const days = daysUntil(item.expiry);
  if (days !== null && days <= EXPIRY_DAYS) {
    expiry.classList.add('soon');
    expiry.append(node('span', 'cell-sub', days < 0 ? 'expired' : `${days}d left`));
  }
  row.append(expiry);

  const status = node('td');
  status.append(statusBadge(item));
  row.append(status);

  row.append(counterCell(item));
  return row;
}

let medicineSignature = '';

function medicineMatches(item) {
  if (medFilter.mode === 'in' && item.status !== 'IN_STOCK') return false;
  if (medFilter.mode === 'low' && item.status !== 'LOW_STOCK') return false;
  if (medFilter.mode === 'out' && item.status !== 'OUT_OF_STOCK') return false;
  if (medFilter.mode === 'soon') {
    const days = daysUntil(item.expiry);
    if (days === null || days > EXPIRY_DAYS) return false;
  }
  if (!medFilter.query) return true;
  return [item.code, item.name, item.category, item.form]
    .some((field) => String(field || '').toLowerCase().includes(medFilter.query));
}

function renderMedicines() {
  const rows = latest.medicines.filter(medicineMatches);

  const signature = `${stationCode}|${medFilter.mode}|${medFilter.query}|${rows.map((item) => [item.code, item.stock,
    item.reorderLevel, item.expiry, item.updatedAt].join(':')).join(',')}`;
  if (signature === medicineSignature) return;
  medicineSignature = signature;
  disarm();

  const body = el('medBody');
  body.replaceChildren();
  rows.forEach((item) => body.append(medicineRow(item)));
  el('medEmpty').hidden = rows.length > 0;
  el('medCheckAll').checked = rows.length > 0 && rows.every((item) => selected.has(item.code));
  renderBulk();
}

function renderBulk() {
  const bulk = el('medBulk');
  bulk.hidden = selected.size === 0;
  el('bulkCount').textContent = `${selected.size} selected \u00b7 ${stationLabel()}`;
  const here = currentStation();
  for (const button of [el('bulkRestock'), el('bulkDispense')]) {
    button.disabled = !here;
    button.title = here ? '' : 'Pick a barangay station first';
  }
}

let movementSignature = null;

function movementTime(iso) {
  const at = new Date(iso);
  return Number.isNaN(at.getTime())
    ? 'just now'
    : at.toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' });
}

function renderMovements() {
  const rows = latest.movements;
  const signature = rows.map((item) => `${item.code}:${item.delta}:${item.after}:${item.at}:${item.barangay}`).join('|');
  if (signature === movementSignature) return;
  movementSignature = signature;

  el('movesBadge').textContent = nf.format(rows.length);
  const list = el('movesList');
  if (!rows.length) {
    list.replaceChildren(node('li', 'empty',
      'Nothing has moved yet — restock or dispense a line and it shows up here.'));
    return;
  }

  list.replaceChildren(...rows.map((item) => {
    const restocked = item.delta > 0;
    const entry = node('li');
    const top = node('div', 'line-top');
    top.append(node('span', 'line-name', `${restocked ? '+' : '−'}${nf.format(Math.abs(item.delta))} · ${item.name}`));
    top.append(node('span', 'line-meta', movementTime(item.at)));
    entry.append(top);
    entry.append(node('span', 'line-meta',
      `${restocked ? 'Restocked' : 'Dispensed'}${item.barangay ? ` at ${item.barangay}` : ''}`
      + ` · now ${nf.format(item.after)} on hand`));
    entry.append(node('span', 'line-code', item.code));
    return entry;
  }));
}

function announcementMatches(item) {
  if (proFilter.mode === 'featured' && !item.pinned) return false;
  if (proFilter.mode === 'standard' && item.pinned) return false;
  if (proFilter.station === 'network' && item.barangayCode) return false;
  if (proFilter.station !== 'all' && proFilter.station !== 'network'
    && item.barangayCode !== proFilter.station) return false;
  if (!proFilter.query) return true;
  return [item.title, item.date, item.excerpt, item.barangay]
    .some((field) => String(field || '').toLowerCase().includes(proFilter.query));
}

function announcementRow(item) {
  const row = document.createElement('tr');

  row.append(node('td', 'code', item.date));

  const title = node('td', 'col-name');
  title.append(node('div', 'cell-main', item.title),
    node('div', 'cell-sub', item.excerpt || '—'));
  row.append(title);

  const station = node('td', 'mono');
  station.append(node('div', 'cell-main', item.barangay || 'All barangays'));
  if (item.barangayCode) station.append(node('div', 'cell-sub', item.barangayCode));
  row.append(station);

  const status = node('td');
  status.append(node('span', `badge ${item.pinned ? 'ok' : 'idle'}`,
    item.pinned ? 'Featured' : 'Published'));
  row.append(status);

  const actions = node('div', 'row-actions');
  const add = (label, className, action) => {
    const button = node('button', className, label);
    button.type = 'button';
    button.dataset.action = action;
    button.dataset.id = item.id;
    actions.append(button);
  };
  add(item.pinned ? 'Unfeature' : 'Feature', 'btn small', 'pin-announcement');
  add('Update', 'btn small ghost', 'edit-announcement');
  add('Delete', 'btn small danger', 'remove-announcement');

  const cell = node('td', 'counter-col');
  cell.append(actions);
  row.append(cell);
  return row;
}

let announcementSignature = '';

function renderAnnouncements() {
  const rows = latest.announcements.filter(announcementMatches);

  const signature = `${proFilter.mode}|${proFilter.query}|${proFilter.station}|${rows.map((item) => [item.id, item.title,
    item.date, item.image, item.pinned, item.barangayCode].join(':')).join(',')}`;
  if (signature === announcementSignature) return;
  announcementSignature = signature;
  disarm();

  const body = el('proBody');
  body.replaceChildren();
  rows.forEach((item) => body.append(announcementRow(item)));
  el('proEmpty').hidden = rows.length > 0;
}

function fillDatalists() {
  const unique = (values) => [...new Set(values.filter(Boolean))].sort();
  const options = (values) => unique(values).map((value) => {
    const option = document.createElement('option');
    option.value = value;
    return option;
  });
  el('categoryOptions').replaceChildren(...options(latest.medicines.map((item) => item.category)));
  el('formOptions').replaceChildren(...options(latest.medicines.map((item) => item.form)));
}

function openMedicineForm(item) {
  const here = currentStation();
  editing.medicine = item ? item.code : null;
  el('mFormTitle').textContent = item ? `Edit ${item.code}` : 'Add medicine';
  el('mFormNote').textContent = item
    ? 'Only the details are replaced — the code and every station\'s count stay as they are.'
    : here
      ? `A new line opens with its count at ${here.name}. The other 24 stations start at zero.`
      : 'A new line opens with its count at Barangay I, the main station. Pick a station first to open it somewhere else.';
  el('mName').value = item ? item.name : '';
  el('mCategory').value = item ? item.category : '';
  el('mForm').value = item ? item.form : '';
  el('mUnit').value = item ? item.unit : '';
  el('mStockLabel').textContent = here
    ? `On hand at ${here.name}`
    : item ? 'On hand across 25 stations' : 'On hand at Barangay I (main)';
  el('mStock').value = item ? item.stock : 0;
  el('mStock').disabled = Boolean(item);
  el('mReorder').value = item ? item.reorderLevel : 0;
  el('mExpiry').value = item ? item.expiry : '';
  el('mSave').textContent = item ? 'Save changes' : 'Add medicine';
  el('mRemove').hidden = !item;
  disarm();
  el('medicineForm').hidden = false;
  el('mName').focus();
}

function closeMedicineForm() {
  editing.medicine = null;
  el('medicineForm').hidden = true;
}

const stockForm = { code: null, mode: 'dispense' };

function openStockForm(item, mode) {
  const here = currentStation();
  if (!here) {
    say('Pick a barangay station first — each station keeps its own count.', 'bad');
    el('medStation').focus();
    return;
  }
  const restock = mode === 'restock';
  stockForm.code = item.code;
  stockForm.mode = mode;
  el('sFormTitle').textContent = restock ? 'Restock' : 'Dispense';
  el('sFormNote').textContent = restock
    ? `How many ${item.unit}s of ${item.name} came in? They are added to the ${nf.format(item.stock)} on hand at ${here.name}.`
    : `How many ${item.unit}s of ${item.name} went out? They are taken off the ${nf.format(item.stock)} on hand at ${here.name}.`;
  el('sQty').value = restock ? 10 : 1;
  if (restock) el('sQty').removeAttribute('max');
  else el('sQty').max = String(item.stock);
  el('sSave').textContent = restock ? 'Restock' : 'Dispense';
  el('sSave').className = restock ? 'btn primary' : 'btn warn';
  disarm();
  el('stockForm').hidden = false;
  el('sQty').focus();
  el('sQty').select();
}

function closeStockForm() {
  stockForm.code = null;
  el('stockForm').hidden = true;
}

async function saveStock(button) {
  if (!stockForm.code) return;
  const units = Math.trunc(Math.abs(Number(el('sQty').value))) || 0;
  if (!units) {
    say('Enter how many units first.', 'bad');
    el('sQty').focus();
    return;
  }
  const here = currentStation();
  if (!here) {
    say('Pick a barangay station first.', 'bad');
    return;
  }
  const restock = stockForm.mode === 'restock';
  const saved = await act(button, '/api/medicines/stock',
    { code: stockForm.code, delta: restock ? units : -units, barangay: here.code },
    (result) => `${result.message} ${result.medicine.name} is now at ${result.medicine.stock} here.`);
  if (saved) closeStockForm();
}

async function saveMedicine(button) {
  const name = el('mName').value.trim();
  const category = el('mCategory').value.trim();
  if (!name || !category) {
    say('A shelf line needs both a name and a category.', 'bad');
    return false;
  }
  const details = {
    name,
    category,
    form: el('mForm').value.trim() || 'Tablet',
    unit: el('mUnit').value.trim() || 'unit',
    reorderLevel: Math.max(0, Number(el('mReorder').value) || 0),
    expiry: el('mExpiry').value
  };

  if (editing.medicine) {
    const code = editing.medicine;
    return act(button, '/api/medicines/update', { code, ...details },
      (result) => `Updated ${code} — ${result.medicine.name}, reorder at ${result.medicine.reorderLevel}.`);
  }
  return act(button, '/api/medicines',
    { ...details, barangay: stationCode, stock: Math.max(0, Number(el('mStock').value) || 0) },
    (result) => `${result.message} ${result.medicine.code} is on the shelf.`);
}

function openAnnouncementForm(item) {
  editing.announcement = item ? item.id : null;
  const metric = (item && item.metrics && item.metrics[0]) || null;
  el('aFormTitle').textContent = item ? 'Update announcement' : 'Add announcement';
  el('aFormNote').textContent = item
    ? 'Saved text and station scope replace the published item; the station page picks the change up on its own.'
    : 'A new item is published on the chosen station page as soon as it is saved. Choose All barangays for a station-wide notice.';
  paintAnnouncementStations(item ? (item.barangayCode || '') : '');
  if (!stations.length) {
    loadStations().then(() => paintAnnouncementStations(item ? (item.barangayCode || '') : ''));
  }
  el('aTitle').value = item ? item.title : '';
  el('aDate').value = item ? item.date : today();
  el('aMetricValue').value = metric ? metric.value : '';
  el('aMetricLabel').value = metric ? metric.label : '';
  el('aExcerpt').value = item ? (item.excerpt || '') : '';
  el('aBody').value = item ? (item.body || '') : '';
  el('aPinned').checked = Boolean(item && item.pinned);
  el('aSave').textContent = item ? 'Save changes' : 'Add announcement';
  disarm();
  el('announceForm').hidden = false;
  el('aTitle').focus();
}

function closeAnnouncementForm() {
  editing.announcement = null;
  el('announceForm').hidden = true;
}

async function saveAnnouncement(button) {
  const title = el('aTitle').value.trim();
  if (!title) {
    say('An announcement needs a title.', 'bad');
    return false;
  }
  const id = editing.announcement;
  const details = {
    title,
    date: el('aDate').value || today(),
    image: '',
    excerpt: el('aExcerpt').value.trim(),
    body: el('aBody').value.trim(),
    metricValue: el('aMetricValue').value.trim(),
    metricLabel: el('aMetricLabel').value.trim(),
    pinned: el('aPinned').checked,
    barangay: el('aStation').value
  };
  if (!id) {
    return act(button, '/api/announcements', details,
      (result) => `${result.message} ${result.announcement.id} is on the bulletin.`);
  }
  return act(button, '/api/announcements/update', { id, ...details },
    (result) => `Updated ${id} — ${result.announcement.title}.`);
}

function readSession() {
  try {
    const saved = JSON.parse(sessionStorage.getItem(SESSION_KEY) || 'null');
    if (saved && saved.token) return saved;
  } catch (error) {

  }
  return null;
}

function writeSession(value) {
  session = value;
  try {
    if (value) sessionStorage.setItem(SESSION_KEY, JSON.stringify(value));
    else sessionStorage.removeItem(SESSION_KEY);
  } catch (error) {

  }
}

function gateSay(message, state = 'idle') {
  const line = el('loginStatus');
  line.textContent = message;
  line.dataset.state = state;
  line.hidden = !message;
}

function clearFieldErrors() {
  for (const id of ['loginUser', 'loginPass']) {
    el(`${id}Error`).hidden = true;
    el(id).removeAttribute('aria-invalid');
  }
}

function hidePassword() {
  el('loginPass').type = 'password';
  const eye = el('togglePassword');
  eye.classList.remove('is-visible');
  eye.setAttribute('aria-pressed', 'false');
  eye.setAttribute('aria-label', 'Show password');
  eye.setAttribute('title', 'Show password');
}

function lockGate(message) {
  writeSession(null);
  stopPolling();
  document.body.dataset.auth = 'locked';
  el('gate').hidden = false;
  el('who').hidden = true;
  el('medicineLink').hidden = true;
  document.querySelectorAll('[data-admin-only]').forEach((control) => {
    control.hidden = true;
  });
  document.querySelectorAll('[data-signed-in]').forEach((control) => {
    control.hidden = true;
  });
  stationCode = '';
  paintStations();
  setView('overview');
  clearFieldErrors();
  hidePassword();
  gateSay(message || '', message ? 'bad' : 'idle');
  el('loginUser').focus();
}

function unlockConsole(payload) {
  writeSession({ token: payload.token, account: payload.account, expiresAt: payload.expiresAt });
  gateSay('');
  document.body.dataset.auth = 'ready';
  el('gate').hidden = true;
  el('who').hidden = false;
  el('whoName').textContent = payload.account.name;
  el('whoRole').textContent = payload.account.barangay
    ? `${payload.account.roleLabel} · ${payload.account.barangay}`
    : payload.account.roleLabel;

  const medicineLink = el('medicineLink');
  if (payload.account.barangay) {
    medicineLink.href = `/medicines/?barangay=${encodeURIComponent(payload.account.barangay)}`;
    medicineLink.title = `Open the medicine list for ${payload.account.barangay}`;
    medicineLink.hidden = false;
  } else {
    medicineLink.hidden = true;
  }

  const admin = payload.account.role === 'admin';
  document.querySelectorAll('[data-admin-only]').forEach((control) => {
    control.hidden = !admin;
  });
  // The archive is open to every account; a station account sees its own rows.
  document.querySelectorAll('[data-signed-in]').forEach((control) => {
    control.hidden = false;
  });
  el('arcScope').textContent = admin
    ? 'Main administrator only'
    : payload.account.barangay
      ? `${payload.account.barangay} station only`
      : 'All stations';
  el('arcIntro').textContent = admin
    ? 'Deleted medicines, accounts and bulletin posts wait here instead of being erased. Restore one to put it back exactly where it left off.'
    : 'Deleted medicines and bulletin posts from this station wait here instead of being erased. Restore one to put it back exactly where it left off.';
  if (!admin && currentView === 'accounts') setView('overview');

  paintStations();
  loadStations().then(load);
  startPolling();
  checkDatabase();
  startDbPolling();
  if (admin) loadAccounts();
  if (currentView === 'archive') loadArchive();
  updateTabOverflow();
}

async function bootConsole() {
  const saved = readSession();
  if (!saved) {
    lockGate();
    return;
  }
  session = saved;
  try {
    const response = await fetch('/api/auth/me', {
      headers: { Accept: 'application/json', Authorization: `Bearer ${saved.token}` }
    });
    const payload = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(payload.error || 'That session has ended.');
    unlockConsole({ token: saved.token, account: payload.account, expiresAt: saved.expiresAt });
  } catch (error) {
    lockGate('That session has ended — sign in again.');
  }
}

// Shows all tabs when there is room, and fades the right edge only when
// narrow viewports actually overflow horizontally.
function updateTabOverflow() {
  const tabs = document.querySelector('.tabs');
  if (!tabs) return;
  tabs.style.maxWidth = '100%';
  const more = tabs.scrollWidth - tabs.clientWidth - tabs.scrollLeft > 2;
  tabs.dataset.overflow = more ? 'true' : 'false';
}

document.querySelector('.tabs')?.addEventListener('scroll', updateTabOverflow);
window.addEventListener('resize', updateTabOverflow);
window.addEventListener('load', updateTabOverflow);
if (document.fonts && document.fonts.ready) document.fonts.ready.then(updateTabOverflow);
// The console is display:none behind the sign-in gate at start, so the first
// measurement is zero; re-measure whenever the strip becomes visible.
if (window.ResizeObserver && document.querySelector('.tabs')) {
  new ResizeObserver(updateTabOverflow).observe(document.querySelector('.tabs'));
}

let accounts = [];
let accountSummary = { total: 0, admins: 0, active: 0, off: 0 };
let accountQuery = '';
let editingAccount = null;
let accountsSignature = '';
let auditEntries = [];
let auditSignature = '';

function accountMatches(account) {
  if (!accountQuery) return true;
  return [account.name, account.username, account.roleLabel, account.barangay]
    .some((field) => String(field || '').toLowerCase().includes(accountQuery));
}

function accountRow(account) {
  const row = document.createElement('tr');

  const name = node('td', 'col-name');
  const own = session && session.account && session.account.id === account.id;
  name.append(node('div', 'cell-main', account.name),
    node('div', 'cell-sub', `${account.id}${own ? ' · you' : ''}`));
  row.append(name);

  row.append(node('td', 'mono', account.username));
  row.append(node('td', null, account.roleLabel));

  const barangayCell = node('td');
  if (account.barangay) {
    const link = node('a', 'brgy-link', account.barangay);
    link.href = `/medicines/?barangay=${encodeURIComponent(account.barangay)}`;
    link.title = `Open the medicine list for ${account.barangay}`;
    barangayCell.append(link);
  } else {
    barangayCell.append(node('span', 'cell-sub', '\u2014'));
  }
  row.append(barangayCell);

  const status = node('td');
  status.append(node('span', `badge ${account.active ? 'ok' : 'idle'}`,
    account.active ? 'Can sign in' : 'Switched off'));
  row.append(status);

  row.append(node('td', 'code', account.createdAt || '—'));

  const actions = node('div', 'row-actions');
  const add = (label, className, action) => {
    const button = node('button', className, label);
    button.type = 'button';
    button.dataset.action = action;
    button.dataset.id = account.id;
    actions.append(button);
  };
  add('Edit', 'btn small', 'edit-account');
  add('Reset password', 'btn small ghost', 'password-account');
  // The server refuses deleting the account you are signed in with, so the
  // row does not offer it either.
  if (!own) add('Delete', 'btn small danger', 'remove-account');

  const cell = node('td', 'counter-col');
  cell.append(actions);
  row.append(cell);
  return row;
}

function renderAccounts() {
  const rows = accounts.filter(accountMatches);

  const signature = `${accountQuery}|${rows.map((account) => [account.id, account.name,
    account.username, account.role, account.barangay, account.active].join(':')).join(',')}`;
  if (signature === accountsSignature) return;
  accountsSignature = signature;

  const body = el('accBody');
  body.replaceChildren();
  rows.forEach((account) => body.append(accountRow(account)));
  el('accEmpty').hidden = rows.length > 0;
  el('accLine').replaceChildren(
    node('b', null, nf.format(accountSummary.total || 0)), node('span', null, ' accounts · '),
    node('b', null, nf.format(accountSummary.admins || 0)), node('span', null, ' main admin · '),
    node('b', null, nf.format(accountSummary.off || 0)), node('span', null, ' switched off')
  );
}

function auditRow(entry) {
  const row = document.createElement('tr');

  const when = entry.at ? new Date(entry.at) : null;
  row.append(node('td', 'code', when && !Number.isNaN(when.getTime())
    ? when.toLocaleString('en-GB', { dateStyle: 'medium', timeStyle: 'short' })
    : '\u2014'));

  const who = node('td');
  who.append(node('div', 'cell-main', entry.actorName || 'Unknown administrator'),
    node('div', 'cell-sub', entry.actorUsername ? `@${entry.actorUsername}` : '\u2014'));
  row.append(who);

  const tone = {
    created: 'ok', enabled: 'ok', updated: 'idle', password: 'idle',
    disabled: 'low', removed: 'out', restored: 'ok'
  }[entry.action] || 'idle';
  const action = node('td');
  action.append(node('span', `badge ${tone}`, entry.actionLabel || entry.action));
  row.append(action);

  const account = node('td');
  account.append(node('div', 'cell-main', entry.accountName || entry.accountId),
    node('div', 'cell-sub', entry.accountUsername ? `@${entry.accountUsername}` : '\u2014'));
  row.append(account);

  row.append(node('td', 'audit-detail', entry.detail || '\u2014'));
  return row;
}

function renderAudit() {
  const signature = auditEntries
    .map((entry) => `${entry.id}:${entry.action}:${entry.detail}`).join('|');
  if (signature === auditSignature) return;
  auditSignature = signature;

  const body = el('auditBody');
  body.replaceChildren();
  auditEntries.forEach((entry) => body.append(auditRow(entry)));
  el('auditBadge').textContent = nf.format(auditEntries.length);
  el('auditEmpty').hidden = auditEntries.length > 0;
}

async function loadAudit() {
  if (!session || session.account.role !== 'admin') return;
  try {
    const payload = await api('/api/accounts/audit?limit=20');
    auditEntries = payload.entries || [];
    renderAudit();
  } catch (error) {
    say(`Cannot read the account history — ${error.message}`, 'bad');
  }
}

// ---------- archive: deleted medicines, accounts and posts that can come back

let archivedMedicines = [];
let archivedAccounts = [];
let archivedAnnouncements = [];
let archiveSignature = '';

function archiveWhen(value) {
  const when = value ? new Date(value) : null;
  return when && !Number.isNaN(when.getTime())
    ? when.toLocaleString('en-GB', { dateStyle: 'medium', timeStyle: 'short' })
    : '\u2014';
}

function archivedMedicineRow(medicine) {
  const row = document.createElement('tr');

  const name = node('td', 'col-name');
  name.append(node('div', 'cell-main', medicine.name),
    node('div', 'cell-sub', `${medicine.code}${medicine.form ? ` \u00b7 ${medicine.form}` : ''}`));
  row.append(name);

  row.append(node('td', null, medicine.category || '\u2014'));

  const units = node('td', 'mono');
  units.append(node('b', null, nf.format(medicine.stock || 0)),
    node('span', null, ` ${medicine.unit || 'unit'}`));
  row.append(units);

  row.append(node('td', 'code', archiveWhen(medicine.deletedAt)));

  const button = node('button', 'btn small', 'Restore');
  button.type = 'button';
  button.dataset.action = 'restore-medicine';
  button.dataset.code = medicine.code;
  const cell = node('td', 'counter-col');
  cell.append(button);
  row.append(cell);
  return row;
}

function archivedAccountRow(account) {
  const row = document.createElement('tr');

  const name = node('td', 'col-name');
  name.append(node('div', 'cell-main', account.name), node('div', 'cell-sub', account.id));
  row.append(name);

  row.append(node('td', 'mono', account.username));
  row.append(node('td', null, account.roleLabel || account.role));
  row.append(node('td', null, account.barangay || '\u2014'));
  row.append(node('td', 'code', archiveWhen(account.deletedAt)));

  const button = node('button', 'btn small', 'Restore');
  button.type = 'button';
  button.dataset.action = 'restore-account';
  button.dataset.id = account.id;
  const cell = node('td', 'counter-col');
  cell.append(button);
  row.append(cell);
  return row;
}

function archivedAnnouncementRow(item) {
  const row = document.createElement('tr');

  row.append(node('td', 'code', item.date || '\u2014'));

  const title = node('td', 'col-name');
  title.append(node('div', 'cell-main', item.title),
    node('div', 'cell-sub', `${item.id}${item.category ? ` \u00b7 ${item.category}` : ''}`));
  row.append(title);

  row.append(node('td', null, item.barangay || 'All stations'));
  row.append(node('td', 'code', archiveWhen(item.deletedAt)));

  const button = node('button', 'btn small', 'Restore');
  button.type = 'button';
  button.dataset.action = 'restore-announcement';
  button.dataset.id = item.id;
  const cell = node('td', 'counter-col');
  cell.append(button);
  row.append(cell);
  return row;
}

function renderArchive() {
  const signature = `${archivedMedicines.map((medicine) => `${medicine.code}:${medicine.deletedAt}`).join(',')}`
    + `|${archivedAccounts.map((account) => `${account.id}:${account.deletedAt}`).join(',')}`
    + `|${archivedAnnouncements.map((item) => `${item.id}:${item.deletedAt}`).join(',')}`;
  if (signature === archiveSignature) return;
  archiveSignature = signature;

  const medicineBody = el('arcMedBody');
  medicineBody.replaceChildren();
  archivedMedicines.forEach((medicine) =>
    medicineBody.append(archivedMedicineRow(medicine)));
  el('arcMedBadge').textContent = nf.format(archivedMedicines.length);
  el('arcMedEmpty').hidden = archivedMedicines.length > 0;

  const accountBody = el('arcAccBody');
  accountBody.replaceChildren();
  archivedAccounts.forEach((account) => accountBody.append(archivedAccountRow(account)));
  el('arcAccBadge').textContent = nf.format(archivedAccounts.length);
  el('arcAccEmpty').hidden = archivedAccounts.length > 0;

  const announcementBody = el('arcAnnBody');
  announcementBody.replaceChildren();
  archivedAnnouncements.forEach((item) =>
    announcementBody.append(archivedAnnouncementRow(item)));
  el('arcAnnBadge').textContent = nf.format(archivedAnnouncements.length);
  el('arcAnnEmpty').hidden = archivedAnnouncements.length > 0;

  const admin = !!session && session.account.role === 'admin';
  const medicineCount = archivedMedicines.length;
  const accountCount = archivedAccounts.length;
  const announcementCount = archivedAnnouncements.length;
  const parts = [
    node('b', null, nf.format(medicineCount)),
    node('span', null, medicineCount === 1 ? ' medicine \u00b7 ' : ' medicines \u00b7 ')
  ];
  if (admin) {
    parts.push(
      node('b', null, nf.format(accountCount)),
      node('span', null, accountCount === 1 ? ' account \u00b7 ' : ' accounts \u00b7 '));
  }
  parts.push(
    node('b', null, nf.format(announcementCount)),
    node('span', null, announcementCount === 1
      ? ' bulletin post kept' : ' bulletin posts kept'));
  el('arcLine').replaceChildren(...parts);
}

async function loadArchive() {
  if (!session) return;
  try {
    const payload = await api('/api/archive');
    archivedMedicines = payload.medicines || [];
    archivedAccounts = payload.accounts || [];
    archivedAnnouncements = payload.announcements || [];
    archiveSignature = '';
    renderArchive();
    el('arcStamp').textContent = new Date().toLocaleTimeString('en-GB');
  } catch (error) {
    say(`Cannot read the archive \u2014 ${error.message}`, 'bad');
  }
}

async function loadAccounts() {
  if (!session || session.account.role !== 'admin') return;
  try {
    const payload = await api('/api/accounts');
    accounts = payload.accounts || [];
    accountSummary = payload.summary || accountSummary;
    accountsSignature = '';
    renderAccounts();
    el('accStamp').textContent = new Date().toLocaleTimeString('en-GB');
    loadAudit();
  } catch (error) {
    say(`Cannot read the accounts — ${error.message}`, 'bad');
  }
}

let barangaysLoaded = false;
let barangaysLoading = false;

async function loadBarangays() {
  if (barangaysLoaded || barangaysLoading) return;
  barangaysLoading = true;
  try {
    const response = await fetch('/api/barangays', { headers: { Accept: 'application/json' } });
    if (!response.ok) throw new Error(`HTTP ${response.status}`);
    const payload = await response.json();
    const list = Array.isArray(payload.barangays) ? payload.barangays : [];
    const select = el('acBarangay');
    list.forEach((barangay) => {
      const option = document.createElement('option');
      option.value = barangay.name;
      option.textContent = barangay.mainStation
        ? `${barangay.name} \u00b7 main station`
        : barangay.name;
      select.append(option);
    });
    barangaysLoaded = list.length > 0;
  } catch (error) {
    // The form still works without the list; the account keeps no station.
  } finally {
    barangaysLoading = false;
  }
}

function setBarangayField(role) {
  const select = el('acBarangay');
  select.disabled = role === 'admin';
  if (role === 'admin') select.value = '';
}

function openAccountForm(account) {
  const wantedBarangay = account ? account.barangay || '' : '';
  loadBarangays().then(() => {
    if (editingAccount === (account ? account.id : null) && el('acRole').value !== 'admin') {
      el('acBarangay').value = wantedBarangay;
    }
  });
  editingAccount = account ? account.id : null;
  el('acFormTitle').textContent = account ? `Edit ${account.name}` : 'Add account';
  el('acFormNote').textContent = account
    ? 'Saving the form applies the new name, username, role and status. A password typed here also replaces the old one and signs that account out everywhere.'
    : 'The account can sign in as soon as it is saved. Passwords are stored as salted hashes, never as text.';
  el('acName').value = account ? account.name : '';
  el('acUser').value = account ? account.username : '';
  el('acRole').value = account ? account.role : 'staff';
  el('acBarangay').value = wantedBarangay;
  setBarangayField(el('acRole').value);
  el('acPass').value = '';
  el('acPass').placeholder = account ? 'Leave blank to keep the password' : 'At least 8 characters';
  el('acActive').checked = account ? account.active : true;
  el('acRemove').hidden = !account;
  el('acRemove').textContent = 'Delete account';
  disarm();
  el('accountForm').hidden = false;
  el('acName').focus();
}

function closeAccountForm() {
  el('accountForm').hidden = true;
  editingAccount = null;
  disarm();
}

async function accountAct(button, path, body, describe) {
  const written = await act(button, path, body, describe);
  if (written) await loadAccounts();
  return written;
}

async function saveAccount(button) {
  const name = el('acName').value.trim();
  const username = el('acUser').value.trim().toLowerCase();
  const role = el('acRole').value;
  const active = el('acActive').checked;
  const password = el('acPass').value;
  const barangay = role === 'admin' ? '' : el('acBarangay').value;

  if (name.length < 3 || !username) {
    say('A full name and a username are both needed.', 'bad');
    return false;
  }
  if (!editingAccount && password.length < 8) {
    say('A new account needs a password of at least 8 characters.', 'bad');
    return false;
  }
  if (editingAccount && password && password.length < 8) {
    say('A replacement password needs at least 8 characters.', 'bad');
    return false;
  }

  if (!editingAccount) {
    return accountAct(button, '/api/accounts/create',
      { name, username, role, password, barangay }, (result) => result.message);
  }

  const saved = await accountAct(button, '/api/accounts/update',
    { id: editingAccount, name, username, role, active, barangay },
    (result) => result.message);
  if (!saved) return false;

  if (password) {
    const own = session && session.account && session.account.id === editingAccount;
    const changed = await accountAct(button, '/api/accounts/password',
      { id: editingAccount, password }, (result) => result.message);
    if (!changed) return false;
    if (own) lockGate('Your password changed — sign in again.');
  }
  return true;
}

async function load() {
  if (document.body.dataset.auth !== 'ready') return;
  const scope = stationCode ? `?barangay=${encodeURIComponent(stationCode)}` : '';
  try {
    const [medicines, announcements, movements] = await Promise.all([
      api(`/api/medicines${scope}`),
      api('/api/announcements?sort=pinned'),
      api(`/api/movements${scope}`)
    ]);
    latest = {
      summary: medicines.summary || {},
      medicines: medicines.medicines || [],
      restock: medicines.restockOrder || [],
      categories: (medicines.categories || {}).children || [],
      announcements: (announcements || []).filter((item) => item.category === 'Health'),
      movements: (movements && movements.entries) || []
    };
    renderFigures();
    renderOverview();
    renderMedicines();
    renderMovements();
    renderAnnouncements();
    fillDatalists();

    const codes = new Set(latest.medicines.map((item) => item.code));
    selected = new Set([...selected].filter((code) => codes.has(code)));

    const stamp = new Date().toLocaleTimeString('en-GB');
    for (const [chip, time] of [[el('conn'), el('stamp')], [el('conn2'), el('stamp2')],
      [el('conn3'), el('stamp3')]]) {
      chip.dataset.state = 'ok';
      chip.textContent = 'Connected';
      time.textContent = stamp;
    }
  } catch (error) {
    for (const chip of [el('conn'), el('conn2'), el('conn3')]) {
      chip.dataset.state = 'bad';
      chip.textContent = 'Disconnected';
    }
    const message = `Cannot reach the backend — ${error.message}`;
    say(message, 'bad');
  }
}

document.querySelectorAll('[data-view]').forEach((control) => {
  control.addEventListener('click', () => setView(control.dataset.view));
});

const RAIL_KEY = 'centergo.console.rail';
const rail = el('rail');
const railToggle = el('railToggle');

function syncRail() {
  const collapsed = document.documentElement.dataset.rail === 'collapsed';
  if (rail) rail.dataset.rail = collapsed ? 'collapsed' : 'expanded';
  if (railToggle) {

    railToggle.setAttribute('aria-expanded', String(!collapsed));
    const action = collapsed ? 'Show sidebar names' : 'Collapse sidebar';
    railToggle.title = action;
    railToggle.setAttribute('aria-label', action);
  }
}

if (railToggle) {
  railToggle.addEventListener('click', () => {
    const collapsed = document.documentElement.dataset.rail === 'collapsed';
    document.documentElement.dataset.rail = collapsed ? 'expanded' : 'collapsed';
    try {
      localStorage.setItem(RAIL_KEY, collapsed ? 'expanded' : 'collapsed');
    } catch (error) {

    }
    syncRail();
  });
}
syncRail();

const APPEARANCE_KEY = 'centergo.console.appearance';
const PRESET_LABEL = {
  console: 'Console',
  graphite: 'Graphite',
  paper: 'Paper',
  sand: 'Sand',
  system: 'System'
};
const DENSITY_LABEL = { comfortable: 'comfortable rows', compact: 'compact rows' };
const DEFAULT_APPEARANCE = { preset: 'console', density: 'comfortable' };

const systemScheme = window.matchMedia('(prefers-color-scheme: dark)');

let appearance = readAppearance();

function readAppearance() {
  try {
    const saved = JSON.parse(localStorage.getItem(APPEARANCE_KEY) || 'null') || {};

    return {
      preset: Object.hasOwn(PRESET_LABEL, saved.preset) ? saved.preset : DEFAULT_APPEARANCE.preset,
      density: Object.hasOwn(DENSITY_LABEL, saved.density) ? saved.density : DEFAULT_APPEARANCE.density
    };
  } catch (error) {
    return { ...DEFAULT_APPEARANCE };
  }
}

function resolvedPreset(preset) {
  if (preset !== 'system') return preset;
  return systemScheme.matches ? 'console' : 'paper';
}

function paintAppearance(announce = true) {
  const root = document.documentElement;
  const resolved = resolvedPreset(appearance.preset);
  root.dataset.theme = resolved;
  root.dataset.density = appearance.density;

  const fromSystem = appearance.preset === 'system';
  el('apLine').replaceChildren(
    node('b', null, PRESET_LABEL[appearance.preset]),
    node('span', null, fromSystem ? ` · ${PRESET_LABEL[resolved]} now` : ''),
    node('span', null, ` · ${DENSITY_LABEL[appearance.density]}`)
  );

  if (announce) {
    say(`${PRESET_LABEL[appearance.preset]}${fromSystem ? ` (${PRESET_LABEL[resolved]})` : ''}, ${DENSITY_LABEL[appearance.density]}. Saved in this browser; the public site is not affected.`);
  }
}

function syncAppearanceControls() {
  document.querySelectorAll('input[name="apPreset"]').forEach((radio) => {
    radio.checked = radio.value === appearance.preset;
  });
  document.querySelectorAll('input[name="apDensity"]').forEach((radio) => {
    radio.checked = radio.value === appearance.density;
  });
}

function saveAppearance() {
  try {
    localStorage.setItem(APPEARANCE_KEY, JSON.stringify(appearance));
  } catch (error) {

  }
}

document.querySelectorAll('input[name="apPreset"]').forEach((radio) => {
  radio.addEventListener('change', () => {
    if (!radio.checked) return;
    appearance.preset = radio.value;
    saveAppearance();
    paintAppearance();
  });
});

document.querySelectorAll('input[name="apDensity"]').forEach((radio) => {
  radio.addEventListener('change', () => {
    if (!radio.checked) return;
    appearance.density = radio.value;
    saveAppearance();
    paintAppearance();
  });
});

el('apReset').addEventListener('click', () => {
  appearance = { ...DEFAULT_APPEARANCE };
  saveAppearance();
  syncAppearanceControls();
  paintAppearance();
});

systemScheme.addEventListener('change', () => {
  if (appearance.preset === 'system') paintAppearance();
});

syncAppearanceControls();
paintAppearance(false);

saveAppearance();

document.querySelectorAll('#medFilters .pill').forEach((pill) => {
  pill.addEventListener('click', () => {
    medFilter.mode = pill.dataset.filter;
    document.querySelectorAll('#medFilters .pill').forEach((other) => {
      other.classList.toggle('is-active', other === pill);
    });
    medicineSignature = '';
    renderMedicines();
  });
});

function openRestockItem(target) {
  const item = target.closest('li[data-restock-code]');
  if (!item) return;
  const code = item.dataset.restockCode;
  const station = item.dataset.restockStation || '';

  if (station && !lockedStation() && stationCode !== station) {
    stationCode = station;
    selected.clear();
    movementSignature = null;
    overviewSignature = '';
    paintStations();
    load();
  }

  medFilter.mode = 'all';
  medFilter.query = code.toLowerCase();
  el('medSearch').value = code;
  document.querySelectorAll('#medFilters .pill').forEach((pill) => {
    pill.classList.toggle('is-active', pill.dataset.filter === 'all');
  });
  medicineSignature = '';
  renderMedicines();
  setView('inventory');
}

el('ovRestock')?.addEventListener('click', (event) => openRestockItem(event.target));
el('ovRestock')?.addEventListener('keydown', (event) => {
  if (event.key !== 'Enter' && event.key !== ' ') return;
  const item = event.target.closest('li[data-restock-code]');
  if (!item) return;
  event.preventDefault();
  openRestockItem(item);
});

el('medSearch').addEventListener('input', (event) => {
  medFilter.query = event.target.value.trim().toLowerCase();
  medicineSignature = '';
  renderMedicines();
});

el('medStation').addEventListener('change', () => {
  stationCode = el('medStation').value;
  selected.clear();
  medicineSignature = '';
  movementSignature = null;
  overviewSignature = '';
  paintStations();
  // The old rows belong to the old station: blank them while the new shelf
  // is fetched instead of showing another station's counts under this name.
  el('medBody').replaceChildren();
  el('medEmpty').hidden = true;
  el('figLine').textContent = 'Reading the shelf…';
  renderBulk();
  load();
});

el('medCheckAll').addEventListener('change', (event) => {
  const rows = latest.medicines.filter(medicineMatches);
  if (event.target.checked) rows.forEach((item) => selected.add(item.code));
  else rows.forEach((item) => selected.delete(item.code));
  medicineSignature = '';
  renderMedicines();
});

el('medBody').addEventListener('change', (event) => {
  const check = event.target.closest('input[type="checkbox"][data-code]');
  if (!check) return;
  if (check.checked) selected.add(check.dataset.code);
  else selected.delete(check.dataset.code);
  check.closest('tr').classList.toggle('is-selected', check.checked);
  el('medCheckAll').checked = latest.medicines.filter(medicineMatches)
    .every((item) => selected.has(item.code));
  renderBulk();
});

async function bulkStock(button, delta) {
  if (busy || selected.size === 0) return;
  const here = currentStation();
  if (!here) {
    say('Pick a barangay station first.', 'bad');
    return;
  }
  const typed = Math.abs(Number(el('bulkQty').value)) || 0;
  if (!typed) {
    say('Enter how many units first.', 'bad');
    return;
  }
  busy = true;
  setControlsDisabled(true);
  button?.setAttribute('aria-busy', 'true');
  let done = 0;
  let failed = 0;
  try {
    for (const code of [...selected]) {
      try {
        await api('/api/medicines/stock', {
          method: 'POST',
          body: JSON.stringify({ code, delta: delta > 0 ? typed : -typed, barangay: here.code })
        });
        done += 1;
      } catch {
        failed += 1;
      }
    }
    say(`${delta > 0 ? 'Restocked' : 'Dispensed'} ${typed} units on ${done} shelf line${done === 1 ? '' : 's'}`
      + `${failed ? `, ${failed} refused` : ''}.`, failed ? 'bad' : 'ok');
  } finally {
    busy = false;
    button?.removeAttribute('aria-busy');
    await load();
    setControlsDisabled(false);
  }
}

el('bulkRestock').addEventListener('click', (event) => bulkStock(event.currentTarget, 1));
el('bulkDispense').addEventListener('click', (event) => bulkStock(event.currentTarget, -1));
el('bulkClear').addEventListener('click', () => {
  selected.clear();
  medicineSignature = '';
  renderMedicines();
});

el('newMedicine').addEventListener('click', () => {
  closeAnnouncementForm();
  openMedicineForm(null);
});

el('newAnnouncement').addEventListener('click', () => {
  closeMedicineForm();
  openAnnouncementForm(null);
});
el('mSave').addEventListener('click', async (event) => {
  if (await saveMedicine(event.currentTarget)) closeMedicineForm();
});
el('mCancel').addEventListener('click', closeMedicineForm);
el('mClose').addEventListener('click', closeMedicineForm);
el('sSave').addEventListener('click', (event) => saveStock(event.currentTarget));
el('sCancel').addEventListener('click', closeStockForm);
el('sClose').addEventListener('click', closeStockForm);
el('sQty').addEventListener('keydown', (event) => {
  if (event.key !== 'Enter') return;
  event.preventDefault();
  saveStock(el('sSave'));
});

el('mRemove').addEventListener('click', async (event) => {
  const button = event.currentTarget;
  const code = editing.medicine;
  if (!code) return;
  if (!armed || armed.button !== button) {
    arm(button);
    say(`Remove ${code} from the shelf? It moves to the Archive. Press Confirm to go ahead.`, 'bad');
    return;
  }
  disarm();
  if (await act(button, '/api/medicines/remove', { code }, (result) => result.message)) {
    closeMedicineForm();
  }
});

el('medBody').addEventListener('click', (event) => {
  const button = event.target.closest('button[data-action]');
  if (!button || busy) return;
  if (!armed || armed.button !== button) disarm();
  const item = latest.medicines.find((entry) => entry.code === button.dataset.code);
  if (!item) return;

  switch (button.dataset.action) {
    case 'restock':
    case 'dispense':
      openStockForm(item, button.dataset.action);
      break;
    case 'edit-medicine':
      closeAnnouncementForm();
      openMedicineForm(item);
      break;
    default:
      break;
  }
});

document.querySelectorAll('#proFilters .pill').forEach((pill) => {
  pill.addEventListener('click', () => {
    proFilter.mode = pill.dataset.filter;
    document.querySelectorAll('#proFilters .pill').forEach((other) => {
      other.classList.toggle('is-active', other === pill);
    });
    announcementSignature = '';
    renderAnnouncements();
  });
});

el('proSearch').addEventListener('input', (event) => {
  proFilter.query = event.target.value.trim().toLowerCase();
  announcementSignature = '';
  renderAnnouncements();
});

el('proStation').addEventListener('change', (event) => {
  proFilter.station = event.target.value;
  announcementSignature = '';
  renderAnnouncements();
});

el('proBody').addEventListener('click', (event) => {
  const button = event.target.closest('button[data-action]');
  if (!button || busy) return;
  if (!armed || armed.button !== button) disarm();
  const item = latest.announcements.find((entry) => entry.id === button.dataset.id);
  if (!item) return;

  switch (button.dataset.action) {
    case 'pin-announcement':
      act(button, '/api/announcements/pin', { id: item.id }, (result) => result.message);
      break;
    case 'edit-announcement':
      closeMedicineForm();
      openAnnouncementForm(item);
      break;
    case 'remove-announcement':
      if (!armed || armed.button !== button) {
        arm(button);
        say(`Delete \u201C${item.title}\u201D? It moves to the Archive. Press Confirm to go ahead.`, 'bad');
        break;
      }
      disarm();
      act(button, '/api/announcements/remove', { id: item.id }, (result) => result.message);
      break;
    default:
      break;
  }
});

el('aSave').addEventListener('click', async (event) => {
  if (await saveAnnouncement(event.currentTarget)) closeAnnouncementForm();
});
el('aCancel').addEventListener('click', closeAnnouncementForm);
el('aClose').addEventListener('click', closeAnnouncementForm);

document.addEventListener('click', (event) => {
  if (armed && event.target.closest('button') !== armed.button) disarm();
});

document.addEventListener('keydown', (event) => {
  if (event.key !== 'Escape') return;
  if (!el('medicineForm').hidden) closeMedicineForm();
  if (!el('announceForm').hidden) closeAnnouncementForm();
  if (!el('accountForm').hidden) closeAccountForm();
  if (!el('stockForm').hidden) closeStockForm();
});

el('loginUser').addEventListener('input', () => {
  el('loginUserError').hidden = true;
  el('loginUser').removeAttribute('aria-invalid');
});
el('loginPass').addEventListener('input', () => {
  el('loginPassError').hidden = true;
  el('loginPass').removeAttribute('aria-invalid');
});

el('togglePassword').addEventListener('click', () => {
  const input = el('loginPass');
  const eye = el('togglePassword');
  const show = input.type === 'password';
  input.type = show ? 'text' : 'password';
  eye.classList.toggle('is-visible', show);
  eye.setAttribute('aria-pressed', String(show));
  const label = show ? 'Hide password' : 'Show password';
  eye.setAttribute('aria-label', label);
  eye.setAttribute('title', label);
  input.focus();
});

el('loginForm').addEventListener('submit', async (event) => {
  event.preventDefault();
  const button = el('loginSubmit');
  const username = el('loginUser').value.trim();
  const password = el('loginPass').value;
  clearFieldErrors();
  gateSay('');
  if (!username || !password) {
    if (!username) {
      el('loginUserError').hidden = false;
      el('loginUser').setAttribute('aria-invalid', 'true');
    }
    if (!password) {
      el('loginPassError').hidden = false;
      el('loginPass').setAttribute('aria-invalid', 'true');
    }
    (username ? el('loginPass') : el('loginUser')).focus();
    return;
  }
  button.disabled = true;
  gateSay('Checking the station directory…');
  try {
    const response = await fetch('/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
      body: JSON.stringify({ username, password })
    });
    const payload = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(payload.error || `${response.status}`);
    el('loginPass').value = '';
    unlockConsole(payload);
  } catch (error) {
    gateSay(error.message, 'bad');
    el('loginPass').select();
  } finally {
    button.disabled = false;
  }
});

el('signOut').addEventListener('click', async () => {
  try {
    await api('/api/auth/logout', { method: 'POST', body: '{}' });
  } catch (error) {
    // The session may already be gone; the gate opens either way.
  }
  lockGate('Signed out of this browser.');
});

el('accSearch').addEventListener('input', (event) => {
  accountQuery = event.target.value.trim().toLowerCase();
  accountsSignature = '';
  renderAccounts();
});

el('newAccount').addEventListener('click', () => openAccountForm(null));

el('acSave').addEventListener('click', async (event) => {
  if (await saveAccount(event.currentTarget)) {
    closeAccountForm();
    say('Saved. The change applies at that account\u2019s next sign-in.');
  }
});
el('acCancel').addEventListener('click', closeAccountForm);
el('acClose').addEventListener('click', closeAccountForm);
el('acRole').addEventListener('change', () => setBarangayField(el('acRole').value));

el('acRemove').addEventListener('click', async (event) => {
  const button = event.currentTarget;
  const id = editingAccount;
  if (!id) return;
  if (!armed || armed.button !== button) {
    arm(button);
    say('Delete this account? It moves to the Archive and can be restored later. Press Confirm to go ahead.', 'bad');
    return;
  }
  disarm();
  if (await accountAct(button, '/api/accounts/remove', { id }, (result) => result.message)) {
    closeAccountForm();
  }
});

el('accBody').addEventListener('click', async (event) => {
  const button = event.target.closest('button[data-action]');
  if (!button || busy) return;
  if (!armed || armed.button !== button) disarm();
  const account = accounts.find((entry) => entry.id === button.dataset.id);
  if (!account) return;

  if (button.dataset.action === 'remove-account') {
    if (!armed || armed.button !== button) {
      arm(button);
      say(`Delete ${account.name}? Their session ends and the account moves to the Archive, where you can restore it. Press Confirm to go ahead.`, 'bad');
      return;
    }
    disarm();
    if (await accountAct(button, '/api/accounts/remove', { id: account.id },
      (result) => result.message)) {
      closeAccountForm();
    }
    return;
  }

  openAccountForm(account);
  if (button.dataset.action === 'password-account') {
    el('acFormNote').textContent = `Type a new password for ${account.name}. Saving it signs that account out everywhere.`;
    el('acPass').focus();
  }
});

el('arcMedBody').addEventListener('click', async (event) => {
  const button = event.target.closest('button[data-action="restore-medicine"]');
  if (!button || busy) return;
  const medicine = archivedMedicines.find((entry) => entry.code === button.dataset.code);
  if (!medicine) return;
  if (await act(button, '/api/medicines/restore', { code: medicine.code },
    (result) => result.message)) {
    await loadArchive();
  }
});

el('arcAnnBody').addEventListener('click', async (event) => {
  const button = event.target.closest('button[data-action="restore-announcement"]');
  if (!button || busy) return;
  const item = archivedAnnouncements.find((entry) => entry.id === button.dataset.id);
  if (!item) return;
  if (await act(button, '/api/announcements/restore', { id: item.id },
    (result) => result.message)) {
    await loadArchive();
  }
});

el('arcAccBody').addEventListener('click', async (event) => {
  const button = event.target.closest('button[data-action="restore-account"]');
  if (!button || busy) return;
  const account = archivedAccounts.find((entry) => entry.id === button.dataset.id);
  if (!account) return;
  if (await act(button, '/api/accounts/restore', { id: account.id },
    (result) => result.message)) {
    await Promise.all([loadArchive(), loadAccounts()]);
  }
});

let timer = null;
const startPolling = () => {
  if (timer === null) timer = setInterval(() => { if (!busy) load(); }, POLL_MS);
};
const stopPolling = () => {
  if (timer !== null) clearInterval(timer);
  timer = null;
};

let dbTimer = null;
const startDbPolling = () => {
  if (dbTimer === null) dbTimer = setInterval(checkDatabase, DB_POLL_MS);
};
const stopDbPolling = () => {
  if (dbTimer !== null) clearInterval(dbTimer);
  dbTimer = null;
};

document.addEventListener('visibilitychange', () => {
  if (document.hidden) {
    stopPolling();
    stopDbPolling();
  } else {
    load();
    checkDatabase();
    startPolling();
    startDbPolling();
  }
});

loadBarangays();
bootConsole();
checkDatabase();
startDbPolling();
updateTabOverflow();

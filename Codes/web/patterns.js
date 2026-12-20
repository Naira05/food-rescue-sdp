/* Food Rescue — one page for every design pattern of the project.
   Loaded after app.js: it reuses its helpers ($, api, esc, toast, guard, head, empty, tag, dashboard)
   and adds views to VIEWS. */

const again = () => VIEWS[S.tab]($('#main')).catch(e => toast(e.message, true));   // redraw this page in place
const fmt = n => Number(n).toLocaleString(undefined, { maximumFractionDigits: 2 });
const opts = (list, f) => list.map(f).join('');
const donOpt = d => `<option value="${d.id}">#${d.id} · ${esc(d.description)} · ${d.status.replace('_', ' ').toLowerCase()}</option>`;
const userOpt = u => `<option value="${u.id}">${esc(u.name)} · ${esc(u.email)}</option>`;

const seg = (name, items, cur) => `<div class="seg" data-seg="${name}">${items.map(([v, l]) => `<button type="button" data-v="${v}" class="${v === cur ? 'on' : ''}">${l}</button>`).join('')}</div>`;
const term = t => `<pre class="term">${esc(t)}</pre>`;

/* ================================================================ donation form (Factory Method)  */
const KINDS = {
  STANDARD: { label: 'Standard', icon: '📦', rules: ['Choose one of the donation types', 'Quantity and unit are required', 'Expiry date must be today or later'] },
  CASH: { label: 'Cash', icon: '💵', rules: ['Amount must be positive', 'Currency is a 3-letter code (EGP, USD…)', 'Cash never expires'] },
  FOOD: { label: 'Food', icon: '🍲', rules: ['Quantity must be positive', 'Unit is required (kg, meals, boxes…)', 'Expiry date must be today or later'] },
  GOODS: { label: 'Goods', icon: '🧥', rules: ['Quantity must be a whole number', 'Unit is optional (defaults to “pcs”)', 'Goods never expire'] }
};

function donationFields(kind, types) {
  const tomorrow = new Date(Date.now() + 864e5).toISOString().slice(0, 10);
  const today = new Date().toISOString().slice(0, 10);
  const desc = `<div class="field"><label>Description</label><input name="description" placeholder="${kind === 'CASH' ? 'e.g. Monthly support' : kind === 'GOODS' ? 'e.g. Winter blankets' : 'e.g. Grilled chicken with rice'}" required></div>`;
  const expiry = `<div class="field"><label>Expiry date</label><input name="expiryDate" type="date" min="${today}" value="${tomorrow}" required></div>`;
  if (kind === 'CASH') return desc + `<div class="row"><div class="field"><label>Amount</label><input name="quantity" type="number" min="1" step="any" required></div>
    <div class="field"><label>Currency</label><input name="unit" value="EGP" maxlength="3" required></div></div>`;
  if (kind === 'GOODS') return desc + `<div class="row"><div class="field"><label>Quantity (whole)</label><input name="quantity" type="number" min="1" step="1" required></div>
    <div class="field"><label>Unit (optional)</label><input name="unit" placeholder="pcs"></div></div>`;
  const type = kind === 'STANDARD' ? `<div class="field"><label>Type</label><select name="type">${opts(types, t => `<option>${esc(t)}</option>`)}</select></div>` : '';
  return type + desc + `<div class="row"><div class="field"><label>Quantity</label><input name="quantity" type="number" min="0.1" step="any" required></div>
    <div class="field"><label>Unit</label><input name="unit" placeholder="kg / meals / boxes" required></div></div>` + expiry;
}

/** Binds a kind switcher + fields area. Returns a function that gives the body to send. */
function bindKindForm(root, types) {
  let kind = 'STANDARD';
  const draw = () => {
    root.querySelectorAll('.seg [data-v]').forEach(b => b.classList.toggle('on', b.dataset.v === kind));
    $('#kf', root).innerHTML = donationFields(kind, types);
    $('#kr', root).innerHTML = `<b>${KINDS[kind].icon} ${KINDS[kind].label} donation</b><ul>${opts(KINDS[kind].rules, r => `<li>${esc(r)}</li>`)}</ul>`;
  };
  root.querySelectorAll('.seg [data-v]').forEach(b => b.onclick = () => { kind = b.dataset.v; draw(); });
  draw();
  return form => { const body = Object.fromEntries(new FormData(form)); if (kind !== 'STANDARD') body.kind = kind; return body; };
}

const kindSeg = () => seg('kind', Object.entries(KINDS).map(([k, v]) => [k, `${v.icon} ${v.label}`]), 'STANDARD');

async function donationModal() {
  const types = await api('types');
  const o = document.createElement('div');
  o.className = 'overlay';
  o.onclick = e => { if (e.target === o) o.remove(); };
  o.innerHTML = `<div class="modal"><h2>New donation</h2><p class="sub">Tell us what you’d like to share.</p>
    ${kindSeg()}<div class="rules" id="kr"></div>
    <form id="df"><div id="kf"></div><button class="btn btn-accent">Share this donation</button></form><div class="err" id="de"></div></div>`;
  document.body.append(o);
  const bodyOf = bindKindForm(o, types);
  $('#df', o).onsubmit = async e => {
    e.preventDefault();
    try {
      const d = await api('donations', 'POST', bodyOf(e.target));
      o.remove(); toast('Donation shared. Thank you! 💚'); dashboard();
      receiptModal(d.id).catch(er => toast(er.message, true));
    } catch (er) { $('#de', o).textContent = er.message; }
  };
}

/* ================================================================ receipt + tax document (Decorator)  */
async function receiptModal(id) {
  const r = await api(`donations/${id}/documents`);
  const rc = r.receipt, d = rc.donation, t = r.taxDocument;
  const row = (k, v) => `<div class="rc-row"><span>${k}</span><b>${esc(v)}</b></div>`;
  const o = document.createElement('div');
  o.className = 'overlay';
  o.onclick = e => { if (e.target === o) o.remove(); };
  o.innerHTML = `<div class="modal receipt">
    <div class="tabs no-print"><button data-d="rc" class="on">Receipt</button><button data-d="tx">Tax document</button></div>
    <div data-doc="rc">
      <div class="rc-head"><div class="rc-icon">🧾</div><h2>Donation receipt</h2><p class="sub">${esc(rc.organization)}</p></div>
      <div class="rc-no">${esc(rc.receiptNo)}</div>
      <div class="rc-block">${row('Date', d.donationDate)}${row('Donor', rc.donorName)}${row('E-mail', rc.donorEmail)}${rc.donorAddress ? row('Address', rc.donorAddress) : ''}</div>
      <div class="rc-block">${row('Type', d.type)}${row('Description', d.description)}${row('Quantity', d.quantity + ' ' + d.unit)}${d.expiryDate < '9999' ? row('Expires', d.expiryDate) : ''}${row('Status', d.status.replace('_', ' ').toLowerCase())}</div>
      <p class="rc-thanks">Thank you for helping us turn surplus into meals. 💚</p>
    </div>
    <div data-doc="tx" class="hidden">
      <div class="rc-head"><div class="rc-icon">📄</div><h2>${esc(t.documentType)}</h2><p class="sub">${esc(rc.organization)}</p></div>
      <div class="rc-block">${row('Donation ID', '#' + t.donationId)}${row('Donor ID', t.donorId)}${row('Donation type', t.donationType)}${row('Quantity', t.quantity + ' ' + t.unit)}${row('Donation date', t.donationDate)}${row('Status', t.status.replace('_', ' ').toLowerCase())}</div>
      <div class="rc-block">${t.donationType === 'CASH' ? row('Tax deduction rate', Math.round(t.rate * 100) + '%') + row('Deductible amount', fmt(t.deductible) + ' ' + t.unit) : '<p class="rc-thanks" style="border:0;padding:0">Only cash donations are tax deductible.</p>'}</div>
    </div>
    <div class="rc-actions no-print"><button class="btn btn-ghost" data-print>🖨️ Print</button><button class="btn btn-accent" data-close>Close</button></div></div>`;
  document.body.append(o);
  o.querySelectorAll('.tabs [data-d]').forEach(b => b.onclick = () => {
    o.querySelectorAll('.tabs [data-d]').forEach(x => x.classList.toggle('on', x === b));
    o.querySelectorAll('[data-doc]').forEach(x => x.classList.toggle('hidden', x.dataset.doc !== b.dataset.d));
  });
  $('[data-print]', o).onclick = () => window.print();
  $('[data-close]', o).onclick = () => o.remove();
}

/* ================================================================ pay (Adapter)  */
function payModal(donationId) {
  const o = document.createElement('div');
  o.className = 'overlay';
  o.onclick = e => { if (e.target === o) o.remove(); };
  o.innerHTML = `<div class="modal"><h2>Pay donation #${donationId}</h2><p class="sub">Choose how you would like to pay.</p>
    ${seg('m', [['CARD', '💳 Bank card'], ['WALLET', '📱 E-wallet']], 'CARD')}
    <form id="pf2"><div class="field"><label id="al">Card number</label><input name="account" required autofocus></div>
    <p class="hint" id="ah" style="text-align:left;margin:-6px 0 12px"></p>
    <button class="btn btn-accent">Pay now</button></form><div id="pr"></div></div>`;
  document.body.append(o);
  let method = 'CARD';
  const draw = () => {
    o.querySelectorAll('.seg [data-v]').forEach(b => b.classList.toggle('on', b.dataset.v === method));
    $('#al', o).textContent = method === 'CARD' ? 'Card number' : 'Wallet phone number';
    $('[name=account]', o).placeholder = method === 'CARD' ? '4111 1111 1111 1111' : '01012345678';
    $('#ah', o).textContent = method === 'CARD' ? 'Test card: 4111 1111 1111 1111 (any other number is declined).' : 'Test wallet: 01012345678 (starts with 010, 011, 012 or 015).';
  };
  o.querySelectorAll('.seg [data-v]').forEach(b => b.onclick = () => { method = b.dataset.v; draw(); });
  draw();
  $('#pf2', o).onsubmit = async e => {
    e.preventDefault();
    try {
      const p = await api(`donations/${donationId}/pay`, 'POST', { method, account: new FormData(e.target).get('account') });
      $('#pr', o).innerHTML = `<div class="result ${p.status === 'PAID' ? 'good' : 'bad'}">${p.status === 'PAID' ? '✅ Approved' : '❌ Declined'} — ${esc(p.method)}${p.transactionRef ? `<small>${esc(p.transactionRef)}</small>` : ''}</div>`;
      if (p.status === 'PAID') { toast('Payment received. Thank you! 💚'); if (S.tab === 'payments' || S.tab === 'mine') again(); }
    } catch (er) { $('#pr', o).innerHTML = `<div class="result bad">${esc(er.message)}</div>`; }
  };
}

const payTag = s => `<span class="tag t-${s}">${s.toLowerCase()}</span>`;

async function paymentsView(main) {
  const isAdmin = S.user.role === 'ADMIN';
  const [pay, don] = await Promise.all([api('payments'), api('donations')]);
  const cash = don.filter(d => d.type === 'CASH');
  main.innerHTML = head('Payments', isAdmin ? 'Every payment made on the platform.' : 'Pay your cash donations by card or e-wallet.') +
    (!pay.enabled ? `<div class="notice">⚠️ The Payments module is switched off (see Features).</div>` : '') +
    (isAdmin ? '' : `<div class="panel"><h3>Your cash donations</h3>${cash.length ? `<div class="list">${cash.slice().reverse().map(d => `<div class="item"><div><b>${esc(d.description)}</b><small>#${d.id} · ${d.quantity} ${esc(d.unit)} · ${d.donationDate}</small></div><button class="btn btn-accent btn-sm" data-pay="${d.id}">💳 Pay</button></div>`).join('')}</div>` : empty('💵', 'No cash donations yet. Create one with the “Cash” tab.')}</div>`) +
    `<div class="panel tw"><h3>Payment history</h3>${pay.payments.length ? `<table><tr><th>#</th><th>Donation</th><th>Amount</th><th>Method</th><th>Status</th><th>Reference</th><th>When</th><th></th></tr>${pay.payments.slice().reverse().map(p => `<tr>
      <td>${p.id}</td><td>#${p.donationId}</td><td>${fmt(p.amount)}</td><td>${esc(p.method)}</td><td>${payTag(p.status)}</td><td><small>${esc(p.transactionRef || '—')}</small></td><td><small>${esc(p.paidAt.replace('T', ' ').slice(0, 16))}</small></td>
      <td>${p.status === 'PAID' ? `<button class="btn btn-danger btn-sm" data-refund="${p.id}">Refund</button>` : ''}</td></tr>`).join('')}</table>` : empty('🧾', 'No payments yet.')}</div>`;
  main.querySelectorAll('[data-pay]').forEach(b => b.onclick = () => payModal(+b.dataset.pay));
  main.querySelectorAll('[data-refund]').forEach(b => b.onclick = guard(async () => {
    const r = await api(`payments/${b.dataset.refund}/refund`, 'POST');
    toast(r.refunded ? 'Refunded through the same provider' : 'Refund refused', !r.refunded); again();
  }));
}

/* ================================================================ docs list (Decorator, donor)  */
async function docsView(main) {
  const isDonor = S.user.role === 'DONOR';
  const [l, tax] = await Promise.all([api('donations'), isDonor ? api('tax') : null]);
  main.innerHTML = head(isDonor ? 'Receipts & tax' : 'Documents', 'Open the receipt or the tax document of any donation.') +
    (isDonor ? `<div class="mini"><div class="stat"><div class="n">${fmt(tax.cashTotal)}</div><div class="l">Cash donated</div></div><div class="stat"><div class="n">${Math.round(tax.rate * 100)}%</div><div class="l">Deductible share</div></div><div class="stat"><div class="n">${fmt(tax.deductible)}</div><div class="l">Tax deduction</div></div></div>` : '') +
    (l.length ? `<div class="list">${l.slice().reverse().map((d, i) => `<div class="item" style="animation-delay:${i * 30}ms"><div><b>${esc(d.description)}</b><small>#${d.id} · ${esc(d.type)} · ${d.quantity} ${esc(d.unit)} · ${d.donationDate}</small></div><div class="inline" style="flex:none">${tag(d.status)}<button class="btn btn-ghost btn-sm" data-doc="${d.id}">Open documents</button></div></div>`).join('')}</div>` : empty('🧾', 'No donations yet.'));
  main.querySelectorAll('[data-doc]').forEach(b => b.onclick = guard(() => receiptModal(b.dataset.doc)));
}

/* ================================================================ events (Core module)  */
async function eventsView(main) {
  const isAdmin = S.user.role === 'ADMIN';
  const { events } = await api('events');
  main.innerHTML = head('Events', isAdmin ? 'Create events, see who signed up and send reminders.' : 'Sign up for a food drive or a distribution day.') +
    (isAdmin ? `<div class="panel"><h3>New event</h3><form class="inline" id="ef"><input name="title" placeholder="Title, e.g. Food drive" required><input name="date" type="date" required><input name="location" placeholder="Location"><input name="capacity" type="number" min="1" placeholder="Capacity" required style="max-width:130px"><button class="btn btn-accent">Create</button></form></div>` : '') +
    (events.length ? `<div class="cards">${events.map((e, i) => `<article class="card" style="animation-delay:${i * 50}ms">
      <div style="display:flex;justify-content:space-between;align-items:center"><span class="pill">📅 ${e.date}</span>${e.joined ? '<span class="tag t-AVAILABLE">you’re in</span>' : e.attendees >= e.capacity ? '<span class="tag t-EXPIRED">full</span>' : ''}</div>
      <h3>${esc(e.title)}</h3><div class="meta"><span>📍 ${esc(e.location || 'TBA')}</span><span>#${e.id}</span></div>
      <div><div class="meta"><span>${e.attendees} of ${e.capacity} places taken</span></div><div class="bar"><i style="width:${Math.min(100, e.attendees / e.capacity * 100)}%"></i></div></div>
      ${isAdmin && e.names && e.names.length ? `<div class="meta">${e.names.map(esc).join(' · ')}</div>` : ''}
      <div class="foot">${isAdmin ? `<button class="btn btn-ghost btn-sm" data-remind="${e.id}">📣 Send reminders</button>` : '<span></span>'}
        ${e.joined || e.attendees >= e.capacity ? '' : `<button class="btn btn-primary btn-sm" data-join="${e.id}">Sign me up</button>`}</div></article>`).join('')}</div>` : empty('📅', 'No events yet.'));
  if (isAdmin) $('#ef').onsubmit = guard(async e => { e.preventDefault(); await api('events', 'POST', Object.fromEntries(new FormData(e.target))); toast('Event created'); again(); });
  main.querySelectorAll('[data-join]').forEach(b => b.onclick = guard(async () => { await api(`events/${b.dataset.join}/register`, 'POST'); toast('You’re signed up ✅'); again(); }));
  main.querySelectorAll('[data-remind]').forEach(b => b.onclick = guard(async () => { const r = await api(`events/${b.dataset.remind}/remind`, 'POST'); toast(`${r.sent} reminder${r.sent === 1 ? '' : 's'} sent (see Notifications)`); }));
}

/* ================================================================ volunteer hours + beneficiary impact (Core modules)  */
async function hoursView(main) {
  const v = await api('volunteer');
  main.innerHTML = head('Hours & certificate', 'Tasks given to you, the hours you logged and your certificate.') +
    `<div class="mini"><div class="stat"><div class="n">${fmt(v.totalHours)}</div><div class="l">Hours logged</div></div><div class="stat"><div class="n">${v.tasks.length}</div><div class="l">Tasks</div></div><div class="stat"><div class="n">${v.skills.length}</div><div class="l">Skills</div></div></div>
    <div class="row"><div class="panel"><h3>Log hours</h3><form class="inline" id="hf"><input name="hours" type="number" min="0.1" step="any" placeholder="Hours, e.g. 2.5" required><button class="btn btn-accent">Log</button></form>
      <h3 style="margin-top:22px">Your tasks</h3>${v.tasks.length ? `<div class="list">${v.tasks.map(t => `<div class="item"><div><b>${esc(t.description)}</b><small>${t.hours}h${t.requiredSkills ? ' · needs ' + esc(t.requiredSkills) : ''}</small></div></div>`).join('')}</div>` : '<p class="hint" style="text-align:left">No tasks yet. An admin can assign you one that matches your skills.</p>'}</div>
    <div class="panel"><h3>Certificate</h3>${term(v.certificate)}<button class="btn btn-ghost btn-sm" id="pc">🖨️ Print</button></div></div>`;
  $('#hf').onsubmit = guard(async e => { e.preventDefault(); await api('volunteer/hours', 'POST', Object.fromEntries(new FormData(e.target))); toast('Hours saved'); again(); });
  $('#pc').onclick = () => window.print();
}

async function impactView(main) {
  const b = await api('beneficiary');
  main.innerHTML = head('My impact', 'What you asked for and what you have received so far.') +
    `<div class="row"><div class="panel"><h3>Needs & requests</h3>${term(b.needs)}</div><div class="panel"><h3>Impact</h3><p>${esc(b.impact)}</p></div></div>
    <div class="panel"><h3>Distributions to you</h3>${b.distributions.length ? `<div class="list">${b.distributions.map(d => `<div class="item"><div><b>Donation #${d.donationId}</b><small>${d.date}</small></div><span class="pill">${fmt(d.quantity)}</span></div>`).join('')}</div>` : empty('📦', 'Nothing handed out to you yet.')}</div>`;
}

/* ---- the volunteer's assignments: shows the State machine at work (claimed → picked up → delivered) */
async function tasksView(main) {
  const t = await api('assignments');
  const rows = await Promise.all(t.slice().reverse().map(async x => {
    const id = (x.match(/#(\d+)/) || [])[1];
    let status = null;
    if (id) { try { status = (await api('donations/' + id)).donation.status; } catch { } }
    return { x, id, status };
  }));
  main.innerHTML = head('My assignments', 'Pick it up, then deliver it.') +
    (rows.length ? `<div class="list">${rows.map((r, i) => `<div class="item" style="animation-delay:${i * 40}ms"><div>${esc(r.x)}${r.status ? `<small>${tag(r.status)}</small>` : ''}</div>
      ${r.status === 'CLAIMED' ? `<button class="btn btn-primary btn-sm" data-act="pickUp" data-id="${r.id}">Mark picked up</button>` : r.status === 'PICKED_UP' ? `<button class="btn btn-accent btn-sm" data-act="deliver" data-id="${r.id}">Mark delivered</button>` : ''}</div>`).join('')}</div>` : empty('🚲', 'No assignments yet — claim a pickup to begin.'));
  main.querySelectorAll('[data-act]').forEach(b => b.onclick = guard(async () => {
    await api(`donations/${b.dataset.id}/transition`, 'POST', { action: b.dataset.act });
    toast(b.dataset.act === 'pickUp' ? 'Marked as picked up 🎉' : 'Delivered. Thank you! 💚'); again();
  }));
}

/* ================================================================ ADMIN: add a donation for a donor  */
async function factoryView(main) {
  const [users, types] = await Promise.all([api('users'), api('types')]);
  const donors = users.filter(u => u.role === 'DONOR');
  main.innerHTML = head('Add donation', 'Record a donation on behalf of a donor.') +
    `<div class="panel" style="max-width:640px">${donors.length ? `<form id="ff"><div class="field"><label>Donor</label><select name="donorId">${opts(donors, userOpt)}</select></div>${kindSeg()}<div class="rules" id="kr"></div><div id="kf" style="margin-top:12px"></div><button class="btn btn-accent">Save donation</button></form><div id="fr"></div>` : empty('🍲', 'Register a donor first.')}</div>`;
  if (!donors.length) return;
  const bodyOf = bindKindForm(main, types);
  $('#ff').onsubmit = async e => {
    e.preventDefault();
    try {
      const d = await api('donations', 'POST', bodyOf(e.target));
      $('#fr').innerHTML = `<div class="result good">✅ Saved #${d.id}: ${esc(d.type)} · ${d.quantity} ${esc(d.unit)}<small>${esc(d.description)}</small></div>`;
    } catch (er) { $('#fr').innerHTML = `<div class="result bad">${esc(er.message)}</div>`; }
  };
}

/* ================================================================ ADMIN: donation progress  */
const NODE = { AVAILABLE: [20, 30], CLAIMED: [250, 30], PICKED_UP: [480, 30], DELIVERED: [710, 30], EXPIRED: [250, 170] };
const EDGE = {
  'AVAILABLE>CLAIMED': 'M150 54 L250 54', 'CLAIMED>PICKED_UP': 'M380 54 L480 54', 'PICKED_UP>DELIVERED': 'M610 54 L710 54',
  'AVAILABLE>EXPIRED': 'M85 78 Q85 194 250 194', 'CLAIMED>EXPIRED': 'M315 78 L315 170'
};
const EDGE_LABEL = { 'AVAILABLE>CLAIMED': [200, 44], 'CLAIMED>PICKED_UP': [430, 44], 'PICKED_UP>DELIVERED': [660, 44], 'AVAILABLE>EXPIRED': [120, 168], 'CLAIMED>EXPIRED': [338, 128] };
const STEP = { claim: 'Claim', pickUp: 'Pick up', deliver: 'Deliver', expire: 'Expire' };

async function stateView(main) {
  const [{ states }, don] = await Promise.all([api('states'), api('donations')]);
  const count = {}; don.forEach(d => count[d.status] = (count[d.status] || 0) + 1);
  const edges = [];
  states.forEach(st => Object.entries(st.transitions).forEach(([a, r]) => { if (r.to) edges.push([st.state, r.to, a]); }));
  const svg = `<svg viewBox="0 0 860 240" class="sm" role="img" aria-label="How a donation moves"><defs><marker id="ar" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0 0L10 5L0 10z" fill="currentColor"/></marker></defs>
    ${edges.map(([f, t, a]) => { const k = f + '>' + t; return EDGE[k] ? `<path d="${EDGE[k]}" class="edge" marker-end="url(#ar)"/><text x="${EDGE_LABEL[k][0]}" y="${EDGE_LABEL[k][1]}" class="elabel">${STEP[a].toLowerCase()}</text>` : ''; }).join('')}
    ${states.map(st => { const [x, y] = NODE[st.state]; const final = !Object.values(st.transitions).some(r => r.to);
      return `<g class="node n-${st.state} ${final ? 'final' : ''}"><rect x="${x}" y="${y}" width="130" height="48" rx="14"/><text x="${x + 65}" y="${y + 22}" class="nt">${st.state.replace('_', ' ').toLowerCase()}</text><text x="${x + 65}" y="${y + 38}" class="ns">${count[st.state] || 0} donation${(count[st.state] || 0) === 1 ? '' : 's'}</text></g>`; }).join('')}</svg>`;
  main.innerHTML = head('Donation progress', 'How donations move from available to delivered.') +
    `<div class="panel"><h3>Life of a donation</h3>${svg}</div><div id="sr"></div>
    <div class="panel tw"><h3>Move a donation</h3>${don.length ? `<table><tr><th>#</th><th>Donation</th><th>Status</th><th>Next step</th></tr>${don.slice().reverse().map(d => `<tr><td>${d.id}</td><td><b>${esc(d.description)}</b></td><td>${tag(d.status)}</td>
      <td><div class="inline" style="gap:6px">${Object.entries(STEP).map(([v, l]) => `<button class="btn btn-ghost btn-sm" data-do="${v}" data-id="${d.id}">${l}</button>`).join('')}</div></td></tr>`).join('')}</table>` : empty('🚦', 'No donations yet.')}</div>`;
  main.querySelectorAll('[data-do]').forEach(b => b.onclick = async () => {
    try {
      const d = await api(`donations/${b.dataset.id}/transition`, 'POST', { action: b.dataset.do });
      toast(`#${d.id} is now ${d.status.replace('_', ' ').toLowerCase()}`); again();
    } catch (er) {
      $('#sr').innerHTML = `<div class="result bad" style="margin-bottom:18px">#${b.dataset.id}: ${esc(er.message)}</div>`;
    }
  });
}

/* ================================================================ ADMIN: edit history with undo  */
async function commandView(main) {
  const [c, users, types, don] = await Promise.all([api('commands'), api('users'), api('types'), api('donations')]);
  const donors = users.filter(u => u.role === 'DONOR');
  const tomorrow = new Date(Date.now() + 864e5).toISOString().slice(0, 10);
  main.innerHTML = head('Edit history', 'Add, change or delete donations here, and undo the last change if needed.') +
    `<div class="row3">
      <div class="panel"><h3>Add</h3>${donors.length ? `<form id="c1"><div class="field"><label>Donor</label><select name="donorId">${opts(donors, userOpt)}</select></div>
        <div class="field"><label>Type</label><select name="type">${opts(types, t => `<option>${esc(t)}</option>`)}</select></div>
        <div class="field"><label>Description</label><input name="description" required></div>
        <div class="row"><div class="field"><label>Qty</label><input name="quantity" type="number" min="0.1" step="any" required></div><div class="field"><label>Unit</label><input name="unit" required></div></div>
        <div class="field"><label>Expiry</label><input name="expiryDate" type="date" value="${tomorrow}" required></div><button class="btn btn-accent">Add donation</button></form>` : '<p class="hint">Register a donor first.</p>'}</div>
      <div class="panel"><h3>Change status</h3>${don.length ? `<form id="c2"><div class="field"><label>Donation</label><select name="donationId">${opts(don, donOpt)}</select></div>
        <div class="field"><label>New status</label><select name="status">${opts(['AVAILABLE', 'CLAIMED', 'PICKED_UP', 'DELIVERED', 'EXPIRED'], s => `<option value="${s}">${s.replace('_', ' ').toLowerCase()}</option>`)}</select></div><button class="btn btn-accent">Change status</button></form>
        <p class="hint" style="text-align:left">Sets the status directly, without the usual order of steps.</p>` : '<p class="hint">No donations yet.</p>'}</div>
      <div class="panel"><h3>Delete</h3>${don.length ? `<form id="c3"><div class="field"><label>Donation</label><select name="donationId">${opts(don, donOpt)}</select></div><button class="btn btn-danger" style="width:100%">Delete donation</button></form>
        <p class="hint" style="text-align:left">If you undo a delete, the donation comes back with a new number.</p>` : '<p class="hint">No donations yet.</p>'}</div></div>
    <div class="panel"><div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px"><h3 style="margin:0">Recent changes <small class="muted">(newest first)</small></h3><button class="btn btn-primary btn-sm" id="un" ${c.canUndo ? '' : 'disabled'}>↩️ Undo last change</button></div>
      ${c.history.length ? `<div class="list">${c.history.map((h, i) => `<div class="item ${i === 0 ? 'top' : ''}"><div>${esc(h)}</div>${i === 0 ? '<span class="pill">next to undo</span>' : ''}</div>`).join('')}</div>` : empty('↩️', 'No changes made here yet.')}</div>`;
  const run = (id, action) => { const f = $(id); if (f) f.onsubmit = guard(async e => { e.preventDefault(); await api('commands', 'POST', { action, ...Object.fromEntries(new FormData(e.target)) }); toast('Done'); again(); }); };
  run('#c1', 'create'); run('#c2', 'status'); run('#c3', 'delete');
  $('#un').onclick = guard(async () => { const r = await api('commands/undo', 'POST'); toast(r.undone ? 'Undone: ' + r.label : 'Nothing to undo', !r.undone); again(); });
}

/* ================================================================ ADMIN: activity feed  */
async function observerView(main) {
  const a = await api('activity');
  const T = { CREATED: 'AVAILABLE', UPDATED: 'PICKED_UP', STATUS_CHANGED: 'CLAIMED', REMOVED: 'EXPIRED' };
  main.innerHTML = head('Activity', 'Everything that happens to donations, as it happens.') +
    `<div class="panel"><h3>Live feed <small class="muted">· refreshes every 3 s</small></h3><div class="list" id="feed">${a.events.length ? a.events.map(e => `<div class="item"><div><span class="tag t-${T[e.type]}">${e.type.replace('_', ' ').toLowerCase()}</span> &nbsp;<b>#${e.donationId}</b> ${esc(e.description)}<small>${e.previousStatus ? esc(e.previousStatus.replace('_', ' ').toLowerCase()) + ' → ' : ''}${esc(e.status.replace('_', ' ').toLowerCase())} · ${esc(e.at.replace('T', ' ').slice(0, 19))}</small></div></div>`).join('') : empty('📡', 'Nothing yet since the server started. Create or change a donation and it will appear here.')}</div></div>`;
  clearInterval(window.feedTimer);   // only ever one refresh timer
  window.feedTimer = setInterval(() => { if (S.tab !== 'observer') return clearInterval(window.feedTimer); again(); }, 3000);
}

/* ================================================================ ADMIN: notification settings  */
async function strategyView(main) {
  const s = await api('strategy');
  const chan = (t, cur, title, text) => `<div class="panel"><h3>${title}</h3><p class="muted" style="margin-bottom:12px">${text}</p>${seg(t, [['APP', '🔔 In-app'], ['EMAIL', '✉️ E-mail']], cur)}</div>`;
  main.innerHTML = head('Notification settings', 'Choose how messages are delivered.') +
    `<div class="row">${chan('donor', s.donor, 'Messages to donors', 'Sent when a donation is created, changes status or is removed.')}${chan('admin', s.admin, 'Messages to the admin', 'Sent for every change. E-mail needs an internet connection and gives up after 5 seconds.')}</div>
    <div class="panel"><h3>Send a test message</h3><form class="inline" id="sf"><select name="target" style="max-width:210px"><option value="donor">Donor setting</option><option value="admin">Admin setting</option></select>
      <input name="recipient" placeholder="Recipient e-mail" required><input name="message" placeholder="Message" value="Hello from Food Rescue" required><button class="btn btn-accent">Send</button></form><div id="sr" style="margin-top:12px"></div></div>`;
  main.querySelectorAll('.seg').forEach(g => g.querySelectorAll('[data-v]').forEach(b => b.onclick = guard(async () => {
    await api('strategy', 'PUT', { target: g.dataset.seg, channel: b.dataset.v }); toast(`${g.dataset.seg === 'donor' ? 'Donor' : 'Admin'} messages now go ${b.dataset.v === 'APP' ? 'in-app' : 'by e-mail'}`); again();
  })));
  $('#sf').onsubmit = guard(async e => {
    e.preventDefault(); $('#sr').innerHTML = '<p class="muted">Sending…</p>';
    const r = await api('strategy/test', 'POST', Object.fromEntries(new FormData(e.target)));
    $('#sr').innerHTML = `<div class="result ${r.success ? 'good' : 'bad'}">${r.success ? '✅ Sent' : '❌ Not sent'} (${r.channel === 'APP' ? 'in-app' : 'e-mail'})<small>${esc(r.details)}</small></div>`;
  });
}

/* ================================================================ ADMIN: access log + impact report  */
async function proxyView(main) {
  const [log, v] = await Promise.all([api('proxy/log'), api('proxy/report')]);
  const logHtml = l => l.length ? l.map(x => `<div class="logline ${x.includes(' DENIED') ? 'denied' : 'allowed'}">${esc(x.replace('T', ' ').replace(/\.\d+/, ''))}</div>`).join('') : '<p class="hint">Nothing yet.</p>';
  main.innerHTML = head('Access & impact report', 'Who tried admin actions, and a summary of the whole platform.') +
    `<div class="panel"><div style="display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap;margin-bottom:12px"><h3 style="margin:0">Impact report</h3>
      <div class="inline" style="flex:none"><span class="tag ${v.loaded ? 't-AVAILABLE' : 't-CLAIMED'}">${v.loaded ? 'ready' : 'not generated yet'}</span><button class="btn btn-primary btn-sm" data-vp="generate">${v.loaded ? 'View report' : 'Generate report'}</button><button class="btn btn-ghost btn-sm" data-vp="refresh" ${v.loaded ? '' : 'disabled'}>Refresh data</button></div></div>
      <div id="vr"><p class="muted">The report counts donations, users, requests and assignments. It is only calculated when you ask for it.</p></div></div>
    <div class="row"><div class="panel"><h3>Check the access rules</h3><p class="muted" style="margin-bottom:12px">See what happens when a donor, a volunteer or a visitor who is not signed in tries an admin action.</p><button class="btn btn-ghost" id="sim" style="margin-bottom:12px">Run the check</button><div id="simr"></div></div>
    <div class="panel"><h3>Access log <small class="muted">(latest ${log.log.length})</small></h3><div class="logbox">${logHtml(log.log)}</div></div></div>`;
  $('#sim').onclick = guard(async () => {
    const r = await api('proxy/simulate', 'POST');
    $('#simr').innerHTML = `<div class="list">${r.attempts.map(a => `<div class="item"><div><b>${esc(a.who)}</b><small>${a.action === 'listUsers' ? 'View all users' : 'View impact report'} → ${esc(a.message)}</small></div><span class="tag ${a.allowed ? 't-AVAILABLE' : 't-EXPIRED'}">${a.allowed ? 'allowed' : 'denied'}</span></div>`).join('')}</div>`;
    const l = await api('proxy/log'); $('.logbox', main).innerHTML = logHtml(l.log);
  });
  const showReport = (r, fresh) => {
    const rp = r.report;
    $('#vr').innerHTML = `<div class="mini" style="margin-bottom:10px"><div class="stat"><div class="n">${rp.totalDonations}</div><div class="l">Donations</div></div><div class="stat"><div class="n">${rp.totalUsers}</div><div class="l">Users</div></div><div class="stat"><div class="n">${rp.totalFoodRequests}</div><div class="l">Food requests</div></div><div class="stat"><div class="n">${rp.totalVolunteerAssignments}</div><div class="l">Assignments</div></div></div>
      <p class="muted">${fresh ? 'Calculated just now' : 'Showing the saved copy'} · ${esc(rp.generatedAt.slice(0, 19).replace('T', ' '))} UTC</p>${term(rp.summary)}`;
  };
  main.querySelectorAll('[data-vp]').forEach(b => b.onclick = guard(async () => {
    if (b.dataset.vp === 'refresh') await api('proxy/report', 'POST', { action: 'invalidate' });
    else if (!v.exists) await api('proxy/report', 'POST', { action: 'create' });
    const r = await api('proxy/report', 'POST', { action: 'read' });
    showReport(r, !r.wasLoaded);
    const st = await api('proxy/report');
    main.querySelector('.tag').className = 'tag t-AVAILABLE'; main.querySelector('.tag').textContent = 'ready';
    b.textContent = b.dataset.vp === 'refresh' ? 'Refresh data' : 'View report'; main.querySelector('[data-vp=refresh]').disabled = !st.loaded;
  }));
}

/* ================================================================ ADMIN: reports  */
async function templateView(main) {
  const t = await api('templates');
  const PAGE = { users: 'Users', donationRecords: 'Donation records', donationTypes: 'Donation types', payments: 'Payments', reports: 'Summary' };
  const REP = { donation: 'Donations', payment: 'Payments', volunteerHours: 'Volunteer hours', beneficiaryImpact: 'Beneficiary impact' };
  main.innerHTML = head('Reports', 'Print-ready lists and summaries of the platform.') +
    `<div class="row"><div class="panel"><h3>Lists</h3><div class="chips">${t.pages.map(p => `<button class="btn btn-ghost btn-sm" data-page="${p.id}">${PAGE[p.id]}</button>`).join('')}</div>
      <div class="field" style="margin-top:12px"><label>Report included in “Summary”</label><select id="pg-rep">${t.reports.map(r => `<option value="${r.id}">${REP[r.id]}</option>`).join('')}</select></div></div>
    <div class="panel"><h3>Reports</h3><div class="chips">${t.reports.map(r => `<button class="btn btn-ghost btn-sm" data-rep="${r.id}">${REP[r.id]}${r.hasCharts ? ' 📊' : ''}</button>`).join('')}</div>
      <p class="hint" style="text-align:left">📊 The donations report also shows a chart by type.</p></div></div>
    <div class="panel"><h3 id="to-title">Result</h3><div id="to">${term('Choose a list or a report above.')}</div></div>`;
  const show = (title, out) => { $('#to-title').textContent = title; $('#to').innerHTML = term(out); $('#to').scrollIntoView({ behavior: 'smooth', block: 'nearest' }); };
  main.querySelectorAll('[data-page]').forEach(b => b.onclick = guard(async () => { const r = await api('templates/page', 'POST', { id: b.dataset.page, report: $('#pg-rep').value }); show(b.textContent, r.output); }));
  main.querySelectorAll('[data-rep]').forEach(b => b.onclick = guard(async () => { const r = await api('templates/report', 'POST', { id: b.dataset.rep }); show(b.textContent.replace(' 📊', '') + ' report', r.output); }));
}

/* ================================================================ ADMIN: quick actions  */
const friendly = h => h.replace(/^makeDonation.*/, 'Donation created').replace(/^payForDonation (#\d+)/, 'Payment for donation $1')
  .replace(/^claimDonation (#\d+)/, 'Donation $1 claimed').replace(/^assignVolunteer.*/, 'Task given to a volunteer')
  .replace(/^registerForEvent (#\d+)/, 'Someone followed donation $1').replace(/^distributeFood (#\d+)/, 'Donation $1 handed out')
  .replace(/^generateImpactReport.*/, 'Impact report generated');

async function facadeView(main) {
  const [f, users, don] = await Promise.all([api('facade'), api('users'), api('donations')]);
  const vols = users.filter(u => u.role === 'VOLUNTEER'), bens = users.filter(u => u.role === 'BENEFICIARY');
  main.innerHTML = head('Quick actions', 'Common jobs in one place.') +
    `<div class="row3">
      <div class="panel"><h3>Give a volunteer a task</h3>${vols.length ? `<form id="f1"><div class="field"><label>Volunteer</label><select name="volunteerId">${opts(vols, userOpt)}</select></div><div class="field"><label>Task</label><input name="task" placeholder="Deliver blankets to the shelter" required></div><button class="btn btn-accent">Give task</button></form>` : '<p class="hint">No volunteers yet.</p>'}</div>
      <div class="panel"><h3>Hand a donation to a beneficiary</h3>${don.length && bens.length ? `<form id="f2"><div class="field"><label>Donation</label><select name="id">${opts(don, donOpt)}</select></div><div class="field"><label>Beneficiary</label><select name="beneficiaryId">${opts(bens, userOpt)}</select></div><div class="field"><label>Quantity (blank = all)</label><input name="quantity" type="number" min="0.1" step="any"></div><button class="btn btn-accent">Hand out</button></form>` : '<p class="hint">Needs a donation and a beneficiary.</p>'}<div id="r2"></div></div>
      <div class="panel"><h3>Follow a donation</h3>${don.length ? `<form id="f3"><div class="field"><label>Donation</label><select name="id">${opts(don, donOpt)}</select></div><div class="inline"><button class="btn btn-accent" data-a="follow">Follow it</button><button class="btn btn-ghost" data-a="remind">Send reminders</button></div></form><div id="r3"></div>` : '<p class="hint">No donations yet.</p>'}</div></div>
    <div class="panel"><h3>Recent quick actions and donations made through the app</h3>${f.history.length ? `<div class="list">${f.history.slice().reverse().map(h => `<div class="item"><div>${esc(friendly(h))}</div><span>✓</span></div>`).join('')}</div>` : empty('🏛️', 'Nothing yet.')}</div>`;
  const f1 = $('#f1'); if (f1) f1.onsubmit = guard(async e => { e.preventDefault(); await api('facade/assign', 'POST', Object.fromEntries(new FormData(e.target))); toast('Task given — the volunteer sees it in My assignments'); again(); });
  const f2 = $('#f2'); if (f2) f2.onsubmit = async e => {
    e.preventDefault(); const b = Object.fromEntries(new FormData(e.target));
    try { await api(`donations/${b.id}/distribute`, 'POST', b); toast('Handed out'); again(); }
    catch (er) { $('#r2').innerHTML = `<div class="result bad" style="margin-top:10px">${esc(er.message)}</div>`; }
  };
  const f3 = $('#f3'); if (f3) f3.querySelectorAll('[data-a]').forEach(b => b.onclick = guard(async e => {
    e.preventDefault(); const id = new FormData(f3).get('id');
    if (b.dataset.a === 'follow') { const r = await api(`donations/${id}/follow`, 'POST'); $('#r3').innerHTML = `<p class="hint" style="text-align:left">Following: ${r.followers.map(esc).join(', ') || '—'}</p>`; again(); }
    else { const r = await api(`donations/${id}/remind`, 'POST'); toast(`${r.sent} reminder${r.sent === 1 ? '' : 's'} sent`); }
  }));
}

/* ================================================================ ADMIN: features on/off, volunteers, distributions  */
async function modulesView(main) {
  const [s, vols, dist, users] = await Promise.all([api('system'), api('volunteers'), api('distributions'), api('users')]);
  const volunteers = users.filter(u => u.role === 'VOLUNTEER');
  const MI = { Payments: '💳', Events: '📅', Volunteers: '🚲', Beneficiaries: '🤲' };
  main.innerHTML = head('Features', 'Switch parts of the platform on or off, and see volunteers and distributions.') +
    `<div class="mini">${s.modules.map(m => `<div class="stat"><div style="display:flex;justify-content:space-between;align-items:center"><b>${MI[m.name] || '🧱'} ${m.name}</b><label class="switch"><input type="checkbox" data-mod="${m.name.toLowerCase()}" ${m.enabled ? 'checked' : ''}><i></i></label></div><div class="l">${m.enabled ? 'on' : 'switched off'}</div></div>`).join('')}</div>
    <div class="row"><div class="panel tw"><h3>Volunteers</h3>${vols.volunteers.length ? `<table><tr><th>Name</th><th>Skills</th><th>Tasks</th><th>Hours</th></tr>${vols.volunteers.map(v => `<tr><td><b>${esc(v.name)}</b></td><td>${v.skills.map(esc).join(', ') || '—'}</td><td>${v.tasks}</td><td>${fmt(v.totalHours)}</td></tr>`).join('')}</table>` : empty('🚲', 'No volunteers yet.')}
      ${volunteers.length ? `<h3 style="margin-top:20px">Assign a task</h3><form id="vt"><div class="row"><div class="field"><label>Volunteer</label><select name="volunteerId">${opts(volunteers, userOpt)}</select></div><div class="field"><label>Hours</label><input name="hours" type="number" min="0.5" step="any" required></div></div>
      <div class="field"><label>Description</label><input name="description" required></div><div class="field"><label>Required skills (comma separated)</label><input name="requiredSkills" placeholder="driving, lifting"></div><button class="btn btn-accent">Assign</button></form><p class="hint" style="text-align:left">The volunteer must have every skill the task asks for.</p>` : ''}</div>
    <div class="panel tw"><h3>Distributions to beneficiaries</h3>${dist.distributions.length ? `<table><tr><th>#</th><th>Beneficiary</th><th>Donation</th><th>Quantity</th><th>Date</th></tr>${dist.distributions.map(d => `<tr><td>${d.id}</td><td><b>${esc(d.beneficiary)}</b></td><td>#${d.donationId}</td><td>${fmt(d.quantity)}</td><td>${d.date}</td></tr>`).join('')}</table>` : empty('📦', 'Nothing handed out yet. Use “Quick actions”.')}</div></div>`;
  main.querySelectorAll('[data-mod]').forEach(c => c.onchange = guard(async () => { await api('modules/' + c.dataset.mod, 'PUT', { enabled: c.checked }); toast(`${c.dataset.mod} ${c.checked ? 'switched on' : 'switched off'}`); again(); }));
  const vt = $('#vt'); if (vt) vt.onsubmit = guard(async e => { e.preventDefault(); await api('volunteer/tasks', 'POST', Object.fromEntries(new FormData(e.target))); toast('Task assigned'); again(); });
}

/* ================================================================ register */
Object.assign(VIEWS, {
  payments: paymentsView, adapter: paymentsView, docs: docsView, decorator: docsView, events: eventsView,
  hours: hoursView, impact: impactView, tasks: tasksView, factory: factoryView,
  state: stateView, command: commandView, observer: observerView, strategy: strategyView, proxy: proxyView,
  template: templateView, facade: facadeView, modules: modulesView
});

/* ═══════════════════════════════════════════════════════════
   FormaGest — noyau partagé : API, authentification, mise en page,
   composants (modale, pagination, pastilles) et utilitaires.
   Toutes les pages chargent ce fichier en premier.
   ═══════════════════════════════════════════════════════════ */
(function () {
  'use strict';

  // ── Icônes (style Lucide, tracé 24×24) ──────────────────────
  const ICONS = {
    dashboard: '<rect width="7" height="7" x="3" y="3" rx="1"/><rect width="7" height="7" x="14" y="3" rx="1"/><rect width="7" height="7" x="14" y="14" rx="1"/><rect width="7" height="7" x="3" y="14" rx="1"/>',
    book: '<path d="M12 7v14"/><path d="M3 18a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h5a4 4 0 0 1 4 4 4 4 0 0 1 4-4h5a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1h-6a3 3 0 0 0-3 3 3 3 0 0 0-3-3z"/>',
    layers: '<path d="m12.83 2.18a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83z"/><path d="m22 17.65-9.17 4.16a2 2 0 0 1-1.66 0L2 17.65"/><path d="m22 12.65-9.17 4.16a2 2 0 0 1-1.66 0L2 12.65"/>',
    user: '<circle cx="12" cy="8" r="5"/><path d="M20 21a8 8 0 0 0-16 0"/>',
    users: '<path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/>',
    clipboard: '<rect width="8" height="4" x="8" y="2" rx="1" ry="1"/><path d="M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2"/><path d="M12 11h4"/><path d="M12 16h4"/><path d="M8 11h.01"/><path d="M8 16h.01"/>',
    calendar: '<path d="M8 2v4"/><path d="M16 2v4"/><rect width="18" height="18" x="3" y="4" rx="2"/><path d="M3 10h18"/>',
    listchecks: '<path d="m3 17 2 2 4-4"/><path d="m3 7 2 2 4-4"/><path d="M13 6h8"/><path d="M13 12h8"/><path d="M13 18h8"/>',
    award: '<circle cx="12" cy="8" r="6"/><path d="M15.477 12.89 17 22l-5-3-5 3 1.523-9.11"/>',
    chart: '<path d="M3 3v16a2 2 0 0 0 2 2h16"/><path d="M18 17V9"/><path d="M13 17V5"/><path d="M8 17v-3"/>',
    bell: '<path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9"/><path d="M10.3 21a1.94 1.94 0 0 0 3.4 0"/>',
    search: '<circle cx="11" cy="11" r="8"/><path d="m21 21-4.3-4.3"/>',
    chevdown: '<path d="m6 9 6 6 6-6"/>',
    chevright: '<path d="m9 18 6-6-6-6"/>',
    chevleft: '<path d="m15 18-6-6 6-6"/>',
    plus: '<path d="M5 12h14"/><path d="M12 5v14"/>',
    download: '<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" x2="12" y1="15" y2="3"/>',
    upload: '<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" x2="12" y1="3" y2="15"/>',
    eye: '<path d="M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z"/><circle cx="12" cy="12" r="3"/>',
    eyeoff: '<path d="M10.733 5.076a10.744 10.744 0 0 1 11.205 6.575 1 1 0 0 1 0 .696 10.747 10.747 0 0 1-1.444 2.49"/><path d="M14.084 14.158a3 3 0 0 1-4.242-4.242"/><path d="M17.479 17.499a10.75 10.75 0 0 1-15.417-5.151 1 1 0 0 1 0-.696 10.75 10.75 0 0 1 4.446-5.143"/><path d="m2 2 20 20"/>',
    shield: '<path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z"/><path d="m9 12 2 2 4-4"/>',
    monitor: '<rect width="20" height="14" x="2" y="3" rx="2"/><line x1="8" x2="16" y1="21" y2="21"/><line x1="12" x2="12" y1="17" y2="21"/>',
    cap: '<path d="M21.42 10.922a1 1 0 0 0-.019-1.838L12.83 5.18a2 2 0 0 0-1.66 0L2.6 9.08a1 1 0 0 0 0 1.832l8.57 3.908a2 2 0 0 0 1.66 0z"/><path d="M22 10v6"/><path d="M6 12.5V16a6 3 0 0 0 12 0v-3.5"/>',
    mail: '<rect width="20" height="16" x="2" y="4" rx="2"/><path d="m22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7"/>',
    phone: '<path d="M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z"/>',
    pin: '<path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z"/><circle cx="12" cy="10" r="3"/>',
    building: '<rect width="16" height="20" x="4" y="2" rx="2"/><path d="M9 22v-4h6v4"/><path d="M8 6h.01"/><path d="M16 6h.01"/><path d="M12 6h.01"/><path d="M12 10h.01"/><path d="M12 14h.01"/><path d="M16 10h.01"/><path d="M16 14h.01"/><path d="M8 10h.01"/><path d="M8 14h.01"/>',
    x: '<path d="M18 6 6 18"/><path d="m6 6 12 12"/>',
    pencil: '<path d="M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z"/>',
    more: '<circle cx="12" cy="12" r="1"/><circle cx="19" cy="12" r="1"/><circle cx="5" cy="12" r="1"/>',
    help: '<circle cx="12" cy="12" r="10"/><path d="M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3"/><path d="M12 17h.01"/>',
    lock: '<rect width="18" height="11" x="3" y="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>',
    check: '<path d="M20 6 9 17l-5-5"/>',
    sliders: '<line x1="21" x2="14" y1="4" y2="4"/><line x1="10" x2="3" y1="4" y2="4"/><line x1="21" x2="12" y1="12" y2="12"/><line x1="8" x2="3" y1="12" y2="12"/><line x1="21" x2="16" y1="20" y2="20"/><line x1="12" x2="3" y1="20" y2="20"/><line x1="14" x2="14" y1="2" y2="6"/><line x1="8" x2="8" y1="10" y2="14"/><line x1="16" x2="16" y1="18" y2="22"/>',
    list: '<line x1="8" x2="21" y1="6" y2="6"/><line x1="8" x2="21" y1="12" y2="12"/><line x1="8" x2="21" y1="18" y2="18"/><line x1="3" x2="3.01" y1="6" y2="6"/><line x1="3" x2="3.01" y1="12" y2="12"/><line x1="3" x2="3.01" y1="18" y2="18"/>',
    folder: '<path d="M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.69-.9L9.6 3.9A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z"/>',
    table: '<path d="M12 3v18"/><rect width="18" height="18" x="3" y="3" rx="2"/><path d="M3 9h18"/><path d="M3 15h18"/>',
    info: '<circle cx="12" cy="12" r="10"/><path d="M12 16v-4"/><path d="M12 8h.01"/>',
    arrowleft: '<path d="m12 19-7-7 7-7"/><path d="M19 12H5"/>',
    trending: '<polyline points="22 7 13.5 15.5 8.5 10.5 2 17"/><polyline points="16 7 22 7 22 13"/>',
    sparkles: '<path d="M9.937 15.5A2 2 0 0 0 8.5 14.063l-6.135-1.582a.5.5 0 0 1 0-.962L8.5 9.936A2 2 0 0 0 9.937 8.5l1.582-6.135a.5.5 0 0 1 .963 0L14.063 8.5A2 2 0 0 0 15.5 9.937l6.135 1.581a.5.5 0 0 1 0 .964L15.5 14.063a2 2 0 0 0-1.437 1.437l-1.582 6.135a.5.5 0 0 1-.963 0z"/>'
  };

  function icon(name, size) {
    const s = size ? ` style="width:${size}px;height:${size}px"` : '';
    return `<svg class="i" viewBox="0 0 24 24"${s} aria-hidden="true">${ICONS[name] || ''}</svg>`;
  }

  // ── Utilitaires ─────────────────────────────────────────────
  function esc(value) {
    return String(value == null ? '' : value)
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
  }

  const $ = (sel, root) => (root || document).querySelector(sel);
  const $$ = (sel, root) => Array.from((root || document).querySelectorAll(sel));

  function debounce(fn, ms) {
    let t;
    return function (...args) { clearTimeout(t); t = setTimeout(() => fn.apply(this, args), ms); };
  }

  const MONTHS_SHORT = ['janv.', 'févr.', 'mars', 'avr.', 'mai', 'juin', 'juil.', 'août', 'sept.', 'oct.', 'nov.', 'déc.'];
  const MONTHS_LONG = ['janvier', 'février', 'mars', 'avril', 'mai', 'juin', 'juillet', 'août', 'septembre', 'octobre', 'novembre', 'décembre'];

  function parseDate(iso) {
    if (!iso) return null;
    const [y, m, d] = String(iso).slice(0, 10).split('-').map(Number);
    return new Date(y, m - 1, d);
  }

  /** "9–10 nov. 2026", "30 nov. – 2 déc. 2026" ou "21 nov. 2026". */
  function dateRange(startIso, endIso, withYear) {
    const a = parseDate(startIso), b = parseDate(endIso || startIso);
    if (!a) return '—';
    const y = withYear === false ? '' : ' ' + b.getFullYear();
    if (a.getTime() === b.getTime()) return `${a.getDate()} ${MONTHS_SHORT[a.getMonth()]}${y}`;
    if (a.getMonth() === b.getMonth() && a.getFullYear() === b.getFullYear())
      return `${a.getDate()}–${b.getDate()} ${MONTHS_SHORT[b.getMonth()]}${y}`;
    return `${a.getDate()} ${MONTHS_SHORT[a.getMonth()]} – ${b.getDate()} ${MONTHS_SHORT[b.getMonth()]}${y}`;
  }

  function euro(n) {
    return new Intl.NumberFormat('fr-FR', { style: 'currency', currency: 'EUR', maximumFractionDigits: 0 }).format(Number(n || 0));
  }

  function initials(first, last) {
    return ((first || '').trim()[0] || '') + ((last || '').trim()[0] || '');
  }

  function avatar(first, last, size, seed) {
    const colors = ['c1', 'c2', 'c3', 'c4', 'c5', 'c6'];
    const key = String(seed != null ? seed : (first || '') + (last || ''));
    let h = 0;
    for (let i = 0; i < key.length; i++) h = (h * 31 + key.charCodeAt(i)) >>> 0;
    const s = size ? `width:${size}px;height:${size}px;font-size:${Math.round(size * 0.34)}px` : '';
    return `<span class="av ${colors[h % colors.length]}" style="${s}">${esc(initials(first, last).toUpperCase())}</span>`;
  }

  const STATUS = {
    // formations
    PUBLIEE: ['Publiée', 'green'], BROUILLON: ['Brouillon', 'grey'],
    // sessions
    EN_COURS: ['En cours', 'blue'], CONFIRMEE: ['Confirmée', 'green'], A_VENIR: ['À venir', 'violet'],
    TERMINEE: ['Terminée', 'green'], ANNULEE: ['Annulée', 'red'],
    // formateurs
    DISPONIBLE: ['Disponible', 'green'], EN_SESSION: ['En session', 'blue'], INDISPONIBLE: ['Indisponible', 'grey'],
    // participants
    ACTIF: ['Actif', 'green'], INACTIF: ['Inactif', 'grey']
  };
  function pill(code) {
    const [label, tone] = STATUS[code] || [code, 'grey'];
    return `<span class="pill ${tone}">${esc(label)}</span>`;
  }

  const LABELS = {
    niveau: { FONDAMENTAUX: 'Fondamentaux', PERFECTIONNEMENT: 'Perfectionnement', EXPERT: 'Expert' },
    format: { PRESENTIEL: 'Présentiel', DISTANCE: 'À distance', HYBRIDE: 'Hybride' }
  };

  // ── Authentification & appels API ──────────────────────────
  const TOKEN_KEY = 'formagest.token';
  const Auth = {
    get token() { return localStorage.getItem(TOKEN_KEY) || sessionStorage.getItem(TOKEN_KEY); },
    save(token, remember) {
      this.clear();
      (remember ? localStorage : sessionStorage).setItem(TOKEN_KEY, token);
    },
    clear() { localStorage.removeItem(TOKEN_KEY); sessionStorage.removeItem(TOKEN_KEY); },
    logout() { this.clear(); location.href = 'login.html'; }
  };

  class ApiError extends Error {
    constructor(message, status, errors) { super(message); this.status = status; this.errors = errors || {}; }
  }

  async function api(path, opts) {
    const o = opts || {};
    const headers = { Accept: 'application/json' };
    if (o.body !== undefined) headers['Content-Type'] = 'application/json';
    if (Auth.token && !o.anonymous) headers.Authorization = 'Bearer ' + Auth.token;
    let res;
    try {
      res = await fetch('/api' + path, {
        method: o.method || 'GET', headers,
        body: o.body !== undefined ? JSON.stringify(o.body) : undefined
      });
    } catch (e) {
      throw new ApiError('Serveur injoignable. Vérifiez votre connexion.', 0);
    }
    if (res.status === 401 && !o.anonymous) { Auth.logout(); throw new ApiError('Session expirée', 401); }
    if (res.status === 204) return null;
    let data = null;
    try { data = await res.json(); } catch (e) { /* corps vide */ }
    if (!res.ok) throw new ApiError((data && data.message) || 'Une erreur est survenue', res.status, data && data.errors);
    return data;
  }

  function qs(params) {
    const p = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => { if (v !== undefined && v !== null && v !== '') p.set(k, v); });
    const s = p.toString();
    return s ? '?' + s : '';
  }

  // ── Notifications ───────────────────────────────────────────
  function toast(message, type) {
    let stack = $('.toast-stack');
    if (!stack) { stack = document.createElement('div'); stack.className = 'toast-stack'; document.body.appendChild(stack); }
    const t = document.createElement('div');
    t.className = 'toast ' + (type || '');
    t.textContent = message;
    stack.appendChild(t);
    setTimeout(() => t.remove(), 4200);
  }

  // ── Mise en page (sidebar + barre du haut) ──────────────────
  const NAV = [
    ['dashboard', 'Tableau de bord', 'index.html', 'dashboard', true],
    ['formations', 'Formations', 'formations.html', 'book', true],
    ['sessions', 'Sessions', 'sessions.html', 'layers', true],
    ['formateurs', 'Formateurs', 'formateurs.html', 'user', true],
    ['participants', 'Participants', 'participants.html', 'users', true],
    ['inscriptions', 'Inscriptions', 'bientot.html?page=Inscriptions', 'clipboard', false],
    ['planning', 'Planning', 'bientot.html?page=Planning', 'calendar', false],
    ['presences', 'Présences', 'bientot.html?page=Présences', 'listchecks', false],
    ['evaluations', 'Évaluations', 'bientot.html?page=Évaluations', 'award', false],
    ['statistiques', 'Statistiques', 'bientot.html?page=Statistiques', 'chart', false]
  ];

  const ROLE_LABEL = { ADMIN: 'Admin', FORMATEUR: 'Formateur', APPRENANT: 'Apprenant' };

  function sidebarHtml(active) {
    const items = NAV.map(([key, label, href, ic, ready]) =>
      `<a href="${href}" class="${key === active ? 'active' : ''}">${icon(ic)}<span>${esc(label)}</span>${ready ? '' : '<em class="soon">Bientôt</em>'}</a>`
    ).join('');
    return `
      <aside class="sidebar">
        <div class="brand"><span class="brand-mark">${icon('cap')}</span>FormaGest</div>
        <div class="nav-label">Espace de gestion</div>
        <nav class="nav">${items}</nav>
        <div class="sidebar-spacer"></div>
        <div class="help-card">
          <div class="h">${icon('help')} Besoin d'un coup de main ?</div>
          <p>Consultez le guide ou contactez le support.</p>
          <a href="mailto:support@academieforma.fr">Centre d'aide</a>
        </div>
        <div class="org"><span class="av c1">AF</span><div><b>Académie Forma</b><span>Organisme de formation</span></div></div>
      </aside>`;
  }

  function topbarHtml(crumbs, user) {
    const trail = ['Espace de gestion'].concat(crumbs || []);
    const crumbHtml = trail.map((c, i) =>
      (i ? icon('chevright') : '') + (i === trail.length - 1 ? `<b>${esc(c)}</b>` : `<span>${esc(c)}</span>`)
    ).join('');
    let right;
    if (user) {
      right = `
        <button class="bell" title="Notifications" type="button">${icon('bell', 20)}<span class="dot"></span></button>
        <div class="user-chip" id="user-chip" role="button" tabindex="0">
          ${avatar(user.firstName, user.lastName, 34, user.id)}
          <span class="who"><b>${esc(user.firstName)} ${esc(user.lastName)}</b><span>${esc(ROLE_LABEL[user.role] || user.role)}</span></span>
          ${icon('chevdown', 14)}
          <div class="user-menu" id="user-menu">
            <div class="email">${esc(user.email)}</div>
            <button type="button" id="logout-btn">Se déconnecter</button>
          </div>
        </div>`;
    } else {
      right = `
        <span class="user-chip" style="cursor:default">
          <span class="av" style="width:34px;height:34px">${icon('user', 16)}</span>
          <span class="who"><b>Non connecté</b><span>Admin</span></span>
        </span>`;
    }
    return `<header class="topbar"><div class="crumbs">${crumbHtml}</div><div class="top-right">${right}</div></header>`;
  }

  /**
   * Monte la page : vérifie la session, affiche sidebar/topbar et retourne le conteneur de contenu.
   * options : { active, crumbs, anonymous }
   */
  async function mount(options) {
    const o = options || {};
    let user = null;
    if (!o.anonymous) {
      if (!Auth.token) { location.href = 'login.html'; return new Promise(() => {}); }
      try { user = await api('/auth/me'); }
      catch (e) { Auth.logout(); return new Promise(() => {}); }
      if (user.role !== 'ADMIN' && user.role !== 'FORMATEUR') { Auth.logout(); return new Promise(() => {}); }
    }
    const root = document.getElementById('app');
    root.innerHTML = `
      <div class="shell">
        ${sidebarHtml(o.active)}
        <div class="main-col">${topbarHtml(o.crumbs, user)}<main class="content" id="content"></main></div>
      </div>`;
    if (user) {
      const chip = $('#user-chip'), menu = $('#user-menu');
      chip.addEventListener('click', (e) => { e.stopPropagation(); menu.classList.toggle('open'); });
      document.addEventListener('click', () => menu.classList.remove('open'));
      $('#logout-btn').addEventListener('click', (e) => { e.stopPropagation(); Auth.logout(); });
    }
    return { content: $('#content'), user };
  }

  // ── Composants ──────────────────────────────────────────────
  function pager(el, state, onChange) {
    const { page, size, total } = state;
    const pages = Math.max(1, Math.ceil(total / size));
    const from = total === 0 ? 0 : page * size + 1;
    const to = Math.min(total, (page + 1) * size);
    const nums = [];
    for (let i = 0; i < pages; i++) {
      if (i === 0 || i === pages - 1 || Math.abs(i - page) <= 1) nums.push(i);
      else if (nums[nums.length - 1] !== '…') nums.push('…');
    }
    el.innerHTML = `
      <span>Affichage de ${from} à ${to} sur ${total} résultat${total > 1 ? 's' : ''}</span>
      <div class="pager">
        <button type="button" data-p="${page - 1}" ${page === 0 ? 'disabled' : ''}>${icon('chevleft', 14)}</button>
        ${nums.map(n => n === '…' ? '<span>…</span>' : `<button type="button" data-p="${n}" class="${n === page ? 'active' : ''}">${n + 1}</button>`).join('')}
        <button type="button" data-p="${page + 1}" ${page >= pages - 1 ? 'disabled' : ''}>${icon('chevright', 14)}</button>
      </div>`;
    $$('button[data-p]', el).forEach(b => b.addEventListener('click', () => {
      const p = Number(b.dataset.p);
      if (p >= 0 && p < pages && p !== page) onChange(p);
    }));
  }

  /** Menu contextuel "…" : items = [{label, danger, onClick}] */
  function popMenu(button, items) {
    $$('.popmenu').forEach(m => m.remove());
    const menu = document.createElement('div');
    menu.className = 'popmenu';
    menu.innerHTML = items.map((it, i) => `<button type="button" data-i="${i}" class="${it.danger ? 'danger' : ''}">${esc(it.label)}</button>`).join('');
    button.parentElement.appendChild(menu);
    menu.addEventListener('click', (e) => {
      e.stopPropagation();
      const b = e.target.closest('button[data-i]');
      if (b) { menu.remove(); items[Number(b.dataset.i)].onClick(); }
    });
    setTimeout(() => document.addEventListener('click', function close() {
      menu.remove(); document.removeEventListener('click', close);
    }), 0);
  }

  function openModal(title, bodyHtml, footerHtml, wide) {
    const back = document.createElement('div');
    back.className = 'modal-back';
    back.innerHTML = `
      <div class="modal ${wide ? 'wide' : ''}" role="dialog" aria-modal="true">
        <div class="modal-h"><h3>${esc(title)}</h3><button type="button" class="icon-btn" data-close aria-label="Fermer">${icon('x')}</button></div>
        <div class="modal-b">${bodyHtml}</div>
        <div class="modal-f">${footerHtml || ''}</div>
      </div>`;
    document.body.appendChild(back);
    const close = () => back.remove();
    back.addEventListener('mousedown', (e) => { if (e.target === back) close(); });
    $$('[data-close]', back).forEach(b => b.addEventListener('click', close));
    return { el: back, close };
  }

  function confirmBox(title, message, confirmLabel, danger) {
    return new Promise((resolve) => {
      const m = openModal(title, `<p>${esc(message)}</p>`,
        `<button type="button" class="btn" data-close>Annuler</button>
         <button type="button" class="btn ${danger ? 'danger' : 'primary'}" id="confirm-ok">${esc(confirmLabel || 'Confirmer')}</button>`);
      $('#confirm-ok', m.el).addEventListener('click', () => { m.close(); resolve(true); });
      $$('[data-close]', m.el).forEach(b => b.addEventListener('click', () => resolve(false)));
      m.el.addEventListener('mousedown', (e) => { if (e.target === m.el) resolve(false); });
    });
  }

  /**
   * Formulaire en fenêtre modale.
   * fields : [{name,label,type,options,required,half,placeholder,hint,rows}], values : objet initial.
   * onSubmit(data) doit retourner une promesse ; en cas d'ApiError, les erreurs s'affichent sous les champs.
   */
  function formModal(cfg) {
    const v = cfg.values || {};
    const fieldHtml = (f) => {
      const val = v[f.name] == null ? '' : v[f.name];
      const req = f.required ? ' *' : '';
      let control;
      if (f.type === 'select') {
        control = `<select class="select" name="${f.name}">${(f.options || []).map(o =>
          `<option value="${esc(o.value)}" ${String(o.value) === String(val) ? 'selected' : ''}>${esc(o.label)}</option>`).join('')}</select>`;
      } else if (f.type === 'textarea') {
        control = `<textarea class="textarea" name="${f.name}" rows="${f.rows || 3}" placeholder="${esc(f.placeholder || '')}">${esc(val)}</textarea>`;
      } else {
        control = `<input class="input" name="${f.name}" type="${f.type || 'text'}" value="${esc(val)}" placeholder="${esc(f.placeholder || '')}" ${f.min != null ? `min="${f.min}"` : ''} autocomplete="off">`;
      }
      return `<div class="field" data-field="${f.name}" style="${f.half ? '' : 'grid-column:1 / -1'}">
        <label>${esc(f.label)}${req}</label>${control}
        ${f.hint ? `<div class="hint">${esc(f.hint)}</div>` : ''}<div class="err"></div></div>`;
    };
    const m = openModal(cfg.title,
      `<div class="alert error" id="form-error" style="display:none"></div>
       <form id="modal-form" novalidate><div class="grid-2">${cfg.fields.map(fieldHtml).join('')}</div></form>`,
      `<button type="button" class="btn" data-close>Annuler</button>
       <button type="submit" form="modal-form" class="btn primary" id="form-submit">${esc(cfg.submitLabel || 'Enregistrer')}</button>`, true);
    const form = $('#modal-form', m.el);
    form.addEventListener('submit', async (e) => {
      e.preventDefault();
      $$('.err', form).forEach(x => x.textContent = '');
      $('#form-error', m.el).style.display = 'none';
      const data = {};
      cfg.fields.forEach(f => {
        let val = form.elements[f.name].value;
        if (typeof val === 'string') val = val.trim();
        if (val === '') val = null;
        if (val !== null && f.type === 'number') val = Number(val);
        if (val !== null && f.cast === 'number') val = Number(val);
        data[f.name] = val;
      });
      const btn = $('#form-submit', m.el);
      btn.disabled = true;
      try {
        await cfg.onSubmit(data);
        m.close();
      } catch (err) {
        btn.disabled = false;
        if (err instanceof ApiError) {
          Object.entries(err.errors || {}).forEach(([k, msg]) => {
            const holder = $(`[data-field="${k}"] .err`, form);
            if (holder) holder.textContent = msg;
          });
          const box = $('#form-error', m.el);
          box.textContent = err.message; box.style.display = 'block';
        } else { throw err; }
      }
    });
    return m;
  }

  function csvDownload(filename, headers, rows) {
    const cell = (x) => '"' + String(x == null ? '' : x).replace(/"/g, '""') + '"';
    const text = [headers].concat(rows).map(r => r.map(cell).join(';')).join('\r\n');
    const blob = new Blob(['﻿' + text], { type: 'text/csv;charset=utf-8' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob); a.download = filename;
    document.body.appendChild(a); a.click(); a.remove();
    setTimeout(() => URL.revokeObjectURL(a.href), 1000);
  }

  function longDate(d) {
    const days = ['dimanche', 'lundi', 'mardi', 'mercredi', 'jeudi', 'vendredi', 'samedi'];
    return `${days[d.getDay()]} ${d.getDate()} ${MONTHS_LONG[d.getMonth()]} ${d.getFullYear()}`;
  }

  window.FG = {
    icon, esc, $, $$, debounce, dateRange, euro, initials, avatar, pill, STATUS, LABELS, MONTHS_LONG, MONTHS_SHORT,
    Auth, ApiError, api, qs, toast, mount, pager, popMenu, openModal, confirmBox, formModal, csvDownload, longDate, parseDate
  };
})();

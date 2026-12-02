(async function () {
  const { icon, esc, $, $$, api, qs, pill, dateRange, mount, pager, popMenu, confirmBox, toast, debounce, formModal } = FG;
  const { content } = await mount({ active: 'sessions', crumbs: ['Sessions'] });

  const today = new Date();
  const state = {
    onglet: '', search: '', lieu: '', statut: '', page: 0, size: 10, total: 0,
    mois: `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}`
  };

  const [formationsPage, formateurs, lieux] = await Promise.all([
    api('/formations?size=500'), api('/formateurs'), api('/sessions/lieux')
  ]);
  const formations = formationsPage.items;

  content.innerHTML = `
    <div class="page-head">
      <div><h1>Sessions</h1><p>Planifiez et suivez les sessions de formation de votre organisme.</p></div>
      <div class="head-actions">
        <button class="btn" type="button" id="planning-btn">${icon('calendar')} Voir le planning</button>
        <button class="btn primary" type="button" id="new-btn">${icon('plus')} Créer une session</button>
      </div>
    </div>
    <div class="stat-row" id="stats"></div>
    <div class="tabs" id="tabs">
      <button type="button" data-tab="" class="active">Toutes <span id="c-all"></span></button>
      <button type="button" data-tab="en-cours">En cours <span id="c-cur"></span></button>
      <button type="button" data-tab="a-venir">À venir <span id="c-next"></span></button>
      <button type="button" data-tab="terminees">Terminées <span id="c-done"></span></button>
    </div>
    <div class="card table-card">
      <div class="filters">
        <div class="input-icon">${icon('search')}<input class="input" id="search" placeholder="Rechercher une session, une formation…"></div>
        <input class="input" type="month" id="f-mois" value="${state.mois}" style="width:auto" aria-label="Mois">
        <select class="select" id="f-lieu"><option value="">Tous les lieux</option>${lieux.map(l => `<option value="${esc(l)}">${esc(l)}</option>`).join('')}</select>
        <select class="select" id="f-statut"><option value="">Tous les statuts</option>
          ${['EN_COURS', 'CONFIRMEE', 'A_VENIR', 'TERMINEE', 'ANNULEE'].map(s => `<option value="${s}">${esc(FG.STATUS[s][0])}</option>`).join('')}</select>
        <button class="icon-btn" type="button" id="reset" title="Réinitialiser les filtres">${icon('sliders')}</button>
      </div>
      <table class="t"><thead><tr><th>Session</th><th>Dates</th><th>Lieu</th><th>Formateur</th><th>Inscrits</th><th>Statut</th><th></th></tr></thead>
        <tbody id="rows"><tr><td colspan="7" class="loading">Chargement…</td></tr></tbody></table>
      <div class="table-foot" id="foot"></div>
    </div>
    <div class="foot-note">${icon('info')} Les sessions affichées chevauchent le mois sélectionné. Videz le champ « mois » pour tout afficher.</div>`;

  let rowsData = [];
  async function load() {
    try {
      const d = await api('/sessions' + qs({ search: state.search, mois: state.mois, lieu: state.lieu, statut: state.statut, onglet: state.onglet, page: state.page, size: state.size }));
      state.total = d.total; rowsData = d.items;
      $('#c-all').textContent = '(' + d.tabs.toutes + ')';
      $('#c-cur').textContent = '(' + d.tabs.enCours + ')';
      $('#c-next').textContent = '(' + d.tabs.aVenir + ')';
      $('#c-done').textContent = '(' + d.tabs.terminees + ')';
      $('#stats').innerHTML = `
        <div class="card stat"><span class="ico">${icon('layers', 20)}</span><div><span class="n">${d.stats.sessions}</span><span class="l">Sessions</span></div></div>
        <div class="card stat"><span class="ico">${icon('users', 20)}</span><div><span class="n">${d.stats.participantsInscrits}</span><span class="l">Participants inscrits</span></div></div>
        <div class="card stat"><span class="ico">${icon('clipboard', 20)}</span><div><span class="n">${d.stats.placesDisponibles}</span><span class="l">Places disponibles</span></div></div>`;
      $('#rows').innerHTML = d.items.length ? d.items.map(row).join('') : '<tr><td colspan="7"><div class="empty">Aucune session ne correspond à ces critères.</div></td></tr>';
      pager($('#foot'), state, (p) => { state.page = p; load(); });
    } catch (e) {
      $('#rows').innerHTML = `<tr><td colspan="7"><div class="alert error" style="margin:16px">${esc(e.message)}</div></td></tr>`;
    }
  }

  function row(s) {
    const pct = s.capaciteMax ? Math.min(100, Math.round(100 * s.inscrits / s.capaciteMax)) : 0;
    const lieu = [s.lieu, s.salle].filter(Boolean).join(' · ');
    return `<tr>
      <td><div class="cell-title"><b>${esc(s.formationTitre)}</b><span>${esc(s.code)}</span></div></td>
      <td>${esc(dateRange(s.dateDebut, s.dateFin))}</td>
      <td>${esc(lieu || '—')}</td>
      <td>${esc(s.formateurNom || '—')}</td>
      <td>${s.inscrits} / ${s.capaciteMax}<div class="progress"><i style="width:${pct}%"></i></div></td>
      <td>${pill(s.statut)}</td>
      <td style="text-align:right"><span class="menu-wrap"><button class="icon-btn" type="button" data-menu="${s.id}" aria-label="Actions">${icon('more')}</button></span></td></tr>`;
  }

  $('#rows').addEventListener('click', (e) => {
    const btn = e.target.closest('[data-menu]');
    if (!btn) return;
    e.stopPropagation();
    const s = rowsData.find(x => x.id === Number(btn.dataset.menu));
    const items = [{ label: 'Modifier', onClick: () => openForm(s) }];
    if (s.statut === 'A_VENIR') items.push({ label: 'Confirmer la session', onClick: () => setStatut(s, 'CONFIRMEE', 'Session confirmée') });
    if (s.statut === 'CONFIRMEE' || s.statut === 'EN_COURS') items.push({ label: 'Marquer comme terminée', onClick: () => setStatut(s, 'TERMINEE', 'Session terminée') });
    if (s.statut !== 'ANNULEE' && s.statut !== 'TERMINEE') items.push({ label: 'Annuler la session', danger: true, onClick: () => cancel(s) });
    items.push({ label: 'Supprimer', danger: true, onClick: () => remove(s) });
    popMenu(btn, items);
  });

  async function setStatut(s, statut, message) {
    try { await api(`/sessions/${s.id}/statut`, { method: 'PATCH', body: { statut } }); toast(message, 'ok'); load(); }
    catch (e) { toast(e.message, 'error'); }
  }
  async function cancel(s) {
    if (await confirmBox('Annuler la session', `Annuler la session ${s.code} ? Les inscriptions sont conservées.`, 'Annuler la session', true))
      setStatut(s, 'ANNULEE', 'Session annulée');
  }
  async function remove(s) {
    if (!(await confirmBox('Supprimer la session', `Supprimer la session ${s.code} ? Cette action est définitive.`, 'Supprimer', true))) return;
    try { await api('/sessions/' + s.id, { method: 'DELETE' }); toast('Session supprimée', 'ok'); load(); }
    catch (e) { toast(e.message, 'error'); }
  }

  function openForm(s) {
    const editing = !!s;
    const m = formModal({
      title: editing ? `Modifier la session ${s.code}` : 'Créer une session',
      submitLabel: editing ? 'Enregistrer' : 'Créer la session',
      values: s || { heureDebut: '09:00', heureFin: '17:00', capaciteMax: 12, statut: 'A_VENIR', seuilReussite: 10 },
      fields: [
        { name: 'formationId', label: 'Formation', type: 'select', required: true, cast: 'number',
          options: [{ value: '', label: 'Choisir une formation…' }].concat(formations.map(f => ({ value: f.id, label: `${f.titre} (${f.code})` }))) },
        { name: 'formateurId', label: 'Formateur', type: 'select', cast: 'number',
          options: [{ value: '', label: 'À définir' }].concat(formateurs.items.map(f => ({ value: f.id, label: `${f.firstName} ${f.lastName}` }))) },
        { name: 'statut', label: 'Statut', type: 'select', half: true,
          options: ['A_VENIR', 'CONFIRMEE', 'EN_COURS', 'TERMINEE', 'ANNULEE'].map(v => ({ value: v, label: FG.STATUS[v][0] })) },
        { name: 'dateDebut', label: 'Date de début', type: 'date', required: true, half: true },
        { name: 'dateFin', label: 'Date de fin', type: 'date', required: true, half: true },
        { name: 'heureDebut', label: 'Heure de début', type: 'time', half: true },
        { name: 'heureFin', label: 'Heure de fin', type: 'time', half: true },
        { name: 'lieu', label: 'Lieu', placeholder: 'Paris, Lyon, À distance…', half: true },
        { name: 'salle', label: 'Salle', placeholder: 'Salle A', half: true },
        { name: 'capaciteMax', label: 'Capacité maximale', type: 'number', min: 1, required: true, half: true },
        { name: 'seuilReussite', label: 'Seuil de réussite (/20)', type: 'number', min: 0, half: true }
      ],
      onSubmit: async (data) => {
        // Les heures reçues du serveur peuvent contenir les secondes ("09:00:00") : on les normalise.
        ['heureDebut', 'heureFin'].forEach(k => { if (data[k]) data[k] = data[k].slice(0, 5); });
        if (editing) await api('/sessions/' + s.id, { method: 'PUT', body: data });
        else await api('/sessions', { method: 'POST', body: data });
        toast(editing ? 'Session mise à jour' : 'Session créée', 'ok');
        load();
      }
    });
    // Pré-sélection du formateur de la formation choisie
    const fSel = m.el.querySelector('[name="formationId"]'), foSel = m.el.querySelector('[name="formateurId"]');
    fSel.addEventListener('change', () => {
      const f = formations.find(x => String(x.id) === fSel.value);
      if (f && f.formateurId && !foSel.value) foSel.value = String(f.formateurId);
    });
    // Valeur initiale des champs <input type="time"> : le serveur renvoie HH:mm:ss
    ['heureDebut', 'heureFin'].forEach(n => { const i = m.el.querySelector(`[name="${n}"]`); if (i && i.value) i.value = i.value.slice(0, 5); });
  }

  $('#new-btn').addEventListener('click', () => openForm(null));
  $('#planning-btn').addEventListener('click', () => toast('Le planning sera disponible dans une prochaine version.'));
  $$('#tabs button').forEach(b => b.addEventListener('click', () => {
    state.onglet = b.dataset.tab; state.page = 0;
    $$('#tabs button').forEach(x => x.classList.toggle('active', x === b));
    load();
  }));
  $('#search').addEventListener('input', debounce((e) => { state.search = e.target.value; state.page = 0; load(); }, 300));
  $('#f-mois').addEventListener('change', (e) => { state.mois = e.target.value; state.page = 0; load(); });
  $('#f-lieu').addEventListener('change', (e) => { state.lieu = e.target.value; state.page = 0; load(); });
  $('#f-statut').addEventListener('change', (e) => { state.statut = e.target.value; state.page = 0; load(); });
  $('#reset').addEventListener('click', () => {
    Object.assign(state, { search: '', lieu: '', statut: '', page: 0, mois: `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}` });
    $('#search').value = ''; $('#f-lieu').value = ''; $('#f-statut').value = ''; $('#f-mois').value = state.mois;
    load();
  });

  load();
})();

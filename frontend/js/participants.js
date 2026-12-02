(async function () {
  const { icon, esc, $, $$, api, qs, pill, dateRange, mount, avatar, pager, toast, debounce, formModal, confirmBox } = FG;
  const { content } = await mount({ active: 'participants', crumbs: ['Participants'] });

  const state = { search: '', entrepriseId: '', page: 0, size: 8, total: 0, selected: null };
  let entreprises = await api('/entreprises');

  content.innerHTML = `
    <div class="page-head">
      <div><h1>Participants</h1><p>Retrouvez tous les apprenants et leur historique de formation.</p></div>
      <div class="head-actions">
        <button class="btn" type="button" id="import-btn">${icon('upload')} Importer</button>
        <button class="btn primary" type="button" id="new-btn">${icon('plus')} Ajouter un participant</button>
      </div>
    </div>
    <div class="split">
      <div class="card table-card">
        <div class="filters">
          <div class="input-icon">${icon('search')}<input class="input" id="search" placeholder="Rechercher un participant…"></div>
          <select class="select" id="f-ent"></select>
          <span style="flex:1"></span>
          <span id="count" style="color:var(--muted);font-size:12.5px"></span>
        </div>
        <table class="t"><thead><tr><th>Participant</th><th>Entreprise</th><th>Formations</th><th>Statut</th></tr></thead>
          <tbody id="rows"><tr><td colspan="4" class="loading">Chargement…</td></tr></tbody></table>
        <div class="table-foot" id="foot"></div>
      </div>
      <aside class="card dossier" id="dossier"><div class="empty">Sélectionnez un participant pour afficher son dossier.</div></aside>
    </div>`;

  function paintEntreprises() {
    $('#f-ent').innerHTML = `<option value="">Toutes les entreprises</option>` +
      entreprises.map(e => `<option value="${e.id}" ${String(e.id) === String(state.entrepriseId) ? 'selected' : ''}>${esc(e.nom)}</option>`).join('');
  }
  paintEntreprises();

  let rowsData = [];
  async function load() {
    try {
      const d = await api('/participants' + qs({ search: state.search, entrepriseId: state.entrepriseId, page: state.page, size: state.size }));
      state.total = d.total; rowsData = d.items;
      $('#count').textContent = `${d.total} participant${d.total > 1 ? 's' : ''}`;
      $('#rows').innerHTML = d.items.length ? d.items.map(row).join('') : '<tr><td colspan="4"><div class="empty">Aucun participant ne correspond à votre recherche.</div></td></tr>';
      pager($('#foot'), state, (p) => { state.page = p; load(); });
      if (!state.selected && d.items.length) selectParticipant(d.items[0].id);
    } catch (e) {
      $('#rows').innerHTML = `<tr><td colspan="4"><div class="alert error" style="margin:16px">${esc(e.message)}</div></td></tr>`;
    }
  }

  function row(p) {
    return `<tr class="clickable ${p.id === state.selected ? 'selected' : ''}" data-id="${p.id}">
      <td><div class="person">${avatar(p.firstName, p.lastName, 34, p.id)}<div class="cell-title"><b>${esc(p.firstName)} ${esc(p.lastName)}</b><span>${esc(p.email)}</span></div></div></td>
      <td>${esc(p.entrepriseNom || '—')}</td>
      <td>${p.nbFormations} formation${p.nbFormations > 1 ? 's' : ''}</td>
      <td>${pill(p.statut)}</td></tr>`;
  }

  $('#rows').addEventListener('click', (e) => {
    const tr = e.target.closest('tr[data-id]');
    if (tr) selectParticipant(Number(tr.dataset.id));
  });

  async function selectParticipant(id) {
    state.selected = id;
    $$('#rows tr[data-id]').forEach(tr => tr.classList.toggle('selected', Number(tr.dataset.id) === id));
    const box = $('#dossier');
    box.innerHTML = '<div class="loading">Chargement…</div>';
    try {
      const d = await api('/participants/' + id);
      paintDossier(d);
    } catch (e) { box.innerHTML = `<div class="alert error">${esc(e.message)}</div>`; }
  }

  function histLine(h) {
    const upcoming = ['EN_COURS', 'CONFIRMEE', 'A_VENIR'].includes(h.sessionStatut);
    let status, cls = '', ico = 'book';
    if (upcoming) { status = h.sessionStatut === 'EN_COURS' ? 'En cours' : 'À venir'; cls = 'cur'; }
    else if (h.resultat === 'REUSSITE') { status = `Réussie${h.note != null ? ' · ' + Number(h.note) + '/20' : ''}`; cls = 'ok'; ico = 'check'; }
    else if (h.resultat === 'ECHEC') { status = `Non validée${h.note != null ? ' · ' + Number(h.note) + '/20' : ''}`; }
    else { status = FG.STATUS[h.sessionStatut] ? FG.STATUS[h.sessionStatut][0] : ''; }
    return `<div class="hist"><span class="ico ${cls === 'ok' ? 'ok' : ''}">${icon(ico, 16)}</span>
      <div><b>${esc(h.formationTitre)}</b><span>${esc(dateRange(h.dateDebut, h.dateFin))} · <span class="st ${cls}" style="display:inline">${esc(status)}</span></span></div></div>`;
  }

  function paintDossier(d) {
    const p = d.participant;
    $('#dossier').innerHTML = `
      <div class="dh"><span>Dossier participant</span>
        <span><button class="icon-btn" type="button" id="d-edit" title="Modifier">${icon('pencil', 16)}</button>
        <button class="icon-btn" type="button" id="d-del" title="Supprimer">${icon('x', 16)}</button></span></div>
      <div class="big">${avatar(p.firstName, p.lastName, 56, p.id)}<h4>${esc(p.firstName)} ${esc(p.lastName)}</h4>
        <div class="sub">${esc(p.entrepriseNom || 'Sans entreprise')}</div>${pill(p.statut)}</div>
      <div class="infos">
        <div>${icon('mail')}<span>${esc(p.email)}</span></div>
        <div>${icon('phone')}<span>${esc(p.telephone || '—')}</span></div>
        <div>${icon('pin')}<span>${esc(p.ville || '—')}</span></div>
        <div>${icon('building')}<span>${esc(p.entrepriseNom || '—')}</span></div>
      </div>
      <div class="hist-h">Historique de formation <span>${d.historique.length} formation${d.historique.length > 1 ? 's' : ''}</span></div>
      ${d.historique.length ? d.historique.map(histLine).join('') : '<div class="hint" style="color:var(--muted-2);font-size:12px">Aucune formation pour le moment.</div>'}`;
    $('#d-edit').addEventListener('click', () => openForm(p));
    $('#d-del').addEventListener('click', () => remove(p));
  }

  async function remove(p) {
    if (!(await confirmBox('Supprimer le participant', `Supprimer ${p.firstName} ${p.lastName} ? Cette action est définitive.`, 'Supprimer', true))) return;
    try {
      await api('/participants/' + p.id, { method: 'DELETE' });
      toast('Participant supprimé', 'ok');
      state.selected = null;
      $('#dossier').innerHTML = '<div class="empty">Sélectionnez un participant pour afficher son dossier.</div>';
      load();
    } catch (e) { toast(e.message, 'error'); }
  }

  const NEW_ENT = '__new__';
  function openForm(p) {
    const editing = !!p;
    const m = formModal({
      title: editing ? 'Modifier le participant' : 'Ajouter un participant',
      submitLabel: editing ? 'Enregistrer' : 'Ajouter',
      values: p || { statut: 'ACTIF' },
      fields: [
        { name: 'firstName', label: 'Prénom', required: true, half: true },
        { name: 'lastName', label: 'Nom', required: true, half: true },
        { name: 'email', label: 'Adresse e-mail', type: 'email', required: true },
        { name: 'password', label: editing ? 'Nouveau mot de passe' : 'Mot de passe provisoire', type: 'password', required: !editing, half: true,
          hint: editing ? 'Laisser vide pour ne pas le modifier.' : '8 caractères minimum.' },
        { name: 'telephone', label: 'Téléphone', half: true },
        { name: 'ville', label: 'Ville', half: true },
        { name: 'entrepriseId', label: 'Entreprise', type: 'select', half: true, cast: 'number',
          options: [{ value: '', label: 'Aucune' }].concat(entreprises.map(e => ({ value: e.id, label: e.nom })), [{ value: NEW_ENT, label: '+ Nouvelle entreprise…' }]) },
        { name: 'statut', label: 'Statut', type: 'select', half: true,
          options: [{ value: 'ACTIF', label: 'Actif' }, { value: 'INACTIF', label: 'Inactif' }] }
      ],
      onSubmit: async (data) => {
        if (data.entrepriseId === null || Number.isNaN(data.entrepriseId)) data.entrepriseId = null;
        const saved = editing ? await api('/participants/' + p.id, { method: 'PUT', body: data })
                              : await api('/participants', { method: 'POST', body: data });
        toast(editing ? 'Participant mis à jour' : 'Participant ajouté', 'ok');
        state.selected = saved.id;
        load();
        selectParticipant(saved.id);
      }
    });
    // Création d'entreprise à la volée
    const sel = m.el.querySelector('[name="entrepriseId"]');
    sel.addEventListener('change', async () => {
      if (sel.value !== NEW_ENT) return;
      const nom = (prompt("Nom de la nouvelle entreprise :") || '').trim();
      if (!nom) { sel.value = ''; return; }
      try {
        const e = await api('/entreprises', { method: 'POST', body: { nom } });
        entreprises = await api('/entreprises');
        paintEntreprises();
        sel.innerHTML = `<option value="">Aucune</option>` + entreprises.map(x => `<option value="${x.id}">${esc(x.nom)}</option>`).join('') +
          `<option value="${NEW_ENT}">+ Nouvelle entreprise…</option>`;
        sel.value = String(e.id);
      } catch (err) { toast(err.message, 'error'); sel.value = ''; }
    });
  }

  $('#new-btn').addEventListener('click', () => openForm(null));
  $('#import-btn').addEventListener('click', () => toast("L'import de participants sera disponible dans une prochaine version."));
  $('#search').addEventListener('input', debounce((e) => { state.search = e.target.value; state.page = 0; load(); }, 300));
  $('#f-ent').addEventListener('change', (e) => { state.entrepriseId = e.target.value; state.page = 0; load(); });

  load();
})();

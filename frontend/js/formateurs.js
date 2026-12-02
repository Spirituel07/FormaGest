(async function () {
  const { icon, esc, $, $$, api, qs, pill, dateRange, mount, avatar, toast, debounce, formModal, confirmBox, openModal } = FG;
  const { content } = await mount({ active: 'formateurs', crumbs: ['Formateurs'] });

  const state = { search: '', specialite: '', disponibilite: '', view: 'grid' };
  const specialites = await api('/formateurs/specialites');

  content.innerHTML = `
    <div class="page-head">
      <div><h1>Formateurs</h1><p>Gérez votre équipe pédagogique et suivez leurs disponibilités.</p></div>
      <div class="head-actions"><button class="btn primary" type="button" id="new-btn">${icon('plus')} Ajouter un formateur</button></div>
    </div>
    <div class="card" style="margin-bottom:20px">
      <div class="filters">
        <div class="input-icon">${icon('search')}<input class="input" id="search" placeholder="Rechercher un formateur, une spécialité…"></div>
        <select class="select" id="f-spec"><option value="">Toutes les spécialités</option>${specialites.map(s => `<option value="${esc(s)}">${esc(s)}</option>`).join('')}</select>
        <select class="select" id="f-dispo"><option value="">Disponibilité</option>
          ${['DISPONIBLE', 'EN_SESSION', 'INDISPONIBLE'].map(s => `<option value="${s}">${esc(FG.STATUS[s][0])}</option>`).join('')}</select>
        <span style="flex:1"></span>
        <span class="muted" id="count" style="color:var(--muted);font-size:12.5px"></span>
        <div class="view-toggle">
          <button type="button" data-view="grid" class="active" aria-label="Vue cartes">${icon('dashboard')}</button>
          <button type="button" data-view="list" aria-label="Vue liste">${icon('list')}</button>
        </div>
      </div>
    </div>
    <div id="list"><div class="loading">Chargement…</div></div>
    <div class="foot-note">${icon('info')} Disponibilités actualisées le ${new Date().toLocaleDateString('fr-FR')}.</div>`;

  let items = [];
  async function load() {
    try {
      const d = await api('/formateurs' + qs({ search: state.search, specialite: state.specialite, disponibilite: state.disponibilite }));
      items = d.items;
      $('#count').textContent = `${d.total} formateur${d.total > 1 ? 's' : ''}`;
      paint();
    } catch (e) { $('#list').innerHTML = `<div class="alert error">${esc(e.message)}</div>`; }
  }

  function nextBlock(f) {
    const n = f.prochaineSession;
    if (!n) return `<div class="next"><div class="k"><span>Prochaine session</span></div><b style="color:var(--muted-2);font-weight:500">Aucune session planifiée</b></div>`;
    return `<div class="next"><div class="k"><span>Prochaine session</span></div><b>${esc(n.titre)}</b>
      <div class="row"><span>${esc(dateRange(n.dateDebut, n.dateFin))}</span>${n.lieu ? `<span>${esc(n.lieu)}</span>` : ''}</div></div>`;
  }

  function paint() {
    const host = $('#list');
    if (!items.length) { host.innerHTML = '<div class="card empty">Aucun formateur ne correspond à votre recherche.</div>'; return; }
    if (state.view === 'list') {
      host.innerHTML = `<div class="card table-card"><table class="t"><thead><tr><th>Formateur</th><th>Spécialité</th><th>Formations</th><th>Prochaine session</th><th>Disponibilité</th><th></th></tr></thead><tbody>
        ${items.map(f => `<tr>
          <td><div class="person">${avatar(f.firstName, f.lastName, 34, f.id)}<div class="cell-title"><b>${esc(f.firstName)} ${esc(f.lastName)}</b><span>${esc(f.email)}</span></div></div></td>
          <td>${esc(f.specialite || '—')}</td><td>${f.nbFormations}</td>
          <td>${f.prochaineSession ? esc(f.prochaineSession.titre) + ' · ' + esc(dateRange(f.prochaineSession.dateDebut, f.prochaineSession.dateFin)) : '—'}</td>
          <td>${pill(f.disponibilite)}</td>
          <td style="text-align:right"><button class="link" type="button" data-profile="${f.id}">Voir le profil →</button></td></tr>`).join('')}
        </tbody></table></div>`;
    } else {
      host.innerHTML = `<div class="cards-3">${items.map(f => `
        <div class="card fcard">
          <div class="head">${avatar(f.firstName, f.lastName, 50, f.id)}${pill(f.disponibilite)}</div>
          <h4>${esc(f.firstName)} ${esc(f.lastName)}</h4>
          <div class="spec">${esc(f.specialite || 'Spécialité non renseignée')}</div>
          <div class="mail">${icon('mail')}<span>${esc(f.email)}</span></div>
          ${nextBlock(f)}
          <div class="next" style="display:flex;justify-content:space-between;align-items:center;margin-top:14px">
            <span style="font-size:12px;color:var(--muted)">${f.nbFormations} formation${f.nbFormations > 1 ? 's' : ''}</span>
            <button class="link" type="button" data-profile="${f.id}">Voir le profil →</button>
          </div>
        </div>`).join('')}</div>`;
    }
  }

  $('#list').addEventListener('click', (e) => {
    const b = e.target.closest('[data-profile]');
    if (b) openProfile(Number(b.dataset.profile));
  });

  async function openProfile(id) {
    let d;
    try { d = await api('/formateurs/' + id); } catch (e) { toast(e.message, 'error'); return; }
    const f = d.formateur;
    const sessions = d.sessions.length ? d.sessions.map(s => `
      <div class="hist"><span class="ico">${icon('layers', 16)}</span><div><b>${esc(s.titre)}</b><span>${esc(dateRange(s.dateDebut, s.dateFin))}${s.lieu ? ' · ' + esc(s.lieu) : ''} · ${esc(FG.STATUS[s.statut] ? FG.STATUS[s.statut][0] : s.statut)}</span></div></div>`).join('')
      : '<div class="hint" style="color:var(--muted-2)">Aucune session pour le moment.</div>';
    const m = openModal('Profil du formateur', `
      <div class="person" style="gap:16px">${avatar(f.firstName, f.lastName, 56, f.id)}
        <div><b style="font-size:17px">${esc(f.firstName)} ${esc(f.lastName)}</b><div style="color:var(--muted);font-size:12.5px">${esc(f.specialite || '—')}</div><div style="margin-top:6px">${pill(f.disponibilite)}</div></div></div>
      <div class="infos" style="display:flex;flex-direction:column;gap:10px;font-size:13px">
        <div style="display:flex;gap:10px;align-items:center">${icon('mail', 16)} ${esc(f.email)}</div>
        <div style="display:flex;gap:10px;align-items:center">${icon('phone', 16)} ${esc(f.telephone || '—')}</div>
        <div style="display:flex;gap:10px;align-items:center">${icon('book', 16)} ${f.nbFormations} formation${f.nbFormations > 1 ? 's' : ''} référente${f.nbFormations > 1 ? 's' : ''}</div>
      </div>
      <div><div class="lbl" style="margin-top:6px">Sessions</div>${sessions}</div>`,
      `<button type="button" class="btn danger" id="p-del">Supprimer</button><span style="flex:1"></span>
       <button type="button" class="btn" data-close>Fermer</button><button type="button" class="btn primary" id="p-edit">${icon('pencil')} Modifier</button>`);
    $('#p-edit', m.el).addEventListener('click', () => { m.close(); openForm(f); });
    $('#p-del', m.el).addEventListener('click', async () => {
      if (!(await confirmBox('Supprimer le formateur', `Supprimer ${f.firstName} ${f.lastName} ? Ses formations et sessions sont conservées sans formateur.`, 'Supprimer', true))) return;
      try { await api('/formateurs/' + f.id, { method: 'DELETE' }); m.close(); toast('Formateur supprimé', 'ok'); load(); }
      catch (e) { toast(e.message, 'error'); }
    });
  }

  function openForm(f) {
    const editing = !!f;
    formModal({
      title: editing ? 'Modifier le formateur' : 'Ajouter un formateur',
      submitLabel: editing ? 'Enregistrer' : 'Ajouter',
      values: f || { disponibilite: 'DISPONIBLE' },
      fields: [
        { name: 'firstName', label: 'Prénom', required: true, half: true },
        { name: 'lastName', label: 'Nom', required: true, half: true },
        { name: 'email', label: 'Adresse e-mail', type: 'email', required: true },
        { name: 'password', label: editing ? 'Nouveau mot de passe' : 'Mot de passe provisoire', type: 'password', required: !editing, half: true,
          hint: editing ? 'Laisser vide pour ne pas le modifier.' : '8 caractères minimum.' },
        { name: 'telephone', label: 'Téléphone', half: true },
        { name: 'specialite', label: 'Spécialité', half: true },
        { name: 'disponibilite', label: 'Disponibilité', type: 'select', half: true,
          options: ['DISPONIBLE', 'EN_SESSION', 'INDISPONIBLE'].map(v => ({ value: v, label: FG.STATUS[v][0] })) }
      ],
      onSubmit: async (data) => {
        if (editing) await api('/formateurs/' + f.id, { method: 'PUT', body: data });
        else await api('/formateurs', { method: 'POST', body: data });
        toast(editing ? 'Formateur mis à jour' : 'Formateur ajouté', 'ok');
        load();
      }
    });
  }

  $('#new-btn').addEventListener('click', () => openForm(null));
  $('#search').addEventListener('input', debounce((e) => { state.search = e.target.value; load(); }, 300));
  $('#f-spec').addEventListener('change', (e) => { state.specialite = e.target.value; load(); });
  $('#f-dispo').addEventListener('change', (e) => { state.disponibilite = e.target.value; load(); });
  $$('.view-toggle button').forEach(b => b.addEventListener('click', () => {
    state.view = b.dataset.view;
    $$('.view-toggle button').forEach(x => x.classList.toggle('active', x === b));
    paint();
  }));

  load();
})();

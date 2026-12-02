(async function () {
  const { icon, esc, $, $$, api, qs, pill, euro, mount, avatar, pager, popMenu, confirmBox, toast, csvDownload, debounce, LABELS } = FG;
  const { content } = await mount({ active: 'formations', crumbs: ['Formations'] });

  const state = { tab: '', search: '', categorieId: '', formateurId: '', page: 0, size: 8, total: 0, counts: { toutes: 0, publiees: 0, brouillons: 0 } };

  const [categories, formateurs] = await Promise.all([api('/categories'), api('/formateurs')]);

  content.innerHTML = `
    <div class="page-head">
      <div><h1>Formations</h1><p>Gérez le catalogue de formations proposées par votre organisme.</p></div>
      <div class="head-actions">
        <button class="btn" id="export-btn" type="button">${icon('download')} Exporter</button>
        <a class="btn primary" href="formation.html">${icon('plus')} Ajouter une formation</a>
      </div>
    </div>
    <div class="tabs" id="tabs">
      <button type="button" data-tab="" class="active">Toutes <span id="c-all"></span></button>
      <button type="button" data-tab="PUBLIEE">Publiées <span id="c-pub"></span></button>
      <button type="button" data-tab="BROUILLON">Brouillons <span id="c-dra"></span></button>
    </div>
    <div class="card table-card">
      <div class="filters">
        <div class="input-icon">${icon('search')}<input class="input" id="search" placeholder="Rechercher une formation, un code…"></div>
        <select class="select" id="f-cat"><option value="">Toutes les catégories</option>${categories.map(c => `<option value="${c.id}">${esc(c.nom)}</option>`).join('')}</select>
        <select class="select" id="f-for"><option value="">Tous les formateurs</option>${formateurs.items.map(f => `<option value="${f.id}">${esc(f.firstName)} ${esc(f.lastName)}</option>`).join('')}</select>
        <button class="icon-btn" type="button" id="reset" title="Réinitialiser les filtres">${icon('sliders')}</button>
      </div>
      <table class="t"><thead><tr><th>Formation</th><th>Catégorie</th><th>Durée</th><th>Prix HT</th><th>Format</th><th>Formateur</th><th>Statut</th><th></th></tr></thead>
        <tbody id="rows"><tr><td colspan="8" class="loading">Chargement…</td></tr></tbody></table>
      <div class="table-foot" id="foot"></div>
    </div>`;

  function paintCounts() {
    $('#c-all').textContent = '(' + state.counts.toutes + ')';
    $('#c-pub').textContent = '(' + state.counts.publiees + ')';
    $('#c-dra').textContent = '(' + state.counts.brouillons + ')';
  }

  let rowsData = [];
  async function load() {
    const tbody = $('#rows');
    try {
      const d = await api('/formations' + qs({ search: state.search, categorieId: state.categorieId, formateurId: state.formateurId, statut: state.tab, page: state.page, size: state.size }));
      state.total = d.total; state.counts = d.counts; rowsData = d.items;
      paintCounts();
      tbody.innerHTML = d.items.length ? d.items.map(row).join('') : '<tr><td colspan="8"><div class="empty">Aucune formation ne correspond à votre recherche.</div></td></tr>';
      pager($('#foot'), state, (p) => { state.page = p; load(); });
    } catch (e) {
      tbody.innerHTML = `<tr><td colspan="8"><div class="alert error" style="margin:16px">${esc(e.message)}</div></td></tr>`;
    }
  }

  function row(f) {
    const nom = f.formateurNom;
    const [fn, ...ln] = (nom || '').split(' ');
    return `<tr class="clickable" data-id="${f.id}">
      <td><div class="cell-title"><b>${esc(f.titre)}</b><span>${esc(f.code)} · ${esc(LABELS.niveau[f.niveau] || '')}</span></div></td>
      <td>${esc(f.categorieNom || '—')}</td>
      <td>${f.dureeHeures} h</td>
      <td>${euro(f.prixHt)}</td>
      <td>${esc(LABELS.format[f.format] || f.format)}</td>
      <td>${nom ? `<div class="person">${avatar(fn, ln.join(' '), 28, f.formateurId)}<span>${esc(nom)}</span></div>` : '—'}</td>
      <td>${pill(f.statut)}</td>
      <td style="text-align:right"><span class="menu-wrap"><button class="icon-btn" type="button" data-menu="${f.id}" aria-label="Actions">${icon('more')}</button></span></td></tr>`;
  }

  $('#rows').addEventListener('click', (e) => {
    const menuBtn = e.target.closest('[data-menu]');
    const tr = e.target.closest('tr[data-id]');
    if (!tr) return;
    const f = rowsData.find(x => x.id === Number(tr.dataset.id));
    if (menuBtn) {
      e.stopPropagation();
      popMenu(menuBtn, [
        { label: 'Modifier', onClick: () => location.href = 'formation.html?id=' + f.id },
        { label: f.statut === 'PUBLIEE' ? 'Passer en brouillon' : 'Publier', onClick: () => toggleStatut(f) },
        { label: 'Supprimer', danger: true, onClick: () => remove(f) }
      ]);
      return;
    }
    location.href = 'formation.html?id=' + f.id;
  });

  async function toggleStatut(f) {
    try {
      await api(`/formations/${f.id}/statut`, { method: 'PATCH', body: { statut: f.statut === 'PUBLIEE' ? 'BROUILLON' : 'PUBLIEE' } });
      toast(f.statut === 'PUBLIEE' ? 'Formation passée en brouillon' : 'Formation publiée', 'ok');
      load();
    } catch (e) { toast(e.message, 'error'); }
  }

  async function remove(f) {
    if (!(await confirmBox('Supprimer la formation', `Supprimer « ${f.titre} » ? Cette action est définitive.`, 'Supprimer', true))) return;
    try { await api('/formations/' + f.id, { method: 'DELETE' }); toast('Formation supprimée', 'ok'); load(); }
    catch (e) { toast(e.message, 'error'); }
  }

  $$('#tabs button').forEach(b => b.addEventListener('click', () => {
    state.tab = b.dataset.tab; state.page = 0;
    $$('#tabs button').forEach(x => x.classList.toggle('active', x === b));
    load();
  }));
  $('#search').addEventListener('input', debounce((e) => { state.search = e.target.value; state.page = 0; load(); }, 300));
  $('#f-cat').addEventListener('change', (e) => { state.categorieId = e.target.value; state.page = 0; load(); });
  $('#f-for').addEventListener('change', (e) => { state.formateurId = e.target.value; state.page = 0; load(); });
  $('#reset').addEventListener('click', () => {
    Object.assign(state, { search: '', categorieId: '', formateurId: '', page: 0 });
    $('#search').value = ''; $('#f-cat').value = ''; $('#f-for').value = '';
    load();
  });
  $('#export-btn').addEventListener('click', async () => {
    try {
      const d = await api('/formations' + qs({ search: state.search, categorieId: state.categorieId, formateurId: state.formateurId, statut: state.tab, page: 0, size: 500 }));
      csvDownload('formations.csv', ['Code', 'Titre', 'Catégorie', 'Niveau', 'Durée (h)', 'Prix HT (€)', 'Format', 'Formateur', 'Statut'],
        d.items.map(f => [f.code, f.titre, f.categorieNom, LABELS.niveau[f.niveau] || '', f.dureeHeures, f.prixHt, LABELS.format[f.format] || f.format, f.formateurNom, FG.STATUS[f.statut][0]]));
    } catch (e) { toast(e.message, 'error'); }
  });

  load();
})();

/* Création / modification d'une formation. Sans ?id= → création. */
(async function () {
  const id = new URLSearchParams(location.search).get('id');
  const { icon, esc, $, $$, api, avatar, toast, ApiError, mount, LABELS, confirmBox } = FG;
  const { content } = await mount({ active: 'formations', crumbs: ['Formations', id ? 'Modifier la formation' : 'Nouvelle formation'] });

  content.innerHTML = '<div class="loading">Chargement…</div>';
  let categories, formateurs, f = null;
  try {
    [categories, formateurs] = await Promise.all([api('/categories'), api('/formateurs')]);
    if (id) f = await api('/formations/' + encodeURIComponent(id));
  } catch (e) {
    content.innerHTML = `<div class="alert error">${esc(e.message)}</div><a class="btn" href="formations.html">Retour aux formations</a>`;
    return;
  }

  const v = f || { titre: '', description: '', categorieId: '', niveau: 'FONDAMENTAUX', dureeHeures: 14, prixHt: 0, format: 'PRESENTIEL', formateurId: '', statut: 'BROUILLON' };
  const opt = (items, sel, valueKey, labelFn, placeholder) =>
    (placeholder ? `<option value="">${placeholder}</option>` : '') +
    items.map(i => `<option value="${esc(i[valueKey])}" ${String(i[valueKey]) === String(sel) ? 'selected' : ''}>${esc(labelFn(i))}</option>`).join('');
  const enumOpts = (map, sel) => Object.entries(map).map(([k, l]) => `<option value="${k}" ${k === sel ? 'selected' : ''}>${esc(l)}</option>`).join('');

  content.innerHTML = `
    <div class="page-head">
      <div>
        <a class="link" href="formations.html" style="display:inline-flex;gap:6px;align-items:center;margin-bottom:10px">${icon('arrowleft', 15)} Retour aux formations</a>
        <h1>${id ? 'Modifier la formation' : 'Nouvelle formation'}</h1>
        <p>${id ? `${esc(v.code)} · Mettez à jour les informations de cette formation.` : 'Renseignez les informations de la formation. Le code est généré automatiquement.'}</p>
      </div>
      <div class="head-actions">
        <a class="btn" href="formations.html">Annuler</a>
        <button class="btn primary" type="submit" form="formation-form" id="save-btn">${icon("check")} ${id ? "Enregistrer les modifications" : "Créer la formation"}</button>
      </div>
    </div>
    <div class="alert error" id="form-error" style="display:none"></div>
    <form id="formation-form" novalidate>
      <div class="edit-grid">
        <div class="stack">
          <div class="card card-pad">
            <div class="sec-title">${icon('book')} Informations générales</div>
            <div class="sec-note">Ces informations sont visibles dans le catalogue.</div>
            <div class="stack-sm">
              <div class="field" data-field="titre"><label>Titre de la formation *</label><input class="input" name="titre" value="${esc(v.titre)}" maxlength="200"><div class="err"></div></div>
              <div class="field" data-field="description"><label>Description *</label><textarea class="textarea" name="description" rows="5">${esc(v.description)}</textarea><div class="err"></div></div>
              <div class="grid-2">
                <div class="field" data-field="categorieId"><label>Catégorie *</label><select class="select" name="categorieId">${opt(categories, v.categorieId, 'id', c => c.nom, 'Choisir…')}</select><div class="err"></div></div>
                <div class="field" data-field="niveau"><label>Niveau</label><select class="select" name="niveau">${enumOpts(LABELS.niveau, v.niveau)}</select><div class="err"></div></div>
              </div>
            </div>
          </div>
          <div class="card card-pad">
            <div class="sec-title">${icon('calendar')} Durée, tarif et format</div>
            <div class="sec-note">Ces informations servent de référence pour la planification des sessions.</div>
            <div class="grid-2">
              <div class="field" data-field="dureeHeures"><label>Durée (heures) *</label><input class="input" name="dureeHeures" type="number" min="1" max="999" value="${esc(v.dureeHeures)}">
                <div class="hint" id="days-hint"></div><div class="err"></div></div>
              <div class="field" data-field="prixHt"><label>Prix (€ HT) *</label><input class="input" name="prixHt" type="number" min="0" step="1" value="${esc(v.prixHt)}">
                <div class="hint">TVA non applicable, art. 261-4-4° du CGI.</div><div class="err"></div></div>
              <div class="field" data-field="format"><label>Format *</label><select class="select" name="format">${enumOpts(LABELS.format, v.format)}</select><div class="err"></div></div>
              <div class="field" data-field="formateurId"><label>Formateur référent *</label><select class="select" name="formateurId">${opt(formateurs.items, v.formateurId, 'id', x => x.firstName + ' ' + x.lastName, 'Choisir…')}</select><div class="err"></div></div>
            </div>
          </div>
        </div>
        <div class="stack">
          <div class="card card-pad">
            <div class="sec-title">${icon('eye')} Publication</div>
            <div class="pub-row" style="margin-top:14px">
              <div><b style="font-size:13px">Visible dans le catalogue</b><div class="hint" style="margin-top:3px;color:var(--muted-2);font-size:11.5px">Les formations non publiées restent en brouillon.</div></div>
              <label class="switch"><input type="checkbox" name="publiee" ${v.statut === 'PUBLIEE' ? 'checked' : ''}><span></span></label>
            </div>
          </div>
          <div class="card card-pad brief">
            <div class="sec-title">${icon('table')} En bref</div>
            <div class="ico">${icon('book', 22)}</div>
            <h4 id="b-titre"></h4>
            <div class="sub" id="b-sub"></div>
            <div class="meta"><span>Durée <b id="b-duree"></b></span><span>Format <b id="b-format"></b></span><span>Prix HT <b id="b-prix"></b></span></div>
            <div class="who" id="b-who"></div>
          </div>
          <div class="info-box">${icon('info')}<span>Les modifications s'appliquent au catalogue dès l'enregistrement. Les sessions déjà planifiées ne sont pas modifiées.</span></div>
        </div>
      </div>
    </form>`;

  const form = $('#formation-form');
  const el = (n) => form.elements[n];

  function brief() {
    const hours = Number(el('dureeHeures').value) || 0;
    const days = Math.ceil(hours / 7);
    $('#days-hint').textContent = hours > 0 ? `Soit ${days} journée${days > 1 ? 's' : ''} de formation.` : '';
    $('#b-titre').textContent = el('titre').value || 'Titre de la formation';
    const cat = categories.find(c => String(c.id) === el('categorieId').value);
    $('#b-sub').textContent = [id ? v.code : null, cat ? cat.nom : null, LABELS.niveau[el('niveau').value]].filter(Boolean).join(' · ');
    $('#b-duree').textContent = hours + ' h';
    $('#b-format').textContent = LABELS.format[el('format').value] || '';
    $('#b-prix').textContent = FG.euro(el('prixHt').value);
    const fo = formateurs.items.find(x => String(x.id) === el('formateurId').value);
    $('#b-who').innerHTML = fo ? `${avatar(fo.firstName, fo.lastName, 34, fo.id)}<div><b>${esc(fo.firstName)} ${esc(fo.lastName)}</b><span>${esc(fo.specialite || 'Formateur référent')}</span></div>` : '';
  }
  form.addEventListener('input', brief);
  form.addEventListener('change', brief);
  brief();

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    $$('.err', form).forEach(x => x.textContent = '');
    $('#form-error').style.display = 'none';
    const num = (n) => el(n).value === '' ? null : Number(el(n).value);
    const body = {
      titre: el('titre').value.trim() || null,
      description: el('description').value.trim() || null,
      categorieId: num('categorieId'),
      niveau: el('niveau').value,
      dureeHeures: num('dureeHeures'),
      prixHt: num('prixHt'),
      format: el('format').value,
      formateurId: num('formateurId'),
      statut: el('publiee').checked ? 'PUBLIEE' : 'BROUILLON'
    };
    const btn = $('#save-btn');
    btn.disabled = true;
    try {
      const saved = id ? await api('/formations/' + id, { method: 'PUT', body }) : await api('/formations', { method: 'POST', body });
      toast(id ? 'Formation mise à jour' : `Formation créée (${saved.code})`, 'ok');
      setTimeout(() => location.href = 'formations.html', 600);
    } catch (err) {
      btn.disabled = false;
      if (err instanceof ApiError) {
        Object.entries(err.errors || {}).forEach(([k, msg]) => { const h = $(`[data-field="${k}"] .err`, form); if (h) h.textContent = msg; });
        const box = $('#form-error'); box.textContent = err.message; box.style.display = 'block';
        window.scrollTo({ top: 0, behavior: 'smooth' });
      } else { throw err; }
    }
  });
})();

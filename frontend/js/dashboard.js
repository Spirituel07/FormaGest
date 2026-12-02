(async function () {
  const { icon, esc, $, $$, api, qs, pill, dateRange, mount, avatar, toast, csvDownload, longDate, MONTHS_LONG } = FG;
  const { content, user } = await mount({ active: 'dashboard', crumbs: ['Tableau de bord'] });

  content.innerHTML = '<div class="loading">Chargement…</div>';
  let year = new Date().getFullYear();

  async function load() {
    let d;
    try { d = await api('/dashboard' + qs({ year })); }
    catch (e) { content.innerHTML = `<div class="alert error">${esc(e.message)}</div>`; return; }
    year = d.year;
    render(d);
  }

  const cap = (s) => s ? s.charAt(0).toUpperCase() + s.slice(1) : s;

  function delta(value, suffix, unit) {
    if (value === null || value === undefined) return '<span class="delta neutral">—</span>';
    if (value === 0) return `<span class="delta neutral">= ${suffix}</span>`;
    const pos = value > 0;
    return `<span class="delta ${pos ? '' : 'neg'}">${pos ? '+' : '−'}${Math.abs(value)}${unit} ${suffix}</span>`;
  }

  function chartSvg(chart) {
    const W = 640, H = 250, L = 38, B = 28, T = 10, R = 8;
    const max = Math.max(10, ...chart.months.map(m => Math.max(m.current, m.previous)));
    const step = Math.max(1, Math.ceil(max / 3 / 10) * 10);
    const top = step * 3;
    const plotH = H - T - B, plotW = W - L - R;
    const y = (v) => T + plotH - (v / top) * plotH;
    const group = plotW / chart.months.length;
    const bw = Math.min(26, group * 0.28);
    let svg = `<svg viewBox="0 0 ${W} ${H}" width="100%" role="img" aria-label="Inscriptions validées par mois">`;
    for (let i = 0; i <= 3; i++) {
      const v = i * step;
      svg += `<line x1="${L}" x2="${W - R}" y1="${y(v)}" y2="${y(v)}" stroke="#e6e9f0" stroke-width="1"/>`;
      svg += `<text x="${L - 10}" y="${y(v) + 4}" text-anchor="end" font-size="11" fill="#8b93a6">${v}</text>`;
    }
    chart.months.forEach((m, i) => {
      const cx = L + group * i + group / 2;
      const hPrev = (m.previous / top) * plotH, hCur = (m.current / top) * plotH;
      svg += `<rect x="${cx - bw - 2}" y="${y(m.previous)}" width="${bw}" height="${hPrev}" rx="4" fill="#dbe4f7"><title>${chart.previousYear} · ${m.label} : ${m.previous}</title></rect>`;
      svg += `<rect x="${cx + 2}" y="${y(m.current)}" width="${bw}" height="${hCur}" rx="4" fill="#2c5fd8"><title>${chart.year} · ${m.label} : ${m.current}</title></rect>`;
      svg += `<text x="${cx}" y="${H - 8}" text-anchor="middle" font-size="11.5" fill="#6d768a">${cap(m.label.replace('.', ''))}</text>`;
    });
    return svg + '</svg>';
  }

  function render(d) {
    const now = new Date();
    const k = d.kpis;
    const lastMonth = d.chart.months[d.chart.months.length - 1];
    const years = d.years.map(y => `<option value="${y}" ${y === d.year ? 'selected' : ''}>Année ${y}</option>`).join('');
    const t = d.todo;
    const sessionRows = d.prochainesSessions.map(s => {
      const pct = s.capaciteMax ? Math.min(100, Math.round(100 * s.inscrits / s.capaciteMax)) : 0;
      return `<tr>
        <td><div class="cell-title"><b>${esc(s.formationTitre)}</b><span>${esc(s.code)}${s.lieu ? ' · ' + esc(s.lieu) : ''}</span></div></td>
        <td>${esc(dateRange(s.dateDebut, s.dateFin))}</td>
        <td>${esc(s.formateurNom || '—')}</td>
        <td>${s.inscrits} / ${s.capaciteMax}<div class="progress"><i style="width:${pct}%"></i></div></td>
        <td>${pill(s.statut)}</td></tr>`;
    }).join('');

    content.innerHTML = `
      <div class="page-head">
        <div>
          <h1>Bonjour ${esc(user.firstName)} 👋</h1>
          <p>Voici l'essentiel de votre activité. ${esc(cap(longDate(now)))}.</p>
        </div>
        <div class="head-actions">
          <select class="select" id="year-select" style="min-width:140px">${years}</select>
          <button class="btn" id="export-btn" type="button">${icon('download')} Exporter le bilan</button>
        </div>
      </div>

      <div class="kpis">
        <div class="card kpi"><div class="top">Formations en cours <span class="ico">${icon('book')}</span></div>
          <div class="val">${k.formationsEnCours.value}</div>${delta(k.formationsEnCours.delta, 'par rapport à ' + d.moisPrecedent, '')}</div>
        <div class="card kpi"><div class="top">Inscrits ${d.year} <span class="ico">${icon('users')}</span></div>
          <div class="val">${k.inscrits}</div><span class="delta neutral">Apprenants uniques en ${d.year}</span></div>
        <div class="card kpi"><div class="top">Taux de remplissage <span class="ico">${icon('trending')}</span></div>
          <div class="val">${k.tauxRemplissage.value == null ? '—' : k.tauxRemplissage.value + ' %'}</div>${delta(k.tauxRemplissage.delta, 'points ce mois-ci', '')}</div>
        <div class="card kpi"><div class="top">Taux de réussite <span class="ico">${icon('award')}</span></div>
          <div class="val">${k.tauxReussite.value == null ? '—' : k.tauxReussite.value + ' %'}</div>${delta(k.tauxReussite.delta, 'points cette année', '')}</div>
      </div>

      <div class="dash-row">
        <div class="card chart-card">
          <div class="chart-head">
            <div><h3>Inscriptions par mois</h3>
              <div class="sub">Inscriptions validées · ${lastMonth ? lastMonth.current : 0} en ${esc(MONTHS_LONG[(lastMonth ? lastMonth.month : 1) - 1])} ${d.year}</div></div>
            <div class="legend"><span><i style="background:#2c5fd8"></i>${d.chart.year}</span><span><i style="background:#dbe4f7"></i>${d.chart.previousYear}</span></div>
          </div>
          ${chartSvg(d.chart)}
        </div>
        <div class="card todo-card">
          <div class="todo-head"><h3>À suivre aujourd'hui</h3><span class="tag">${t.inscriptionsAValider + t.sessionsAPreparer + t.attestationsAEnvoyer} actions</span></div>
          <div class="todo"><span class="ico amber">${icon('clipboard')}</span><div class="txt"><b>Inscriptions à valider</b><span>Demandes en attente de validation</span></div><span class="n">${t.inscriptionsAValider}</span></div>
          <div class="todo"><span class="ico blue">${icon('folder')}</span><div class="txt"><b>Sessions à préparer</b><span>Débutent dans les 14 prochains jours</span></div><span class="n">${t.sessionsAPreparer}</span></div>
          <div class="todo"><span class="ico green">${icon('award')}</span><div class="txt"><b>Attestations à envoyer</b><span>${esc(t.attestationsSousTitre || 'Participants ayant réussi')}</span></div><span class="n">${t.attestationsAEnvoyer}</span></div>
        </div>
      </div>

      <div class="card table-card">
        <div class="section-head"><h3>Prochaines sessions <span class="tag">${esc(cap(d.moisCourant))}</span></h3>
          <a href="sessions.html" class="link">Voir toutes les sessions →</a></div>
        <table class="t"><thead><tr><th>Formation</th><th>Dates</th><th>Formateur</th><th>Inscrits</th><th>Statut</th></tr></thead>
          <tbody>${sessionRows || '<tr><td colspan="5"><div class="empty">Aucune session à venir.</div></td></tr>'}</tbody></table>
      </div>`;

    $('#year-select').addEventListener('change', (e) => { year = Number(e.target.value); load(); });
    $('#export-btn').addEventListener('click', () => {
      csvDownload(`bilan-formagest-${d.year}.csv`, ['Indicateur', 'Valeur'], [
        ['Année', d.year],
        ['Formations en cours', k.formationsEnCours.value],
        ['Inscrits ' + d.year, k.inscrits],
        ['Taux de remplissage (%)', k.tauxRemplissage.value == null ? '' : k.tauxRemplissage.value],
        ['Taux de réussite (%)', k.tauxReussite.value == null ? '' : k.tauxReussite.value],
        ['Inscriptions à valider', t.inscriptionsAValider],
        ['Sessions à préparer', t.sessionsAPreparer],
        ['Attestations à envoyer', t.attestationsAEnvoyer]
      ].concat(d.chart.months.map(m => ['Inscriptions validées ' + m.label + ' ' + d.chart.year, m.current])));
      toast('Bilan exporté', 'ok');
    });
  }

  load();
})();

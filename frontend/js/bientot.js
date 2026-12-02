(async function () {
  const { esc, mount } = FG;
  const page = new URLSearchParams(location.search).get('page') || 'Cette page';
  const { content } = await mount({ active: null, crumbs: [page] });
  content.innerHTML = `
    <div class="page-head"><div><h1>${esc(page)}</h1><p>Cette fonctionnalité sera disponible dans une prochaine version.</p></div></div>
    <div class="card empty">${FG.icon('calendar', 28)}<p style="margin-top:12px">Bientôt disponible.</p>
      <p style="margin-top:14px"><a class="btn" href="index.html">Retour au tableau de bord</a></p></div>`;
})();

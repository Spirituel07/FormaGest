(async function () {
  const { icon, esc, $, $$, api, Auth, mount } = FG;

  if (Auth.token) {
    // Déjà connecté : on vérifie la session avant de rediriger.
    try { await api('/auth/me'); location.replace('index.html'); return; } catch (e) { Auth.clear(); }
  }

  const { content } = await mount({ anonymous: true, active: null, crumbs: ['Connexion'] });

  content.innerHTML = `
    <div class="page-head">
      <div><h1>Connexion</h1><p>Accédez à votre espace de gestion des formations.</p></div>
    </div>
    <div class="login-wrap" style="margin-top:0">
      <div class="card login-card">
        <section class="login-left">
          <div class="txt">
            <div class="kick">${icon('sparkles')} FormaGest · Gestion de formations</div>
            <h2>Pilotez vos formations,<br>simplement.</h2>
            <p>Catalogue, sessions, formateurs et participants : tout votre organisme de formation au même endroit.</p>
            <div class="nums">
              <div><b id="stat-formations">—</b><span>formations publiées</span></div>
              <div><b id="stat-apprenants">—</b><span>apprenants accompagnés</span></div>
            </div>
          </div>
          <div class="login-art" aria-hidden="true">
            <svg viewBox="0 0 400 200" preserveAspectRatio="xMidYMid slice">
              <defs>
                <linearGradient id="g1" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#4b79d8" stop-opacity=".55"/><stop offset="1" stop-color="#2a4f98" stop-opacity="0"/></linearGradient>
              </defs>
              <circle cx="330" cy="40" r="120" fill="url(#g1)"/>
              <circle cx="60" cy="190" r="110" fill="url(#g1)"/>
              <g fill="none" stroke="#8fb0ee" stroke-opacity=".35" stroke-width="1.2">
                <rect x="40" y="60" width="150" height="92" rx="8"/><path d="M40 82h150M64 60v92"/>
                <rect x="215" y="86" width="140" height="78" rx="8"/><path d="M215 108h140"/>
              </g>
              <g fill="#cfe0ff" fill-opacity=".85">
                <circle cx="94" cy="104" r="7"/><rect x="108" y="99" width="62" height="5" rx="2.5"/><rect x="108" y="110" width="38" height="4" rx="2" fill-opacity=".5"/>
                <circle cx="94" cy="130" r="7"/><rect x="108" y="125" width="52" height="5" rx="2.5"/><rect x="108" y="136" width="30" height="4" rx="2" fill-opacity=".5"/>
                <rect x="232" y="124" width="90" height="6" rx="3"/><rect x="232" y="138" width="62" height="5" rx="2.5" fill-opacity=".5"/>
              </g>
            </svg>
          </div>
        </section>
        <section class="login-right">
          <h3>Bon retour parmi nous</h3>
          <p class="sub">Connectez-vous pour accéder à votre espace.</p>
          <form id="login-form" novalidate>
            <div class="lbl">Je me connecte en tant que</div>
            <div class="role-tabs" id="role-tabs">
              <button type="button" data-role="ADMIN" class="active">${icon('shield', 20)}Admin</button>
              <button type="button" data-role="FORMATEUR">${icon('monitor', 20)}Formateur</button>
              <button type="button" data-role="APPRENANT">${icon('cap', 20)}Apprenant</button>
            </div>
            <div class="alert error" id="login-error" style="display:none"></div>
            <div class="field" style="margin-bottom:16px">
              <label for="email">Adresse e-mail</label>
              <div class="input-icon">${icon('mail')}<input class="input" id="email" type="email" autocomplete="username" placeholder="vous@entreprise.fr"></div>
            </div>
            <div class="field">
              <label for="password">Mot de passe</label>
              <div class="input-icon">${icon('lock')}<input class="input" id="password" type="password" autocomplete="current-password" placeholder="••••••••••">
                <button type="button" class="icon-btn eye" id="toggle-pwd" aria-label="Afficher le mot de passe">${icon('eye')}</button></div>
            </div>
            <div class="login-row">
              <label><input type="checkbox" id="remember" checked> Se souvenir de moi</label>
              <button type="button" class="link" id="forgot">Mot de passe oublié ?</button>
            </div>
            <button class="btn primary block" id="login-btn" type="submit">Se connecter ${icon('chevright', 16)}</button>
          </form>
          <div class="login-foot">
            <div class="lock">${icon('lock')} Connexion sécurisée</div>
            <div>Besoin d'un accès ? <a href="mailto:support@academieforma.fr">Contactez votre administrateur</a></div>
          </div>
        </section>
      </div>
      <div class="page-foot"><span>© ${new Date().getFullYear()} FormaGest</span><div><span>Mentions légales</span><span>Confidentialité</span><span>Support</span></div></div>
    </div>`;

  // Chiffres publics (facultatifs : en cas d'échec on garde les tirets)
  api('/public/stats', { anonymous: true }).then(s => {
    $('#stat-formations').textContent = s.formationsPubliees;
    $('#stat-apprenants').textContent = s.apprenantsActifs;
  }).catch(() => {});

  let role = 'ADMIN';
  $$('#role-tabs button').forEach(b => b.addEventListener('click', () => {
    role = b.dataset.role;
    $$('#role-tabs button').forEach(x => x.classList.toggle('active', x === b));
  }));

  $('#toggle-pwd').addEventListener('click', () => {
    const input = $('#password'), show = input.type === 'password';
    input.type = show ? 'text' : 'password';
    $('#toggle-pwd').innerHTML = icon(show ? 'eyeoff' : 'eye');
  });
  $('#forgot').addEventListener('click', () => FG.toast("Contactez votre administrateur pour réinitialiser votre mot de passe."));

  const errorBox = $('#login-error');
  const showError = (msg) => { errorBox.textContent = msg; errorBox.style.display = 'block'; };

  $('#login-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    errorBox.style.display = 'none';
    const email = $('#email').value.trim(), password = $('#password').value;
    if (!email || !password) { showError("Saisissez votre e-mail et votre mot de passe."); return; }
    const btn = $('#login-btn');
    btn.disabled = true;
    try {
      const res = await api('/auth/login', { method: 'POST', body: { email, password, role }, anonymous: true });
      if (res.user.role === 'APPRENANT') {
        showError("L'espace apprenant n'est pas encore disponible dans cette version.");
        btn.disabled = false;
        return;
      }
      Auth.save(res.accessToken, $('#remember').checked);
      location.href = 'index.html';
    } catch (err) {
      showError(err.status === 401 ? 'E-mail, mot de passe ou profil incorrect.' : err.message);
      btn.disabled = false;
    }
  });
})();

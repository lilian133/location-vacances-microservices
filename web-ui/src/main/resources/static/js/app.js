(function () {
  'use strict';

  // 1. Confirmation avant les actions sensibles : <form data-confirm="Message ?">
  document.addEventListener('submit', function (e) {
    var msg = e.target.getAttribute && e.target.getAttribute('data-confirm');
    if (msg && !window.confirm(msg)) { e.preventDefault(); }
  });

  // 2. Menu latéral sur mobile
  var burger = document.getElementById('burger');
  var rideau = document.getElementById('rideau');
  function basculer(ouvrir) {
    document.body.classList.toggle('menu-ouvert', ouvrir);
    if (burger) { burger.setAttribute('aria-expanded', ouvrir ? 'true' : 'false'); }
  }
  if (burger) { burger.addEventListener('click', function () { basculer(!document.body.classList.contains('menu-ouvert')); }); }
  if (rideau) { rideau.addEventListener('click', function () { basculer(false); }); }

  // 3. Navigation au clavier entre les champs d'un formulaire
  //    ↑ ↓ : champs texte ; Ctrl + ↑ ↓ : listes, nombres, dates, zones de texte
  document.addEventListener('keydown', function (e) {
    if (e.key !== 'ArrowDown' && e.key !== 'ArrowUp') { return; }
    var t = e.target;
    if (!t || !t.form || ['INPUT', 'SELECT', 'TEXTAREA'].indexOf(t.tagName) < 0) { return; }
    var textuel = t.tagName === 'INPUT' && ['text', 'email', 'tel', 'password', 'url', 'search'].indexOf(t.type) >= 0;
    if (!textuel && !e.ctrlKey) { return; }
    var champs = Array.prototype.filter.call(t.form.querySelectorAll('input, select, textarea, button[type="submit"]'), function (c) {
      return !c.disabled && c.type !== 'hidden' && c.offsetParent !== null;
    });
    var i = champs.indexOf(t);
    var cible = champs[i + (e.key === 'ArrowDown' ? 1 : -1)];
    if (cible) {
      e.preventDefault();
      cible.focus();
      if (cible.select && ['text', 'email', 'tel', 'password', 'url', 'search', 'number'].indexOf(cible.type) >= 0) { cible.select(); }
    }
  });

  // 4. Dates : pas de date passée, le départ suit l'arrivée
  var aujourdhui = new Date(Date.now() - new Date().getTimezoneOffset() * 60000).toISOString().slice(0, 10);
  document.querySelectorAll('input[type="date"][data-futur]').forEach(function (d) { d.min = aujourdhui; });
  document.querySelectorAll('input[type="date"][data-arrivee]').forEach(function (arr) {
    var dep = document.querySelector('input[type="date"][data-depart="' + arr.getAttribute('data-arrivee') + '"]');
    if (!dep) { return; }
    function aligner() { if (arr.value) { dep.min = arr.value; if (dep.value && dep.value <= arr.value) { dep.value = ''; } } }
    arr.addEventListener('change', aligner); aligner();
  });

  // 5. Envoi de photos : zone de dépôt et aperçu avant l'envoi
  document.querySelectorAll('.depot').forEach(function (zone) {
    var champ = zone.querySelector('input[type="file"]');
    var apercu = zone.parentElement.querySelector('.apercus');
    function montrer() {
      if (!apercu) { return; }
      apercu.innerHTML = '';
      Array.prototype.forEach.call(champ.files, function (f) {
        if (!/^image\//.test(f.type)) { return; }
        var img = document.createElement('img');
        img.src = URL.createObjectURL(f); img.alt = f.name;
        apercu.appendChild(img);
      });
      var bouton = zone.parentElement.querySelector('[data-envoi]');
      if (bouton) { bouton.disabled = champ.files.length === 0; }
    }
    champ.addEventListener('change', montrer);
    ['dragenter', 'dragover'].forEach(function (n) { zone.addEventListener(n, function (e) { e.preventDefault(); zone.classList.add('survol'); }); });
    ['dragleave', 'drop'].forEach(function (n) { zone.addEventListener(n, function () { zone.classList.remove('survol'); }); });
    zone.addEventListener('drop', function (e) { e.preventDefault(); if (e.dataTransfer.files.length) { champ.files = e.dataTransfer.files; montrer(); } });
  });

  // 6. Galerie : cliquer sur une miniature l'affiche en grand
  document.querySelectorAll('[data-galerie] [data-vignette]').forEach(function (v) {
    v.addEventListener('click', function () {
      var grande = document.querySelector('[data-galerie-grande]');
      if (grande) { grande.src = v.getAttribute('data-vignette'); }
      document.querySelectorAll('[data-galerie] [data-vignette]').forEach(function (x) { x.classList.remove('active'); });
      v.classList.add('active');
    });
  });
  // 7. Mots de passe masqués avec un bouton « afficher / masquer »
  document.querySelectorAll('input[type="password"]').forEach(function (champ) {
    var btn = document.createElement('button');
    btn.type = 'button'; btn.className = 'voir-mdp';
    btn.setAttribute('aria-label', 'Afficher le mot de passe'); btn.title = 'Afficher / masquer';
    btn.innerHTML = '<i class="bi bi-eye"></i>';
    btn.addEventListener('click', function () {
      var cache = champ.type === 'password';
      champ.type = cache ? 'text' : 'password';
      btn.innerHTML = '<i class="bi ' + (cache ? 'bi-eye-slash' : 'bi-eye') + '"></i>';
      btn.setAttribute('aria-label', cache ? 'Masquer le mot de passe' : 'Afficher le mot de passe');
    });
    if (champ.parentElement.classList.contains('champ-icone')) {
      champ.parentElement.appendChild(btn);
    } else {
      var groupe = document.createElement('div'); groupe.className = 'input-group';
      champ.parentNode.insertBefore(groupe, champ); groupe.appendChild(champ); groupe.appendChild(btn);
    }
  });

  // 8. Liste déroulante d'équipements : filtre de recherche et résumé des choix
  document.querySelectorAll('[data-equip]').forEach(function (zone) {
    var etiquette = zone.querySelector('[data-equip-label]');
    var cases = zone.querySelectorAll('input[type="checkbox"]');
    function resume() {
      var noms = [];
      cases.forEach(function (c) { if (c.checked) { noms.push(c.value); } });
      etiquette.textContent = noms.length === 0 ? 'Tous les équipements'
        : (noms.length <= 2 ? noms.join(', ') : noms.length + ' équipements choisis');
    }
    cases.forEach(function (c) { c.addEventListener('change', resume); });
    var filtre = zone.querySelector('[data-equip-filtre]');
    if (filtre) {
      filtre.addEventListener('input', function () {
        var t = filtre.value.toLowerCase();
        zone.querySelectorAll('.form-check').forEach(function (d) {
          d.style.display = d.textContent.toLowerCase().indexOf(t) >= 0 ? '' : 'none';
        });
      });
      filtre.addEventListener('keydown', function (e) { if (e.key === 'Enter') { e.preventDefault(); } e.stopPropagation(); });
    }
    resume();
  });
})();

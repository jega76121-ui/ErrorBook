(function () {
  'use strict';
  EB.renderNav('home');
  EB.renderFooter();

  var form = document.getElementById('hero-search');
  var input = document.getElementById('hero-query');
  var box = document.getElementById('suggestions');

  form.addEventListener('submit', function (ev) {
    ev.preventDefault();
    var q = input.value.trim();
    window.location.href = '/errors.html' + EB.qs({ q: q });
  });

  /* live suggestions */
  function hideSuggestions() { box.classList.add('d-none'); box.innerHTML = ''; }
  var suggest = EB.debounce(function () {
    var q = input.value.trim();
    if (q.length < 2) { hideSuggestions(); return; }
    EB.get('/api/errors/search' + EB.qs({ q: q, size: 6 })).then(function (page) {
      if (input.value.trim() !== q) { return; }
      if (!page.content.length) {
        box.innerHTML = '<div class="sg-empty">No matches for "' + EB.esc(q) + '". Press Enter to search anyway.</div>';
      } else {
        box.innerHTML = page.content.map(function (e) {
          return '<a href="/error-details.html?id=' + encodeURIComponent(e.id) + '" role="option">' + EB.langBadge(e.languageName, e.languageColor) +
            '<span>' + EB.esc(e.title) + '</span></a>';
        }).join('');
      }
      box.classList.remove('d-none');
    }).catch(hideSuggestions);
  }, 250);
  input.addEventListener('input', suggest);
  input.addEventListener('keydown', function (ev) { if (ev.key === 'Escape') { hideSuggestions(); } });
  document.addEventListener('click', function (ev) { if (!form.contains(ev.target)) { hideSuggestions(); } });

  /* statistics + recent + popular come from one call */
  function showSectionError(id, message, retry) {
    var el = document.getElementById(id);
    el.innerHTML = '<div class="col-12">' + EB.errorState(message) + '</div>';
    var btn = el.querySelector('[data-retry]');
    if (btn) { btn.addEventListener('click', retry); }
  }

  function renderCards(id, list, emptyText) {
    var el = document.getElementById(id);
    el.innerHTML = list.length ? list.map(EB.errorCard).join('') :
      '<div class="col-12">' + EB.emptyState('bi-inbox', 'Nothing here yet', emptyText) + '</div>';
  }

  function loadStatsAndLists() {
    document.getElementById('recent').innerHTML = EB.skeletonCards(3);
    document.getElementById('popular').innerHTML = EB.skeletonCards(3);
    EB.get('/api/dashboard/statistics').then(function (s) {
      EB.countUp(document.getElementById('stat-errors'), s.totalErrors);
      EB.countUp(document.getElementById('stat-languages'), s.totalLanguages);
      EB.countUp(document.getElementById('stat-categories'), s.totalCategories);
      EB.countUp(document.getElementById('stat-views'), s.totalViews);
      // The statistics call returns 5 items each; ask for 6 so the grid fills two rows of three.
      return Promise.all([
        EB.get('/api/errors' + EB.qs({ sort: 'newest', size: 6 })),
        EB.get('/api/errors' + EB.qs({ sort: 'popular', size: 6 }))
      ]);
    }).then(function (pages) {
      renderCards('recent', pages[0].content, 'Errors added by the administrator will appear here.');
      renderCards('popular', pages[1].content, 'Open some solutions and the most viewed ones will show up here.');
    }).catch(function (err) {
      showSectionError('recent', err.message, loadStatsAndLists);
      showSectionError('popular', err.message, loadStatsAndLists);
    });
  }

  function loadLanguages() {
    EB.get('/api/languages').then(function (languages) {
      var el = document.getElementById('languages');
      if (!languages.length) { el.innerHTML = '<div class="col-12">' + EB.emptyState('bi-translate', 'No languages yet', 'The administrator can add languages in the admin panel.') + '</div>'; return; }
      el.innerHTML = languages.map(function (l) {
        return '<div class="col-6 col-md-4 col-lg-3"><a class="eb-card lang-card" href="/errors.html?languageId=' + encodeURIComponent(l.id) + '">' +
          '<div class="fw-bold mb-1"><span class="dot" style="background:' + EB.esc(l.color) + '"></span>' + EB.esc(l.name) + '</div>' +
          '<div class="count-chip">' + EB.formatNumber(l.errorCount) + ' error' + (l.errorCount === 1 ? '' : 's') + '</div></a></div>';
      }).join('');
    }).catch(function (err) { showSectionError('languages', err.message, loadLanguages); });
  }

  function loadCategories() {
    EB.get('/api/categories').then(function (categories) {
      var el = document.getElementById('categories');
      if (!categories.length) { el.innerHTML = '<div class="col-12">' + EB.emptyState('bi-tags', 'No categories yet', 'The administrator can add categories in the admin panel.') + '</div>'; return; }
      el.innerHTML = categories.map(function (c) {
        return '<div class="col-sm-6 col-lg-3"><a class="eb-card cat-card" href="/errors.html?categoryId=' + encodeURIComponent(c.id) + '">' +
          '<div class="cat-icon"><i class="bi ' + EB.esc(c.icon) + '"></i></div>' +
          '<div class="fw-bold">' + EB.esc(c.name) + '</div>' +
          '<div class="text-muted small mb-2">' + EB.esc(c.description || '') + '</div>' +
          '<div class="count-chip">' + EB.formatNumber(c.errorCount) + ' error' + (c.errorCount === 1 ? '' : 's') + '</div></a></div>';
      }).join('');
    }).catch(function (err) { showSectionError('categories', err.message, loadCategories); });
  }

  loadLanguages();
  loadCategories();
  loadStatsAndLists();
})();

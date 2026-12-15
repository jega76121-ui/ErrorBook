(function () {
  'use strict';
  EB.renderNav('explore');
  EB.renderFooter();

  var PAGE_SIZE = 9;
  var els = {
    q: document.getElementById('f-q'),
    language: document.getElementById('f-language'),
    category: document.getElementById('f-category'),
    sort: document.getElementById('f-sort'),
    clear: document.getElementById('f-clear'),
    info: document.getElementById('result-info'),
    results: document.getElementById('results'),
    pagination: document.getElementById('pagination'),
    form: document.getElementById('filter-form')
  };
  var state = { q: '', languageId: '', categoryId: '', sort: 'newest', page: 0 };
  var requestCounter = 0;

  function readUrl() {
    var p = new URLSearchParams(window.location.search);
    state.q = p.get('q') || '';
    state.languageId = p.get('languageId') || '';
    state.categoryId = p.get('categoryId') || '';
    state.sort = p.get('sort') || 'newest';
    state.page = Math.max(parseInt(p.get('page') || '0', 10) || 0, 0);
  }

  function writeUrl() {
    var qs = EB.qs({ q: state.q, languageId: state.languageId, categoryId: state.categoryId,
      sort: state.sort === 'newest' ? '' : state.sort, page: state.page || '' });
    history.replaceState(null, '', '/errors.html' + qs);
  }

  function syncControls() {
    els.q.value = state.q;
    els.language.value = state.languageId;
    els.category.value = state.categoryId;
    els.sort.value = state.sort;
  }

  function load() {
    var ticket = ++requestCounter;
    writeUrl();
    els.results.innerHTML = EB.skeletonCards(6);
    els.info.textContent = 'Searching...';
    EB.get('/api/errors' + EB.qs({ q: state.q, languageId: state.languageId, categoryId: state.categoryId,
      sort: state.sort, page: state.page, size: PAGE_SIZE })).then(function (page) {
      if (ticket !== requestCounter) { return; }
      if (page.totalPages > 0 && state.page >= page.totalPages) { state.page = page.totalPages - 1; load(); return; }
      if (!page.content.length) {
        els.info.textContent = '0 results';
        els.results.innerHTML = '<div class="col-12">' + EB.emptyState('bi-search', 'No errors found',
          'Try a shorter keyword, or clear the filters.', '<button type="button" class="btn btn-primary btn-sm" data-clear>Clear filters</button>') + '</div>';
        var b = els.results.querySelector('[data-clear]');
        if (b) { b.addEventListener('click', clearFilters); }
        els.pagination.innerHTML = '';
        return;
      }
      var from = page.page * page.size + 1, to = from + page.content.length - 1;
      els.info.textContent = 'Showing ' + from + '-' + to + ' of ' + EB.formatNumber(page.totalElements) + ' error' + (page.totalElements === 1 ? '' : 's');
      els.results.innerHTML = page.content.map(EB.errorCard).join('');
      EB.renderPagination(els.pagination, page, function (p) {
        state.page = p;
        load();
        window.scrollTo({ top: 0, behavior: 'smooth' });
      });
    }).catch(function (err) {
      if (ticket !== requestCounter) { return; }
      els.info.textContent = '';
      els.results.innerHTML = '<div class="col-12">' + EB.errorState(err.message) + '</div>';
      var retry = els.results.querySelector('[data-retry]');
      if (retry) { retry.addEventListener('click', load); }
      els.pagination.innerHTML = '';
    });
  }

  function clearFilters() {
    state = { q: '', languageId: '', categoryId: '', sort: 'newest', page: 0 };
    syncControls();
    load();
  }

  var onSearchInput = EB.debounce(function () { state.q = els.q.value.trim(); state.page = 0; load(); }, 300);
  els.q.addEventListener('input', onSearchInput);
  els.form.addEventListener('submit', function (ev) { ev.preventDefault(); state.q = els.q.value.trim(); state.page = 0; load(); });
  els.language.addEventListener('change', function () { state.languageId = els.language.value; state.page = 0; load(); });
  els.category.addEventListener('change', function () { state.categoryId = els.category.value; state.page = 0; load(); });
  els.sort.addEventListener('change', function () { state.sort = els.sort.value; state.page = 0; load(); });
  els.clear.addEventListener('click', clearFilters);

  readUrl();
  Promise.all([EB.get('/api/languages'), EB.get('/api/categories')]).then(function (lists) {
    EB.fillSelect(els.language, lists[0], 'All languages', state.languageId);
    EB.fillSelect(els.category, lists[1], 'All categories', state.categoryId);
  }).catch(function () { /* filters stay empty; search still works */ }).then(function () {
    syncControls();
    load();
  });
})();

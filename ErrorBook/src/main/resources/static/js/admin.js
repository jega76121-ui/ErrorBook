(function () {
  'use strict';

  var ICONS = ['bi-bug', 'bi-code-slash', 'bi-cpu', 'bi-lightning-charge', 'bi-braces', 'bi-puzzle', 'bi-memory', 'bi-database',
    'bi-layout-text-window', 'bi-terminal', 'bi-exclamation-triangle', 'bi-shield-lock', 'bi-globe', 'bi-palette', 'bi-gear'];
  var ALIASES = ['plaintext', 'java', 'python', 'c', 'cpp', 'csharp', 'javascript', 'typescript', 'xml', 'css', 'sql', 'php', 'ruby',
    'go', 'rust', 'kotlin', 'swift', 'bash', 'json', 'yaml', 'markdown'];
  var TITLES = { dashboard: 'Dashboard', errors: 'Errors', categories: 'Categories', languages: 'Languages' };

  var state = {
    languages: [], categories: [],
    list: { q: '', languageId: '', categoryId: '', sort: 'newest', page: 0, size: 10 },
    related: [], confirmAction: null, view: 'dashboard'
  };

  function $(id) { return document.getElementById(id); }
  function modal(id) { return bootstrap.Modal.getOrCreateInstance($(id)); }

  /* ---------- helpers ---------- */
  function fail(err) {
    if (err && err.status === 401) { window.location.replace('/login.html'); return; }
    EB.toast((err && err.message) || 'Something went wrong', 'error');
  }

  function setBusy(button, busy, label) {
    if (busy) {
      button.dataset.label = button.innerHTML;
      button.disabled = true;
      button.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>' + label;
    } else {
      button.disabled = false;
      if (button.dataset.label) { button.innerHTML = button.dataset.label; }
    }
  }

  function clearFieldErrors(form) {
    form.querySelectorAll('.is-invalid').forEach(function (el) { el.classList.remove('is-invalid'); });
    form.querySelectorAll('.invalid-feedback.dyn').forEach(function (el) { el.remove(); });
  }

  function showFieldErrors(form, fieldErrors) {
    var shown = false;
    Object.keys(fieldErrors || {}).forEach(function (name) {
      var el = form.elements[name];
      if (!el || el.length) { return; }
      el.classList.add('is-invalid');
      var div = document.createElement('div');
      div.className = 'invalid-feedback dyn';
      div.textContent = fieldErrors[name];
      el.insertAdjacentElement('afterend', div);
      if (!shown) { el.focus(); shown = true; }
    });
  }

  function confirmDelete(message, action) {
    $('confirm-text').textContent = message;
    state.confirmAction = action;
    modal('confirm-modal').show();
  }

  function emptyRow(cols, text) {
    return '<tr><td colspan="' + cols + '" class="text-center py-4 text-muted">' + EB.esc(text) + '</td></tr>';
  }

  function loadingRow(cols) {
    return '<tr><td colspan="' + cols + '" class="loading-row"><div class="spinner-border spinner-border-sm me-2"></div>Loading...</td></tr>';
  }

  /* ---------- navigation ---------- */
  function showView(name) {
    if (!TITLES[name]) { name = 'dashboard'; }
    state.view = name;
    Object.keys(TITLES).forEach(function (v) { $('view-' + v).classList.toggle('active', v === name); });
    document.querySelectorAll('.sidebar [data-view]').forEach(function (b) { b.classList.toggle('active', b.getAttribute('data-view') === name); });
    $('view-title').textContent = TITLES[name];
    document.body.classList.remove('sidebar-open');
    if (window.location.hash !== '#' + name) { history.replaceState(null, '', '#' + name); }
    if (name === 'dashboard') { loadDashboard(); }
    if (name === 'errors') { loadErrors(); }
    if (name === 'categories') { renderCategories(); }
    if (name === 'languages') { renderLanguages(); }
  }

  /* ---------- reference data (languages & categories) ---------- */
  function loadRefs() {
    return Promise.all([EB.get('/api/languages'), EB.get('/api/categories')]).then(function (lists) {
      state.languages = lists[0];
      state.categories = lists[1];
      EB.fillSelect($('ea-language'), state.languages, 'All languages', state.list.languageId);
      EB.fillSelect($('ea-category'), state.categories, 'All categories', state.list.categoryId);
    });
  }

  function refreshAfterChange() {
    return loadRefs().then(function () {
      if (state.view === 'errors') { loadErrors(); }
      if (state.view === 'categories') { renderCategories(); }
      if (state.view === 'languages') { renderLanguages(); }
      if (state.view === 'dashboard') { loadDashboard(); }
    }).catch(fail);
  }

  /* ---------- dashboard ---------- */
  function barList(items, colorFn) {
    if (!items.length) { return '<p class="text-muted mb-0">No data yet.</p>'; }
    var max = Math.max.apply(null, items.map(function (i) { return i.count; }).concat([1]));
    return items.map(function (i) {
      var color = colorFn(i);
      return '<div class="bar-row"><div class="name" title="' + EB.esc(i.name) + '">' + EB.esc(i.name) + '</div>' +
        '<div class="bar-track"><div class="bar-fill" style="width:' + Math.round(i.count / max * 100) + '%;' + (color ? 'background:' + EB.esc(color) : '') + '"></div></div>' +
        '<div class="num">' + EB.formatNumber(i.count) + '</div></div>';
    }).join('');
  }

  function miniList(list, showViews) {
    if (!list.length) { return '<p class="text-muted mb-0">Nothing yet.</p>'; }
    return list.map(function (e) {
      return '<a class="related-link" href="/error-details.html?id=' + encodeURIComponent(e.id) + '" target="_blank" rel="noopener">' + EB.langBadge(e.languageName, e.languageColor) +
        '<span class="flex-fill">' + EB.esc(e.title) + '</span><span class="text-muted small">' + (showViews ? EB.formatNumber(e.viewCount) + ' views' : EB.formatDate(e.createdAt)) + '</span></a>';
    }).join('');
  }

  function loadDashboard() {
    EB.get('/api/dashboard/statistics').then(function (s) {
      EB.countUp($('ds-errors'), s.totalErrors);
      EB.countUp($('ds-languages'), s.totalLanguages);
      EB.countUp($('ds-categories'), s.totalCategories);
      EB.countUp($('ds-views'), s.totalViews);
      $('ds-by-language').innerHTML = barList(s.errorsByLanguage, function (i) { return i.color; });
      $('ds-by-category').innerHTML = barList(s.errorsByCategory, function () { return ''; });
      $('ds-popular').innerHTML = miniList(s.popularErrors, true);
      $('ds-recent').innerHTML = miniList(s.recentErrors, false);
    }).catch(fail);
  }

  /* ---------- errors list ---------- */
  function loadErrors() {
    var l = state.list;
    $('errors-body').innerHTML = loadingRow(6);
    EB.get('/api/errors' + EB.qs({ q: l.q, languageId: l.languageId, categoryId: l.categoryId, sort: l.sort, page: l.page, size: l.size })).then(function (page) {
      if (page.totalPages > 0 && l.page >= page.totalPages) { l.page = page.totalPages - 1; loadErrors(); return; }
      $('errors-body').innerHTML = page.content.length ? page.content.map(function (e) {
        return '<tr><td class="row-title"><a class="text-decoration-none" href="/error-details.html?id=' + encodeURIComponent(e.id) + '" target="_blank" rel="noopener">' + EB.esc(e.title) + '</a></td>' +
          '<td>' + EB.langBadge(e.languageName, e.languageColor) + '</td><td>' + EB.esc(e.categoryName) + '</td>' +
          '<td class="text-end">' + EB.formatNumber(e.viewCount) + '</td><td>' + EB.formatDate(e.createdAt) + '</td>' +
          '<td class="text-end text-nowrap"><button class="btn btn-sm btn-outline-primary me-1" type="button" data-edit="' + e.id + '" title="Edit"><i class="bi bi-pencil"></i></button>' +
          '<button class="btn btn-sm btn-outline-danger" type="button" data-delete="' + e.id + '" data-title="' + EB.esc(e.title) + '" title="Delete"><i class="bi bi-trash"></i></button></td></tr>';
      }).join('') : emptyRow(6, 'No errors match your filters.');
      $('errors-info').textContent = page.totalElements + ' error' + (page.totalElements === 1 ? '' : 's') + ' found';
      EB.renderPagination($('errors-pagination'), page, function (p) { l.page = p; loadErrors(); });
    }).catch(function (err) {
      $('errors-body').innerHTML = emptyRow(6, err.message);
      fail(err);
    });
  }

  $('errors-body').addEventListener('click', function (ev) {
    var edit = ev.target.closest('[data-edit]');
    var del = ev.target.closest('[data-delete]');
    if (edit) { openErrorForm(edit.getAttribute('data-edit')); }
    if (del) {
      var id = del.getAttribute('data-delete');
      confirmDelete('Delete the error "' + del.getAttribute('data-title') + '"? This cannot be undone.', function () {
        return EB.del('/api/errors/' + encodeURIComponent(id)).then(function () {
          EB.toast('Error deleted');
          loadErrors();
        });
      });
    }
  });

  var applyFilters = EB.debounce(function () { state.list.page = 0; loadErrors(); }, 300);
  $('ea-q').addEventListener('input', function () { state.list.q = this.value.trim(); applyFilters(); });
  $('err-filter').addEventListener('submit', function (ev) { ev.preventDefault(); });
  $('ea-language').addEventListener('change', function () { state.list.languageId = this.value; state.list.page = 0; loadErrors(); });
  $('ea-category').addEventListener('change', function () { state.list.categoryId = this.value; state.list.page = 0; loadErrors(); });
  $('ea-sort').addEventListener('change', function () { state.list.sort = this.value; state.list.page = 0; loadErrors(); });
  $('ea-clear').addEventListener('click', function () {
    state.list.q = ''; state.list.languageId = ''; state.list.categoryId = ''; state.list.sort = 'newest'; state.list.page = 0;
    $('ea-q').value = ''; $('ea-language').value = ''; $('ea-category').value = ''; $('ea-sort').value = 'newest';
    loadErrors();
  });

  /* ---------- error form ---------- */
  var errorForm = $('error-form');

  function renderRelatedChips() {
    $('ef-related-chips').innerHTML = state.related.map(function (r) {
      return '<span class="chip">' + EB.esc(r.title) + '<button type="button" data-remove="' + r.id + '" aria-label="Remove">&times;</button></span>';
    }).join('');
  }

  function openErrorForm(id) {
    clearFieldErrors(errorForm);
    errorForm.reset();
    state.related = [];
    $('ef-related-results').classList.add('d-none');
    EB.fillSelect($('ef-language'), state.languages, 'Choose a language...', '');
    EB.fillSelect($('ef-category'), state.categories, 'Choose a category...', '');
    errorForm.elements['errorId'].value = '';
    if (!id) {
      $('error-modal-title').textContent = 'Add error';
      renderRelatedChips();
      modal('error-modal').show();
      return;
    }
    $('error-modal-title').textContent = 'Edit error';
    EB.get('/api/errors/' + encodeURIComponent(id) + '?track=false').then(function (e) {
      errorForm.elements['errorId'].value = e.id;
      errorForm.elements['title'].value = e.title;
      errorForm.elements['languageId'].value = e.languageId;
      errorForm.elements['categoryId'].value = e.categoryId;
      errorForm.elements['errorMessage'].value = e.errorMessage;
      errorForm.elements['keywords'].value = e.keywords || '';
      errorForm.elements['description'].value = e.description;
      errorForm.elements['commonCauses'].value = e.commonCauses || '';
      errorForm.elements['solutionSteps'].value = e.solutionSteps;
      errorForm.elements['explanation'].value = e.explanation;
      errorForm.elements['correctedCode'].value = e.correctedCode || '';
      state.related = (e.relatedErrors || []).map(function (r) { return { id: r.id, title: r.title }; });
      renderRelatedChips();
      modal('error-modal').show();
    }).catch(fail);
  }

  $('btn-add-error').addEventListener('click', function () { openErrorForm(null); });

  $('ef-related-chips').addEventListener('click', function (ev) {
    var b = ev.target.closest('[data-remove]');
    if (!b) { return; }
    var id = Number(b.getAttribute('data-remove'));
    state.related = state.related.filter(function (r) { return r.id !== id; });
    renderRelatedChips();
  });

  var searchRelated = EB.debounce(function () {
    var q = $('ef-related-search').value.trim();
    var box = $('ef-related-results');
    if (q.length < 2) { box.classList.add('d-none'); return; }
    EB.get('/api/errors/search' + EB.qs({ q: q, size: 8 })).then(function (page) {
      var self = Number(errorForm.elements['errorId'].value) || 0;
      var chosen = state.related.map(function (r) { return r.id; });
      var items = page.content.filter(function (e) { return e.id !== self && chosen.indexOf(e.id) < 0; });
      box.innerHTML = items.length ? items.map(function (e) {
        return '<button type="button" data-add="' + e.id + '" data-title="' + EB.esc(e.title) + '">' + EB.esc(e.title) + ' <span class="text-muted small">(' + EB.esc(e.languageName) + ')</span></button>';
      }).join('') : '<div class="p-2 text-muted small">No matching errors to link.</div>';
      box.classList.remove('d-none');
    }).catch(fail);
  }, 250);
  $('ef-related-search').addEventListener('input', searchRelated);
  $('ef-related-search').addEventListener('keydown', function (ev) { if (ev.key === 'Enter') { ev.preventDefault(); } });
  $('ef-related-results').addEventListener('click', function (ev) {
    var b = ev.target.closest('[data-add]');
    if (!b) { return; }
    state.related.push({ id: Number(b.getAttribute('data-add')), title: b.getAttribute('data-title') });
    renderRelatedChips();
    $('ef-related-search').value = '';
    $('ef-related-results').classList.add('d-none');
  });

  errorForm.addEventListener('submit', function (ev) {
    ev.preventDefault();
    clearFieldErrors(errorForm);
    var f = errorForm.elements;
    var payload = {
      title: f['title'].value,
      errorMessage: f['errorMessage'].value,
      keywords: f['keywords'].value,
      description: f['description'].value,
      commonCauses: f['commonCauses'].value,
      explanation: f['explanation'].value,
      solutionSteps: f['solutionSteps'].value,
      correctedCode: f['correctedCode'].value,
      languageId: f['languageId'].value ? Number(f['languageId'].value) : null,
      categoryId: f['categoryId'].value ? Number(f['categoryId'].value) : null,
      relatedErrorIds: state.related.map(function (r) { return r.id; })
    };
    var id = f['errorId'].value;
    var btn = $('error-save');
    setBusy(btn, true, 'Saving...');
    var call = id ? EB.put('/api/errors/' + encodeURIComponent(id), payload) : EB.post('/api/errors', payload);
    call.then(function () {
      setBusy(btn, false);
      modal('error-modal').hide();
      EB.toast(id ? 'Error updated' : 'Error added');
      refreshAfterChange();
    }).catch(function (err) {
      setBusy(btn, false);
      if (err.status === 400 && err.fieldErrors) { showFieldErrors(errorForm, err.fieldErrors); EB.toast(err.message, 'error'); }
      else { fail(err); }
    });
  });

  /* ---------- categories ---------- */
  var categoryForm = $('category-form');
  $('cf-icon').innerHTML = ICONS.map(function (i) { return '<option value="' + i + '">' + i.replace('bi-', '') + '</option>'; }).join('');
  $('cf-icon').addEventListener('change', function () { $('cf-icon-preview').className = 'bi ' + this.value; });

  function renderCategories() {
    var body = $('categories-body');
    body.innerHTML = state.categories.length ? state.categories.map(function (c) {
      return '<tr><td><span class="icon-preview"><i class="bi ' + EB.esc(c.icon) + '"></i></span></td><td class="fw-semibold">' + EB.esc(c.name) + '</td>' +
        '<td class="text-muted">' + EB.esc(c.description || '') + '</td><td class="text-end">' + EB.formatNumber(c.errorCount) + '</td>' +
        '<td class="text-end text-nowrap"><button class="btn btn-sm btn-outline-primary me-1" type="button" data-edit="' + c.id + '" title="Edit"><i class="bi bi-pencil"></i></button>' +
        '<button class="btn btn-sm btn-outline-danger" type="button" data-delete="' + c.id + '" data-name="' + EB.esc(c.name) + '" title="Delete"><i class="bi bi-trash"></i></button></td></tr>';
    }).join('') : emptyRow(5, 'No categories yet. Add the first one.');
  }

  function openCategoryForm(category) {
    clearFieldErrors(categoryForm);
    categoryForm.reset();
    $('category-modal-title').textContent = category ? 'Edit category' : 'Add category';
    categoryForm.elements['categoryId'].value = category ? category.id : '';
    categoryForm.elements['name'].value = category ? category.name : '';
    categoryForm.elements['description'].value = category ? (category.description || '') : '';
    var icon = category ? category.icon : 'bi-bug';
    categoryForm.elements['icon'].value = icon;
    $('cf-icon-preview').className = 'bi ' + icon;
    modal('category-modal').show();
  }

  $('btn-add-category').addEventListener('click', function () { openCategoryForm(null); });
  $('categories-body').addEventListener('click', function (ev) {
    var edit = ev.target.closest('[data-edit]');
    var del = ev.target.closest('[data-delete]');
    if (edit) {
      var c = state.categories.filter(function (x) { return String(x.id) === edit.getAttribute('data-edit'); })[0];
      if (c) { openCategoryForm(c); }
    }
    if (del) {
      var id = del.getAttribute('data-delete');
      confirmDelete('Delete the category "' + del.getAttribute('data-name') + '"? Categories that still contain errors cannot be deleted.', function () {
        return EB.del('/api/categories/' + encodeURIComponent(id)).then(function () { EB.toast('Category deleted'); refreshAfterChange(); });
      });
    }
  });

  categoryForm.addEventListener('submit', function (ev) {
    ev.preventDefault();
    clearFieldErrors(categoryForm);
    var f = categoryForm.elements;
    var payload = { name: f['name'].value, description: f['description'].value, icon: f['icon'].value };
    var id = f['categoryId'].value;
    var btn = $('category-save');
    setBusy(btn, true, 'Saving...');
    (id ? EB.put('/api/categories/' + encodeURIComponent(id), payload) : EB.post('/api/categories', payload)).then(function () {
      setBusy(btn, false);
      modal('category-modal').hide();
      EB.toast(id ? 'Category updated' : 'Category added');
      refreshAfterChange();
    }).catch(function (err) {
      setBusy(btn, false);
      if (err.fieldErrors) { showFieldErrors(categoryForm, err.fieldErrors); }
      fail(err);
    });
  });

  /* ---------- languages ---------- */
  var languageForm = $('language-form');
  $('lf-alias').innerHTML = ALIASES.map(function (a) { return '<option value="' + a + '">' + a + '</option>'; }).join('');

  function renderLanguages() {
    var body = $('languages-body');
    body.innerHTML = state.languages.length ? state.languages.map(function (l) {
      return '<tr><td class="fw-semibold"><span class="color-dot" style="background:' + EB.esc(l.color) + '"></span>' + EB.esc(l.name) + '</td>' +
        '<td class="text-muted">' + EB.esc(l.description || '') + '</td><td><code>' + EB.esc(l.highlightAlias || 'plaintext') + '</code></td>' +
        '<td class="text-end">' + EB.formatNumber(l.errorCount) + '</td>' +
        '<td class="text-end text-nowrap"><button class="btn btn-sm btn-outline-primary me-1" type="button" data-edit="' + l.id + '" title="Edit"><i class="bi bi-pencil"></i></button>' +
        '<button class="btn btn-sm btn-outline-danger" type="button" data-delete="' + l.id + '" data-name="' + EB.esc(l.name) + '" title="Delete"><i class="bi bi-trash"></i></button></td></tr>';
    }).join('') : emptyRow(5, 'No languages yet. Add the first one.');
  }

  function openLanguageForm(language) {
    clearFieldErrors(languageForm);
    languageForm.reset();
    $('language-modal-title').textContent = language ? 'Edit language' : 'Add language';
    languageForm.elements['languageRecordId'].value = language ? language.id : '';
    languageForm.elements['name'].value = language ? language.name : '';
    languageForm.elements['description'].value = language ? (language.description || '') : '';
    languageForm.elements['color'].value = language ? language.color : '#6c757d';
    languageForm.elements['highlightAlias'].value = language && language.highlightAlias && ALIASES.indexOf(language.highlightAlias) >= 0 ? language.highlightAlias : 'plaintext';
    modal('language-modal').show();
  }

  $('btn-add-language').addEventListener('click', function () { openLanguageForm(null); });
  $('languages-body').addEventListener('click', function (ev) {
    var edit = ev.target.closest('[data-edit]');
    var del = ev.target.closest('[data-delete]');
    if (edit) {
      var l = state.languages.filter(function (x) { return String(x.id) === edit.getAttribute('data-edit'); })[0];
      if (l) { openLanguageForm(l); }
    }
    if (del) {
      var id = del.getAttribute('data-delete');
      confirmDelete('Delete the language "' + del.getAttribute('data-name') + '"? Languages that still have errors cannot be deleted.', function () {
        return EB.del('/api/languages/' + encodeURIComponent(id)).then(function () { EB.toast('Language deleted'); refreshAfterChange(); });
      });
    }
  });

  languageForm.addEventListener('submit', function (ev) {
    ev.preventDefault();
    clearFieldErrors(languageForm);
    var f = languageForm.elements;
    var alias = f['highlightAlias'].value;
    var payload = { name: f['name'].value, description: f['description'].value, color: f['color'].value, highlightAlias: alias === 'plaintext' ? '' : alias };
    var id = f['languageRecordId'].value;
    var btn = $('language-save');
    setBusy(btn, true, 'Saving...');
    (id ? EB.put('/api/languages/' + encodeURIComponent(id), payload) : EB.post('/api/languages', payload)).then(function () {
      setBusy(btn, false);
      modal('language-modal').hide();
      EB.toast(id ? 'Language updated' : 'Language added');
      refreshAfterChange();
    }).catch(function (err) {
      setBusy(btn, false);
      if (err.fieldErrors) { showFieldErrors(languageForm, err.fieldErrors); }
      fail(err);
    });
  });

  /* ---------- delete confirmation ---------- */
  $('confirm-ok').addEventListener('click', function () {
    var action = state.confirmAction;
    state.confirmAction = null;
    if (!action) { return; }
    var btn = $('confirm-ok');
    setBusy(btn, true, 'Deleting...');
    action().then(function () {
      setBusy(btn, false);
      modal('confirm-modal').hide();
    }).catch(function (err) {
      setBusy(btn, false);
      modal('confirm-modal').hide();
      fail(err);
    });
  });

  /* ---------- account ---------- */
  var passwordForm = $('password-form');
  $('btn-account').addEventListener('click', function () {
    clearFieldErrors(passwordForm);
    passwordForm.reset();
    modal('password-modal').show();
  });
  passwordForm.addEventListener('submit', function (ev) {
    ev.preventDefault();
    clearFieldErrors(passwordForm);
    var f = passwordForm.elements;
    if (f['newPassword'].value !== f['confirmPassword'].value) {
      showFieldErrors(passwordForm, { confirmPassword: 'The two new passwords are not the same.' });
      return;
    }
    var btn = $('password-save');
    setBusy(btn, true, 'Saving...');
    EB.post('/api/auth/change-password', { currentPassword: f['currentPassword'].value, newPassword: f['newPassword'].value }).then(function () {
      setBusy(btn, false);
      modal('password-modal').hide();
      EB.toast('Password changed');
    }).catch(function (err) {
      setBusy(btn, false);
      if (err.fieldErrors) { showFieldErrors(passwordForm, err.fieldErrors); }
      fail(err);
    });
  });

  $('btn-logout').addEventListener('click', function () {
    EB.post('/api/auth/logout').then(function () { window.location.replace('/login.html'); }).catch(fail);
  });

  /* ---------- layout ---------- */
  $('sidebar-toggle').addEventListener('click', function () { document.body.classList.toggle('sidebar-open'); });
  $('sidebar-backdrop').addEventListener('click', function () { document.body.classList.remove('sidebar-open'); });
  document.querySelectorAll('.sidebar [data-view]').forEach(function (b) {
    b.addEventListener('click', function () { showView(b.getAttribute('data-view')); });
  });
  window.addEventListener('hashchange', function () {
    var name = window.location.hash.replace('#', '');
    if (TITLES[name] && name !== state.view) { showView(name); }
  });
  EB.bindThemeButtons();

  /* ---------- start ---------- */
  EB.get('/api/auth/me').then(function (me) {
    if (!me || !me.authenticated) { window.location.replace('/login.html'); return null; }
    $('who-name').textContent = me.username;
    return loadRefs().then(function () {
      var start = window.location.hash.replace('#', '');
      showView(TITLES[start] ? start : 'dashboard');
    });
  }).catch(fail);
})();

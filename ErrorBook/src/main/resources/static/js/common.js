/* ErrorBook shared helpers: API client, navbar/footer, toasts, formatting. Exposed as window.EB */
(function (global) {
  'use strict';

  var EB = {};

  /* ---------- small utilities ---------- */
  EB.esc = function (value) {
    return String(value == null ? '' : value).replace(/[&<>"']/g, function (c) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
    });
  };

  EB.qs = function (params) {
    var parts = [];
    Object.keys(params).forEach(function (k) {
      var v = params[k];
      if (v !== undefined && v !== null && String(v) !== '') {
        parts.push(encodeURIComponent(k) + '=' + encodeURIComponent(v));
      }
    });
    return parts.length ? '?' + parts.join('&') : '';
  };

  EB.debounce = function (fn, wait) {
    var timer;
    return function () {
      var args = arguments, self = this;
      clearTimeout(timer);
      timer = setTimeout(function () { fn.apply(self, args); }, wait);
    };
  };

  EB.formatDate = function (value) {
    if (!value) { return ''; }
    var d = new Date(String(value).replace(' ', 'T'));
    if (isNaN(d.getTime())) { return EB.esc(value); }
    return d.toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' });
  };

  EB.formatNumber = function (n) {
    return Number(n || 0).toLocaleString();
  };

  EB.textOn = function (hex) {
    var m = /^#?([0-9a-f]{6})$/i.exec(hex || '');
    if (!m) { return '#ffffff'; }
    var n = parseInt(m[1], 16);
    var luminance = 0.299 * (n >> 16 & 255) + 0.587 * (n >> 8 & 255) + 0.114 * (n & 255);
    return luminance > 165 ? '#111827' : '#ffffff';
  };

  EB.langBadge = function (name, color) {
    var bg = /^#[0-9a-f]{6}$/i.test(color || '') ? color : '#6c757d';
    return '<span class="lang-badge" style="background:' + bg + ';color:' + EB.textOn(bg) + '">' + EB.esc(name) + '</span>';
  };

  EB.splitLines = function (text) {
    return String(text || '').split(/\r?\n/).map(function (l) {
      return l.trim().replace(/^(?:[-*\u2022]|\d+[.)])\s+/, '');
    }).filter(Boolean);
  };

  EB.countUp = function (el, target) {
    var end = Number(target) || 0;
    if (global.matchMedia && global.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      el.textContent = EB.formatNumber(end);
      return;
    }
    var start = performance.now(), duration = 800;
    function tick(now) {
      var p = Math.min((now - start) / duration, 1);
      el.textContent = EB.formatNumber(Math.round(end * (1 - Math.pow(1 - p, 3))));
      if (p < 1) { requestAnimationFrame(tick); }
    }
    requestAnimationFrame(tick);
  };

  /* ---------- API client ---------- */
  function ApiError(status, message, fieldErrors) {
    this.name = 'ApiError';
    this.status = status;
    this.message = message;
    this.fieldErrors = fieldErrors || null;
  }
  ApiError.prototype = Object.create(Error.prototype);
  ApiError.prototype.constructor = ApiError;
  EB.ApiError = ApiError;

  function csrfToken() {
    var m = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
    return m ? decodeURIComponent(m[1]) : '';
  }

  function request(method, url, body, allowRetry) {
    var headers = { 'Accept': 'application/json' };
    var options = { method: method, headers: headers, credentials: 'same-origin' };
    if (body !== undefined) {
      headers['Content-Type'] = 'application/json';
      options.body = JSON.stringify(body);
    }
    if (method !== 'GET') {
      var token = csrfToken();
      if (token) { headers['X-XSRF-TOKEN'] = token; }
    }
    return fetch(url, options).then(function (res) {
      if (res.status === 403 && method !== 'GET' && allowRetry && !csrfToken()) {
        // security cookie missing: ask the server for a new one, then try once more
        return fetch('/api/auth/me', { credentials: 'same-origin' }).then(function () {
          return request(method, url, body, false);
        });
      }
      return res.text().then(function (text) {
        var data = null;
        if (text) { try { data = JSON.parse(text); } catch (e) { data = null; } }
        if (!res.ok) {
          throw new ApiError(res.status, (data && data.message) || res.statusText || 'Request failed', data && data.fieldErrors);
        }
        return data;
      });
    }, function () {
      throw new ApiError(0, 'Cannot reach the ErrorBook server. Is it still running?');
    });
  }

  EB.get = function (url) { return request('GET', url, undefined, true); };
  EB.post = function (url, body) { return request('POST', url, body === undefined ? {} : body, true); };
  EB.put = function (url, body) { return request('PUT', url, body, true); };
  EB.del = function (url) { return request('DELETE', url, undefined, true); };

  /* ---------- toasts ---------- */
  EB.toast = function (message, type) {
    var kind = type === 'error' ? 'danger' : (type === 'info' ? 'primary' : 'success');
    var icon = type === 'error' ? 'bi-x-octagon-fill' : (type === 'info' ? 'bi-info-circle-fill' : 'bi-check-circle-fill');
    var holder = document.getElementById('toast-holder');
    if (!holder) {
      holder = document.createElement('div');
      holder.id = 'toast-holder';
      holder.className = 'toast-container position-fixed top-0 end-0 p-3';
      holder.style.zIndex = '2000';
      document.body.appendChild(holder);
    }
    var el = document.createElement('div');
    el.className = 'toast align-items-center text-bg-' + kind + ' border-0';
    el.setAttribute('role', 'alert');
    el.innerHTML = '<div class="d-flex"><div class="toast-body"><i class="bi ' + icon + ' me-2"></i>' + EB.esc(message) +
      '</div><button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast" aria-label="Close"></button></div>';
    holder.appendChild(el);
    var t = new bootstrap.Toast(el, { delay: type === 'error' ? 6000 : 3500 });
    el.addEventListener('hidden.bs.toast', function () { el.remove(); });
    t.show();
  };

  /* ---------- theme ---------- */
  function currentTheme() { return document.documentElement.getAttribute('data-bs-theme') === 'dark' ? 'dark' : 'light'; }

  EB.toggleTheme = function () {
    var next = currentTheme() === 'dark' ? 'light' : 'dark';
    document.documentElement.setAttribute('data-bs-theme', next);
    try { localStorage.setItem('eb-theme', next); } catch (e) { /* ignore */ }
    document.querySelectorAll('[data-theme-toggle] i').forEach(function (i) {
      i.className = 'bi ' + (next === 'dark' ? 'bi-sun' : 'bi-moon-stars');
    });
  };

  EB.bindThemeButtons = function () {
    document.querySelectorAll('[data-theme-toggle]').forEach(function (btn) {
      btn.innerHTML = '<i class="bi ' + (currentTheme() === 'dark' ? 'bi-sun' : 'bi-moon-stars') + '"></i>';
      btn.addEventListener('click', EB.toggleTheme);
    });
  };

  /* ---------- navbar & footer ---------- */
  EB.renderNav = function (active) {
    var host = document.getElementById('site-nav');
    if (!host) { return; }
    function link(key, href, icon, label) {
      return '<li class="nav-item"><a class="nav-link' + (active === key ? ' active' : '') + '" href="' + href + '"><i class="bi ' + icon + ' me-1"></i>' + label + '</a></li>';
    }
    host.innerHTML =
      '<nav class="navbar navbar-expand-lg eb-navbar sticky-top"><div class="container">' +
      '<a class="navbar-brand d-flex align-items-center gap-2" href="/"><img src="/images/logo.svg" width="34" height="34" alt="ErrorBook logo"><span class="brand-text">Error<span>Book</span></span></a>' +
      '<button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#nav-menu" aria-controls="nav-menu" aria-expanded="false" aria-label="Toggle navigation"><span class="navbar-toggler-icon"></span></button>' +
      '<div class="collapse navbar-collapse" id="nav-menu"><ul class="navbar-nav ms-auto align-items-lg-center gap-lg-1">' +
      link('home', '/', 'bi-house', 'Home') +
      link('explore', '/errors.html', 'bi-search', 'Explore Errors') +
      '<li class="nav-item" id="nav-admin-item"><a class="nav-link' + (active === 'login' ? ' active' : '') + '" href="/login.html"><i class="bi bi-shield-lock me-1"></i>Admin Login</a></li>' +
      '<li class="nav-item ms-lg-2"><button class="btn btn-icon" type="button" data-theme-toggle aria-label="Switch light or dark theme"></button></li>' +
      '</ul></div></div></nav>';
    EB.bindThemeButtons();
    EB.get('/api/auth/me').then(function (me) {
      var item = document.getElementById('nav-admin-item');
      if (me && me.authenticated && item) {
        item.innerHTML = '<a class="nav-link" href="/admin.html"><i class="bi bi-speedometer2 me-1"></i>Admin Dashboard</a>';
      }
    }).catch(function () { /* navbar still works without it */ });
  };

  EB.renderFooter = function () {
    var host = document.getElementById('site-footer');
    if (!host) { return; }
    host.className = 'eb-footer';
    host.innerHTML =
      '<div class="container py-4 d-flex flex-column flex-md-row justify-content-between align-items-center gap-2">' +
      '<div class="d-flex align-items-center gap-2"><img src="/images/logo.svg" width="24" height="24" alt=""><strong>ErrorBook</strong>' +
      '<span class="text-muted">- Programming Error Knowledge Base</span></div>' +
      '<div class="text-muted small">Built with Spring Boot and SQLite &middot; &copy; ' + new Date().getFullYear() + '</div></div>';
  };

  /* ---------- shared UI pieces ---------- */
  EB.errorCard = function (e) {
    return '<div class="col-md-6 col-xl-4"><a class="eb-card error-card h-100" href="/error-details.html?id=' + encodeURIComponent(e.id) + '">' +
      '<div class="d-flex justify-content-between align-items-start gap-2 mb-2">' + EB.langBadge(e.languageName, e.languageColor) +
      '<span class="cat-pill"><i class="bi bi-tag me-1"></i>' + EB.esc(e.categoryName) + '</span></div>' +
      '<h3 class="error-card-title">' + EB.esc(e.title) + '</h3>' +
      '<pre class="msg-preview">' + EB.esc(e.errorMessage) + '</pre>' +
      '<p class="error-card-excerpt">' + EB.esc(e.excerpt) + '</p>' +
      '<div class="error-card-meta"><span><i class="bi bi-calendar3 me-1"></i>' + EB.formatDate(e.createdAt) + '</span>' +
      '<span><i class="bi bi-eye me-1"></i>' + EB.formatNumber(e.viewCount) + '</span></div></a></div>';
  };

  EB.skeletonCards = function (n) {
    var html = '';
    for (var i = 0; i < n; i++) {
      html += '<div class="col-md-6 col-xl-4"><div class="eb-card skeleton-card"><div class="sk sk-sm"></div><div class="sk sk-lg"></div><div class="sk sk-md"></div><div class="sk sk-md"></div></div></div>';
    }
    return html;
  };

  EB.emptyState = function (icon, title, text, actionHtml) {
    return '<div class="empty-state"><i class="bi ' + icon + '"></i><h4>' + EB.esc(title) + '</h4><p>' + EB.esc(text) + '</p>' + (actionHtml || '') + '</div>';
  };

  EB.errorState = function (message) {
    return '<div class="empty-state error"><i class="bi bi-exclamation-triangle"></i><h4>Something went wrong</h4><p>' + EB.esc(message) +
      '</p><button type="button" class="btn btn-outline-primary btn-sm" data-retry>Try again</button></div>';
  };

  EB.renderPagination = function (container, pageInfo, onChange) {
    var total = pageInfo.totalPages, current = pageInfo.page;
    if (!total || total <= 1) { container.innerHTML = ''; return; }
    var pages = [], i;
    for (i = 0; i < total; i++) {
      if (i === 0 || i === total - 1 || Math.abs(i - current) <= 1) { pages.push(i); }
      else if (pages[pages.length - 1] !== '...') { pages.push('...'); }
    }
    var html = '<nav aria-label="Pagination"><ul class="pagination justify-content-center mb-0">';
    html += '<li class="page-item' + (current === 0 ? ' disabled' : '') + '"><button class="page-link" type="button" data-page="' + (current - 1) + '" aria-label="Previous"><i class="bi bi-chevron-left"></i></button></li>';
    pages.forEach(function (p) {
      if (p === '...') { html += '<li class="page-item disabled"><span class="page-link">&hellip;</span></li>'; }
      else { html += '<li class="page-item' + (p === current ? ' active' : '') + '"><button class="page-link" type="button" data-page="' + p + '">' + (p + 1) + '</button></li>'; }
    });
    html += '<li class="page-item' + (current >= total - 1 ? ' disabled' : '') + '"><button class="page-link" type="button" data-page="' + (current + 1) + '" aria-label="Next"><i class="bi bi-chevron-right"></i></button></li>';
    html += '</ul></nav>';
    container.innerHTML = html;
    container.querySelectorAll('button[data-page]').forEach(function (btn) {
      btn.addEventListener('click', function () { onChange(parseInt(btn.getAttribute('data-page'), 10)); });
    });
  };

  EB.fillSelect = function (select, items, placeholder, selected) {
    var html = '<option value="">' + EB.esc(placeholder) + '</option>';
    items.forEach(function (it) {
      html += '<option value="' + EB.esc(it.id) + '"' + (String(selected) === String(it.id) ? ' selected' : '') + '>' + EB.esc(it.name) + '</option>';
    });
    select.innerHTML = html;
  };

  EB.copyText = function (text, button) {
    function done() {
      EB.toast('Copied to clipboard', 'info');
      if (button) {
        var old = button.innerHTML;
        button.innerHTML = '<i class="bi bi-check2"></i> Copied';
        setTimeout(function () { button.innerHTML = old; }, 1500);
      }
    }
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(done, function () { EB.toast('Copy failed - select the text and press Ctrl+C', 'error'); });
    } else {
      var ta = document.createElement('textarea');
      ta.value = text;
      document.body.appendChild(ta);
      ta.select();
      try { document.execCommand('copy'); done(); } catch (e) { EB.toast('Copy failed - select the text and press Ctrl+C', 'error'); }
      ta.remove();
    }
  };

  global.EB = EB;
})(window);

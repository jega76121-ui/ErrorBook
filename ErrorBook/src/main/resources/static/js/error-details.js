(function () {
  'use strict';
  EB.renderNav('explore');
  EB.renderFooter();

  var root = document.getElementById('detail-root');
  var id = new URLSearchParams(window.location.search).get('id');

  function notFound(message) {
    root.innerHTML = '<div class="py-5">' + EB.emptyState('bi-exclamation-triangle', 'Error not found', message,
      '<a class="btn btn-primary btn-sm" href="/errors.html"><i class="bi bi-arrow-left me-1"></i>Back to all errors</a>') + '</div>';
  }

  function render(e) {
    document.title = e.title + ' - ErrorBook';
    var causes = EB.splitLines(e.commonCauses);
    var steps = EB.splitLines(e.solutionSteps);
    var html = '';
    html += '<div class="detail-header fade-up"><nav aria-label="breadcrumb"><ol class="breadcrumb mb-2"><li class="breadcrumb-item"><a href="/">Home</a></li>' +
      '<li class="breadcrumb-item"><a href="/errors.html">Errors</a></li><li class="breadcrumb-item"><a href="/errors.html?languageId=' + encodeURIComponent(e.languageId) + '">' + EB.esc(e.languageName) + '</a></li></ol></nav>' +
      '<div class="d-flex flex-wrap gap-2 align-items-center mb-2">' + EB.langBadge(e.languageName, e.languageColor) +
      '<a class="cat-pill text-decoration-none" href="/errors.html?categoryId=' + encodeURIComponent(e.categoryId) + '"><i class="bi bi-tag me-1"></i>' + EB.esc(e.categoryName) + '</a></div>' +
      '<h1>' + EB.esc(e.title) + '</h1>' +
      '<div class="meta-row mt-2"><span><i class="bi bi-calendar3 me-1"></i>Added ' + EB.formatDate(e.createdAt) + '</span>' +
      '<span><i class="bi bi-eye me-1"></i>' + EB.formatNumber(e.viewCount) + ' views</span>' +
      (e.keywords ? '<span><i class="bi bi-tags me-1"></i>' + EB.esc(e.keywords) + '</span>' : '') + '</div></div>';

    html += '<div class="row g-4"><div class="col-lg-8">';
    html += '<div class="detail-panel"><h2><i class="bi bi-terminal"></i>Error message</h2><div class="terminal"><div class="terminal-bar"><span class="dots"><span></span><span></span><span></span></span><span class="spacer"></span>' +
      '<button type="button" id="copy-message"><i class="bi bi-clipboard"></i> Copy</button></div><pre class="msg" id="msg-text"></pre></div></div>';
    html += '<div class="detail-panel"><h2><i class="bi bi-info-circle"></i>Description</h2><p class="prewrap" id="desc-text"></p></div>';
    if (causes.length) {
      html += '<div class="detail-panel"><h2><i class="bi bi-exclamation-triangle"></i>Common causes</h2><ul class="cause-list">' +
        causes.map(function (c) { return '<li>' + EB.esc(c) + '</li>'; }).join('') + '</ul></div>';
    }
    html += '<div class="detail-panel"><h2><i class="bi bi-lightbulb"></i>Explanation</h2><p class="prewrap" id="expl-text"></p></div>';
    html += '<div class="detail-panel"><h2><i class="bi bi-list-check"></i>Solution steps</h2><ol class="steps">' +
      steps.map(function (s) { return '<li>' + EB.esc(s) + '</li>'; }).join('') + '</ol></div>';
    if (e.correctedCode) {
      html += '<div class="detail-panel"><h2><i class="bi bi-code-slash"></i>Corrected code example</h2><div class="terminal"><div class="terminal-bar"><span class="dots"><span></span><span></span><span></span></span>' +
        '<span class="ms-2">' + EB.esc(e.languageName) + '</span><span class="spacer"></span><button type="button" id="copy-code"><i class="bi bi-clipboard"></i> Copy</button></div>' +
        '<pre><code id="code-block"></code></pre></div></div>';
    }
    html += '</div><div class="col-lg-4">';
    html += '<div class="detail-panel"><h2><i class="bi bi-link-45deg"></i>Related errors</h2>';
    if (e.relatedErrors && e.relatedErrors.length) {
      html += e.relatedErrors.map(function (r) {
        return '<a class="related-link" href="/error-details.html?id=' + encodeURIComponent(r.id) + '">' + EB.langBadge(r.languageName, r.languageColor) + '<span>' + EB.esc(r.title) + '</span></a>';
      }).join('');
    } else {
      html += '<p class="text-muted mb-0">No related errors have been linked yet.</p>';
    }
    html += '</div><div class="detail-panel"><h2><i class="bi bi-clock-history"></i>Details</h2><div class="small text-muted">Added: ' + EB.formatDate(e.createdAt) +
      '<br>Last updated: ' + EB.formatDate(e.updatedAt) + '<br>Language: ' + EB.esc(e.languageName) + '<br>Category: ' + EB.esc(e.categoryName) + '</div></div>';
    html += '</div></div>';
    root.innerHTML = html;

    // user-written text is inserted with textContent so it can never run as HTML
    document.getElementById('msg-text').textContent = e.errorMessage;
    document.getElementById('desc-text').textContent = e.description;
    document.getElementById('expl-text').textContent = e.explanation;
    document.getElementById('copy-message').addEventListener('click', function () { EB.copyText(e.errorMessage, this); });
    if (e.correctedCode) {
      var code = document.getElementById('code-block');
      code.textContent = e.correctedCode;
      var alias = e.highlightAlias || 'plaintext';
      if (window.hljs) {
        if (window.hljs.getLanguage(alias)) { code.className = 'language-' + alias; }
        else { code.className = 'language-plaintext'; }
        try { window.hljs.highlightElement(code); } catch (err) { /* show plain code */ }
      }
      document.getElementById('copy-code').addEventListener('click', function () { EB.copyText(e.correctedCode, this); });
    }
  }

  if (!id || !/^\d+$/.test(id)) {
    notFound('No error id was given in the address.');
    return;
  }
  EB.get('/api/errors/' + encodeURIComponent(id)).then(render).catch(function (err) {
    if (err.status === 404) { notFound('This error does not exist (it may have been deleted).'); }
    else {
      root.innerHTML = '<div class="py-5">' + EB.errorState(err.message) + '</div>';
      var r = root.querySelector('[data-retry]');
      if (r) { r.addEventListener('click', function () { window.location.reload(); }); }
    }
  });
})();

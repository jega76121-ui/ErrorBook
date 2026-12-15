/* Runs in <head> before the page paints, so there is no flash of the wrong theme. */
(function () {
  'use strict';
  var theme = 'light';
  try {
    var saved = localStorage.getItem('eb-theme');
    if (saved === 'dark' || saved === 'light') {
      theme = saved;
    } else if (window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches) {
      theme = 'dark';
    }
  } catch (e) { /* storage blocked: use default */ }
  document.documentElement.setAttribute('data-bs-theme', theme);
})();

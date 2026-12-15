(function () {
  'use strict';
  EB.renderNav('login');
  EB.renderFooter();

  var form = document.getElementById('login-form');
  var errorBox = document.getElementById('login-error');
  var button = document.getElementById('login-btn');
  var password = document.getElementById('password');

  function target() {
    var next = new URLSearchParams(window.location.search).get('next');
    return next && /^\/[A-Za-z0-9._\-\/]*$/.test(next) && next.indexOf('//') !== 0 ? next : '/admin.html';
  }

  function showError(message) {
    errorBox.textContent = message;
    errorBox.classList.remove('d-none');
  }

  document.getElementById('toggle-password').addEventListener('click', function () {
    var show = password.type === 'password';
    password.type = show ? 'text' : 'password';
    this.innerHTML = '<i class="bi ' + (show ? 'bi-eye-slash' : 'bi-eye') + '"></i>';
  });

  EB.get('/api/auth/me').then(function (me) {
    if (me && me.authenticated) { window.location.replace(target()); }
  }).catch(function () { /* server unreachable: the form will show the error */ });

  form.addEventListener('submit', function (ev) {
    ev.preventDefault();
    errorBox.classList.add('d-none');
    var username = document.getElementById('username').value.trim();
    if (!username || !password.value) {
      showError('Please enter your username and password.');
      return;
    }
    button.disabled = true;
    button.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Signing in...';
    EB.post('/api/auth/login', { username: username, password: password.value }).then(function () {
      window.location.assign(target());
    }).catch(function (err) {
      showError(err.message);
      button.disabled = false;
      button.innerHTML = '<i class="bi bi-box-arrow-in-right me-1"></i>Sign in';
    });
  });
})();

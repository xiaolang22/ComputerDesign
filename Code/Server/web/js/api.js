var BASE = '';

function getBase() {
  if (!BASE) {
    var path = window.location.pathname;
    var idx = path.indexOf('/jsp/');
    if (idx !== -1) {
      BASE = path.substring(0, idx);
    }
  }
  return BASE;
}

function apiGet(url) {
  return fetch(getBase() + url, {
    credentials: 'same-origin'
  }).then(function(r) { return r.json(); });
}

function apiPost(url, body) {
  return fetch(getBase() + url, {
    method: 'POST',
    credentials: 'same-origin',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }).then(function(r) { return r.json(); });
}

function apiPostForm(url) {
  return fetch(getBase() + url, {
    method: 'POST',
    credentials: 'same-origin'
  }).then(function(r) { return r.json(); });
}

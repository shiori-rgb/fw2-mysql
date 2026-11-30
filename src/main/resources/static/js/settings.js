(function () {
  const panels = document.querySelectorAll('#general, #labs, #data');
  panels.forEach(function (panel) {
    panel.classList.add('settings-panel--collapsible');
    if (panel.querySelector('.settings-panel-close')) return;
    const close = document.createElement('button');
    close.type = 'button';
    close.className = 'settings-panel-close';
    close.textContent = 'Close';
    close.addEventListener('click', function () {
      panel.classList.remove('is-visible');
      document.querySelectorAll('.settings-feature-button').forEach(function (item) { item.setAttribute('aria-expanded', 'false'); });
      history.replaceState(null, '', window.location.pathname);
    });
    panel.append(close);
  });

  document.querySelectorAll('.settings-sections a[href^="#"]').forEach(function (link) {
    const button = document.createElement('button');
    button.type = 'button';
    button.className = link.className + ' settings-feature-button';
    button.dataset.settingsTarget = link.getAttribute('href').substring(1);
    button.setAttribute('aria-expanded', 'false');
    button.setAttribute('aria-controls', button.dataset.settingsTarget);
    button.innerHTML = link.innerHTML;
    link.replaceWith(button);
  });

  function show(button) {
    const panel = document.getElementById(button.dataset.settingsTarget);
    if (!panel) return;
    panels.forEach(function (item) { item.classList.remove('is-visible'); });
    document.querySelectorAll('.settings-feature-button').forEach(function (item) { item.setAttribute('aria-expanded', 'false'); });
    panel.classList.add('is-visible');
    button.setAttribute('aria-expanded', 'true');
    history.replaceState(null, '', '#' + panel.id);
    panel.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }
  document.querySelectorAll('.settings-feature-button').forEach(function (button) {
    if (button.dataset.settingsTarget) button.setAttribute('aria-controls', button.dataset.settingsTarget);
    button.addEventListener('click', function () { show(button); });
  });
  const hashButton = document.querySelector('[data-settings-target="' + window.location.hash.substring(1) + '"]');
  if (hashButton) show(hashButton);

  const focus = document.getElementById('focusEnabled');
  const focusTimes = document.getElementById('focusTimeOptions');
  if (focus && focusTimes) {
    const update = function () { focusTimes.classList.toggle('is-enabled', focus.checked); };
    focus.addEventListener('change', update);
    update();
  }

  const exportButton = document.getElementById('exportButton');
  if (exportButton) exportButton.addEventListener('click', function () {
    window.location.href = '/settings/data/export?format=' + encodeURIComponent(document.getElementById('exportFormat').value);
  });

  function preview(inputId, url, targetId, format) {
    const input = document.getElementById(inputId);
    if (!input) return;
    input.addEventListener('change', async function () {
      if (!input.files.length) return;
      const form = new FormData();
      form.append('file', input.files[0]);
      try {
        const response = await fetch(url, { method: 'POST', body: form });
        const data = await response.json();
        if (!response.ok) throw new Error(data.message || 'Preview failed');
        document.getElementById(targetId).textContent = format(data);
      } catch (error) {
        document.getElementById(targetId).textContent = error.message;
      }
    });
  }
  preview('importFile', '/settings/data/import/preview', 'importPreview', function (data) { return 'Preview: ' + data.count + ' items'; });
  preview('restoreFile', '/settings/data/restore/preview', 'restorePreview', function (data) { return 'Backup: Todo ' + data.todos + ' / Projects ' + data.projects; });
})();

(function () {
  const panels = document.querySelectorAll('#general, #integrations, #labs, #data');
  panels.forEach((panel) => {
    panel.classList.add('settings-panel--collapsible');
    const close = document.createElement('button');
    close.type = 'button';
    close.className = 'settings-panel-close';
    close.textContent = '閉じる';
    close.addEventListener('click', () => {
      panel.classList.remove('is-visible');
      document.querySelectorAll('.settings-feature-button').forEach((button) => button.setAttribute('aria-expanded', 'false'));
      history.replaceState(null, '', window.location.pathname);
    });
    panel.append(close);
  });

  document.querySelectorAll('.settings-sections a[href^="#"]').forEach((link) => {
    const button = document.createElement('button');
    button.type = 'button';
    button.className = link.className + ' settings-feature-button';
    button.dataset.settingsTarget = link.getAttribute('href').substring(1);
    button.setAttribute('aria-expanded', 'false');
    button.innerHTML = link.innerHTML;
    link.replaceWith(button);
  });

  const showPanel = (button) => {
    const panel = document.getElementById(button.dataset.settingsTarget);
    if (!panel) return;
    panels.forEach((item) => item.classList.remove('is-visible'));
    document.querySelectorAll('.settings-feature-button').forEach((item) => item.setAttribute('aria-expanded', 'false'));
    panel.classList.add('is-visible');
    button.setAttribute('aria-expanded', 'true');
    history.replaceState(null, '', '#' + panel.id);
    panel.scrollIntoView({ behavior: 'smooth', block: 'start' });
  };
  document.querySelectorAll('.settings-feature-button').forEach((button) => button.addEventListener('click', () => showPanel(button)));

  const hash = window.location.hash.substring(1);
  const initialButton = hash ? document.querySelector('[data-settings-target="' + hash + '"]') : null;
  if (initialButton) showPanel(initialButton);

  const focusToggle = document.getElementById('focusEnabled');
  const focusOptions = document.getElementById('focusTimeOptions');
  if (focusToggle && focusOptions) {
    const updateFocusOptions = () => focusOptions.classList.toggle('is-enabled', focusToggle.checked);
    focusToggle.addEventListener('change', updateFocusOptions);
    updateFocusOptions();
  }

  const exportButton = document.getElementById('exportButton');
  if (exportButton) exportButton.addEventListener('click', () => {
    const format = document.getElementById('exportFormat').value;
    window.location.href = '/settings/data/export?format=' + encodeURIComponent(format);
  });

  const previewFile = (inputId, url, targetId, formatter) => {
    const input = document.getElementById(inputId);
    if (!input) return;
    input.addEventListener('change', async () => {
      if (!input.files.length) return;
      const form = new FormData();
      form.append('file', input.files[0]);
      try {
        const response = await fetch(url, { method: 'POST', body: form });
        const data = await response.json();
        if (!response.ok) throw new Error(data.message || '読み込みに失敗しました');
        document.getElementById(targetId).textContent = formatter(data);
      } catch (error) {
        document.getElementById(targetId).textContent = error.message;
      }
    });
  };
  previewFile('importFile', '/settings/data/import/preview', 'importPreview', (data) => 'プレビュー: ' + data.count + '件（先頭' + data.items.length + '件）');
  previewFile('restoreFile', '/settings/data/restore/preview', 'restorePreview', (data) => 'バックアップ: Todo ' + data.todos + '件 / プロジェクト ' + data.projects + '件 / 自動化ルール ' + data.automationRules + '件');

  const notificationButton = document.getElementById('notificationPermission');
  if (notificationButton) notificationButton.addEventListener('click', () => {
    const status = document.getElementById('notificationStatus');
    if (!('Notification' in window)) { status.textContent = 'このブラウザは通知に対応していません。'; return; }
    Notification.requestPermission().then((permission) => {
      status.textContent = permission === 'granted' ? 'ブラウザ通知が許可されました。' : '通知は許可されませんでした。';
    });
  });
})();

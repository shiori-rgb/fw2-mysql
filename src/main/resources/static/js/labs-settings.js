(function () {
  const labsPanel = document.getElementById('labs');
  const labsButton = document.querySelector('[data-settings-target="labs"]');
  if (!labsPanel || !labsButton) return;

  labsPanel.classList.add('settings-panel--collapsible');
  if (!labsPanel.querySelector('.settings-panel-close')) {
    const close = document.createElement('button');
    close.type = 'button';
    close.className = 'settings-panel-close';
    close.textContent = 'Close';
    close.addEventListener('click', function () {
      labsPanel.classList.remove('is-visible');
      labsButton.setAttribute('aria-expanded', 'false');
      history.replaceState(null, '', window.location.pathname);
    });
    labsPanel.append(close);
  }

  function openLabs() {
    labsPanel.classList.add('is-visible');
    labsButton.setAttribute('aria-expanded', 'true');
    history.replaceState(null, '', '#labs');
    labsPanel.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }
  labsButton.addEventListener('click', openLabs);
  if (window.location.hash === '#labs') openLabs();

  const focusToggle = document.getElementById('focusEnabled');
  const focusOptions = document.getElementById('focusTimeOptions');
  if (focusToggle && focusOptions) {
    const update = function () { focusOptions.classList.toggle('is-enabled', focusToggle.checked); };
    focusToggle.addEventListener('change', update);
    update();
  }
})();

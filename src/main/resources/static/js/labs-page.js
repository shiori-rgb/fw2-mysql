(function () {
    const page = document.querySelector('.labs-page');
    if (!page) return;
    page.querySelectorAll('.settings-panel').forEach((panel, index) => {
        const heading = panel.querySelector('h2');
        if (!heading) return;
        const key = 'labs-panel-' + index;
        const toggle = document.createElement('button');
        toggle.type = 'button';
        toggle.className = 'btn sub labs-section-toggle';
        toggle.setAttribute('aria-controls', key);
        toggle.textContent = '閉じる';
        panel.id = key;
        heading.insertAdjacentElement('afterend', toggle);
        toggle.addEventListener('click', () => {
            const hidden = panel.classList.toggle('is-collapsed');
            toggle.textContent = hidden ? '表示する' : '閉じる';
            toggle.setAttribute('aria-expanded', String(!hidden));
        });
        toggle.setAttribute('aria-expanded', 'true');
    });
})();
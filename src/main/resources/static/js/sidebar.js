(function () {
    const collapsedKey = 'todo-sidebar-collapsed';
    const language = document.documentElement.lang === 'en' ? 'en' : 'ja';
    const labels = language === 'en' ? {
        quickAdd: 'Quick task add', inbox: 'Inbox', today: 'Today', tomorrow: 'Tomorrow', week: 'This week',
        upcoming: 'Upcoming', overdue: 'Overdue', all: 'All tasks', completed: 'Completed', projects: 'Projects',
        calendar: 'Calendar', burndown: 'Burndown chart', productivity: 'Productivity', labs: 'Labs',
        deleted: 'Deleted tasks', settings: 'Settings', collapse: 'Collapse sidebar', menu: 'Menu'
    } : {
        quickAdd: 'クイックタスク追加', inbox: '受信トレイ', today: '今日', tomorrow: '明日', week: '今週',
        upcoming: '今後', overdue: '期限切れ', all: 'すべてのタスク', completed: '完了済み', projects: 'プロジェクト',
        calendar: 'カレンダー', burndown: 'バーンダウンチャート', productivity: '生産性分析', labs: 'Labs',
        deleted: '削除済みタスク', settings: '設定', collapse: 'サイドバーを折りたたむ', menu: 'メニュー'
    };
    const items = [
        { id: 'quickAdd', icon: '+', href: '/quick-add' }, { id: 'inbox', icon: '▣', href: '/todos?sidebar=inbox' },
        { id: 'today', icon: '●', href: '/todos?sidebar=today' }, { id: 'tomorrow', icon: '›', href: '/todos?sidebar=tomorrow' },
        { id: 'week', icon: '▦', href: '/todos?sidebar=week' }, { id: 'upcoming', icon: '→', href: '/todos?sidebar=upcoming' },
        { id: 'overdue', icon: '!', href: '/todos?sidebar=overdue' }, { id: 'all', icon: '◆', href: '/todos?sidebar=all' },
        { id: 'completed', icon: '✓', href: '/todos?sidebar=completed&showCompleted=true' }, { id: 'projects', icon: '▤', href: '/projects' },
        { id: 'calendar', icon: '□', href: '/calendar' }, { id: 'burndown', icon: '↗', href: '/burndown' },
        { id: 'productivity', icon: '▥', href: '/productivity' }, { id: 'labs', icon: 'L', href: '/labs' },
        { id: 'deleted', icon: '⌫', href: '/todos?trash=1' }, { id: 'settings', icon: '⚙', href: '/settings' }
    ];
    function isActive(item) {
        const path = window.location.pathname, params = new URLSearchParams(window.location.search);
        if (item.id === 'quickAdd') return path === '/quick-add';
        if (['calendar', 'burndown', 'productivity', 'labs'].includes(item.id)) return path === item.href;
        if (item.id === 'projects') return path === '/projects' || path.startsWith('/projects/');
        if (item.id === 'settings') return path === '/settings';
        if (item.id === 'deleted') return path === '/todos' && params.get('trash') === '1';
        if (path !== '/todos') return false;
        return params.get('sidebar') === item.id || (item.id === 'inbox' && !params.get('sidebar') && params.get('trash') !== '1');
    }
    function createSidebar(counts, projects, labsEnabled) {
        const sidebar = document.createElement('aside');
        sidebar.className = 'app-sidebar';
        sidebar.innerHTML = '<div class="app-sidebar__header"><span class="app-sidebar__brand">ToDo</span><button class="app-sidebar__collapse" type="button"></button></div><nav class="app-sidebar__nav"></nav>';
        const nav = sidebar.querySelector('.app-sidebar__nav');
        const visibleItems = labsEnabled ? items : items.filter((item) => item.id !== 'labs');
        visibleItems.forEach((item) => {
            const link = document.createElement('a');
            link.className = 'app-sidebar__item';
            if (isActive(item)) link.classList.add('is-active');
            link.href = item.href; link.dataset.item = item.id; link.title = labels[item.id];
            link.innerHTML = `<span class="app-sidebar__icon" aria-hidden="true">${item.icon}</span><span class="app-sidebar__label">${labels[item.id]}</span>`;
            const count = counts[item.id];
            if (typeof count === 'number' && count > 0) link.insertAdjacentHTML('beforeend', `<span class="app-sidebar__count">${count}</span>`);
            nav.appendChild(link);
            if (item.id === 'projects' && projects.length > 0) {
                const projectList = document.createElement('div');
                projectList.className = 'app-sidebar__project-list';
                projects.forEach((project) => {
                    const projectLink = document.createElement('a');
                    projectLink.className = 'app-sidebar__project-link';
                    projectLink.href = `/projects/${project.id}`;
                    projectLink.textContent = `${project.icon || '•'} ${project.name}`;
                    projectList.appendChild(projectLink);
                });
                nav.appendChild(projectList);
            }
        });
        const collapse = sidebar.querySelector('.app-sidebar__collapse');
        collapse.textContent = '‹'; collapse.title = labels.collapse;
        collapse.addEventListener('click', () => {
            document.body.classList.toggle('sidebar-collapsed');
            localStorage.setItem(collapsedKey, document.body.classList.contains('sidebar-collapsed') ? 'true' : 'false');
        });
        document.body.prepend(sidebar); document.body.classList.add('has-sidebar');
        if (localStorage.getItem(collapsedKey) === 'true') document.body.classList.add('sidebar-collapsed');
        const mobileToggle = document.createElement('button');
        mobileToggle.className = 'app-sidebar__mobile-toggle'; mobileToggle.type = 'button'; mobileToggle.textContent = '☰'; mobileToggle.title = labels.menu;
        mobileToggle.addEventListener('click', () => sidebar.classList.toggle('is-open'));
        document.body.appendChild(mobileToggle);
    }
    Promise.all([
        fetch('/api/sidebar/counts').then((r) => r.ok ? r.json() : {}),
        fetch('/api/sidebar/projects').then((r) => r.ok ? r.json() : []),
        fetch('/api/sidebar/labs').then((r) => r.ok ? r.json() : false)
    ]).catch(() => [{}, [], false]).then(([counts, projects, labsEnabled]) => createSidebar(counts, projects, labsEnabled));
})();
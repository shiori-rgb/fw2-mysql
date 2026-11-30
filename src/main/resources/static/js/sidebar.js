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
    const iconMarkup = {
        quickAdd: '<path d="M12 5v14M5 12h14"></path>',
        inbox: '<path d="M4 5h16v14H4z"></path><path d="M4 14h4l1.5 2h5l1.5-2h4"></path>',
        today: '<circle cx="12" cy="12" r="8"></circle>',
        tomorrow: '<path d="m9 6 6 6-6 6"></path>',
        week: '<rect x="4" y="5" width="16" height="15" rx="2"></rect><path d="M8 3v4M16 3v4M4 10h16"></path>',
        upcoming: '<path d="M5 12h13M13 6l6 6-6 6"></path>',
        overdue: '<path d="M12 4v9M12 17v1"></path><circle cx="12" cy="12" r="8"></circle>',
        all: '<path d="m12 3 2.8 5.7 6.2.9-4.5 4.4 1.1 6.2-5.6-3-5.6 3 1.1-6.2L3 9.6l6.2-.9z"></path>',
        completed: '<path d="m5 12 4 4L19 6"></path>',
        projects: '<path d="M4 5h16v14H4z"></path><path d="M8 9h8M8 13h8M8 17h5"></path>',
        calendar: '<rect x="4" y="5" width="16" height="15" rx="2"></rect><path d="M8 3v4M16 3v4M4 10h16"></path>',
        burndown: '<path d="m5 17 4-5 3 2 6-8"></path><path d="M5 20V4M5 20h15"></path>',
        productivity: '<path d="M5 19V9M12 19V5M19 19v-8"></path>',
        labs: '<path d="M9 3h6M10 3v6l-5.5 9.5A2 2 0 0 0 6.2 21h11.6a2 2 0 0 0 1.7-2.5L14 9V3M8 15h8"></path>',
        deleted: '<path d="M5 7h14M9 7V4h6v3M7 7l1 13h8l1-13M10 11v5M14 11v5"></path>',
        settings: '<path d="M12 8.5a3.5 3.5 0 1 0 0 7 3.5 3.5 0 0 0 0-7Z"></path><path d="m19.4 15 .1.1a1.8 1.8 0 0 1-2.5 2.5l-.1-.1a1.8 1.8 0 0 0-3.1 1.3v.2a1.8 1.8 0 0 1-3.6 0v-.2a1.8 1.8 0 0 0-3.1-1.3l-.1.1a1.8 1.8 0 1 1-2.5-2.5l.1-.1A1.8 1.8 0 0 0 3.3 12a1.8 1.8 0 0 0-1.3-3.1h-.2a1.8 1.8 0 0 1 0-3.6H2A1.8 1.8 0 0 0 3.3 2.2l-.1-.1a1.8 1.8 0 1 1 2.5-2.5l.1.1A1.8 1.8 0 0 0 8.9 0h.2a1.8 1.8 0 0 1 3.6 0v.2a1.8 1.8 0 0 0 3.1 1.3l.1-.1a1.8 1.8 0 0 1 2.5 2.5l-.1.1A1.8 1.8 0 0 0 19.6 7h.2a1.8 1.8 0 0 1 0 3.6h-.2a1.8 1.8 0 0 0-.2 4.4Z" transform="translate(1 3) scale(.83)"></path>'
    };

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
        sidebar.innerHTML = '<div class="app-sidebar__header"><span class="app-sidebar__brand">ToDo</span><button class="app-sidebar__collapse" type="button" aria-expanded="true"></button></div><nav class="app-sidebar__nav" aria-label="' + labels.menu + '"></nav>';
        const nav = sidebar.querySelector('.app-sidebar__nav');
        const visibleItems = labsEnabled ? items : items.filter((item) => item.id !== 'labs');
        visibleItems.forEach((item) => {
            const link = document.createElement('a');
            link.className = 'app-sidebar__item';
            if (isActive(item)) link.classList.add('is-active');
            link.href = item.href; link.dataset.item = item.id; link.title = labels[item.id];
            link.innerHTML = `<span class="app-sidebar__icon" aria-hidden="true"><svg class="icon-svg sidebar-icon" viewBox="0 0 24 24">${iconMarkup[item.id] || ''}</svg></span><span class="app-sidebar__label">${labels[item.id]}</span>`;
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
        collapse.innerHTML = '<svg class="icon-svg" viewBox="0 0 24 24" aria-hidden="true"><path d="m15 6-6 6 6 6"></path></svg>';
        collapse.title = labels.collapse;
        collapse.setAttribute('aria-label', labels.collapse);
        collapse.addEventListener('click', () => {
            document.body.classList.toggle('sidebar-collapsed');
            const collapsed = document.body.classList.contains('sidebar-collapsed');
            localStorage.setItem(collapsedKey, collapsed ? 'true' : 'false');
            collapse.setAttribute('aria-expanded', String(!collapsed));
        });
        document.body.prepend(sidebar); document.body.classList.add('has-sidebar');
        const initiallyCollapsed = localStorage.getItem(collapsedKey) === 'true';
        if (initiallyCollapsed) {
            document.body.classList.add('sidebar-collapsed');
            collapse.setAttribute('aria-expanded', 'false');
        }
        const mobileToggle = document.createElement('button');
        mobileToggle.className = 'app-sidebar__mobile-toggle'; mobileToggle.type = 'button'; mobileToggle.setAttribute('aria-label', labels.menu); mobileToggle.setAttribute('aria-expanded', 'false'); mobileToggle.innerHTML = '<svg class="icon-svg" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M4 12h16M4 17h16"></path></svg>'; mobileToggle.title = labels.menu;
        mobileToggle.addEventListener('click', () => {
            const open = sidebar.classList.toggle('is-open');
            mobileToggle.setAttribute('aria-expanded', String(open));
        });
        document.body.appendChild(mobileToggle);
    }
    Promise.all([
        fetch('/api/sidebar/counts').then((r) => r.ok ? r.json() : {}),
        fetch('/api/sidebar/projects').then((r) => r.ok ? r.json() : []),
        fetch('/api/sidebar/labs').then((r) => r.ok ? r.json() : false)
    ]).catch(() => [{}, [], false]).then(([counts, projects, labsEnabled]) => createSidebar(counts, projects, labsEnabled));
})();

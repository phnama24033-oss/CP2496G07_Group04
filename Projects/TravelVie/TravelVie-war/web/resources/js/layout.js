/* AN TRAVEL & EVENTS - SIDEBAR INTERACTIONS */
(function () {
    'use strict';

    var closeTimer = null;

    function getShell() {
        return document.getElementById('appShell');
    }

    function isMobileNavigation() {
        return window.matchMedia('(max-width: 1050px)').matches;
    }

    function setExpanded(expanded) {
        var toggle = document.querySelector('.nav-toggle');

        if (toggle) {
            toggle.setAttribute('aria-expanded', String(expanded));
        }
    }

    function closeMenu() {
        var root = getShell();

        if (root) {
            root.classList.remove('side-open');
        }

        setExpanded(false);
    }

    window.AppNav = {
        toggle: function () {
            var root = getShell();

            if (!root) {
                return;
            }

            var isOpen = root.classList.toggle('side-open');
            setExpanded(isOpen);
        },
        close: closeMenu
    };

    function getPageName(url) {
        var path = (url || '').split('?')[0].split(';')[0];
        var page = path.substring(path.lastIndexOf('/') + 1);

        return page.replace(/\.xhtml$/i, '');
    }

    function markCurrentPage() {
        var current = getPageName(window.location.pathname);
        var links = document.querySelectorAll(
            '.side-menu a.ui-menuitem-link'
        );
        var activeLink = null;

        links.forEach(function (link) {
            var target = getPageName(link.getAttribute('href'));

            if (target && target === current && !activeLink) {
                activeLink = link;
            }
        });

        if (!activeLink) {
            return;
        }

        activeLink.classList.add('is-current');

        var panel = activeLink.closest('.ui-panelmenu-panel');

        if (panel) {
            panel.classList.add('is-current-panel');
        }
    }

    function closeAccountMenu() {
        var accountMenu = document.getElementById('accountMenu');
        var trigger = document.querySelector('.side-user-trigger');
        var actions = document.getElementById('accountActions');

        if (accountMenu) {
            accountMenu.classList.remove('is-open');
        }

        if (trigger) {
            trigger.setAttribute('aria-expanded', 'false');
        }

        if (actions) {
            actions.setAttribute('aria-hidden', 'true');
        }
    }

    function toggleAccountMenu() {
        var accountMenu = document.getElementById('accountMenu');
        var trigger = document.querySelector('.side-user-trigger');
        var actions = document.getElementById('accountActions');

        if (!accountMenu || !trigger || !actions) {
            return;
        }

        var isOpen = accountMenu.classList.toggle('is-open');
        trigger.setAttribute('aria-expanded', String(isOpen));
        actions.setAttribute('aria-hidden', String(!isOpen));
    }

    var activeSubmenu = null;

    function closeSubmenu(panel) {
        if (!panel) {
            return;
        }

        panel.classList.remove('is-submenu-open');
        var header = panel.querySelector('.ui-panelmenu-header-link');
        if (header) {
            header.setAttribute('aria-expanded', 'false');
        }

        if (activeSubmenu === panel) {
            activeSubmenu = null;
        }
    }

    function closeAllSubmenus(exceptPanel) {
        document.querySelectorAll(
            '.side-menu .ui-panelmenu-panel.is-submenu-open'
        ).forEach(function (panel) {
            if (panel !== exceptPanel) {
                closeSubmenu(panel);
            }
        });
    }

    function openSubmenu(panel) {
        if (!panel) {
            return;
        }

        if (closeTimer) {
            window.clearTimeout(closeTimer);
            closeTimer = null;
        }

        closeAllSubmenus(panel);
        panel.classList.add('is-submenu-open');
        activeSubmenu = panel;

        var header = panel.querySelector('.ui-panelmenu-header-link');
        if (header) {
            header.setAttribute('aria-expanded', 'true');
        }
    }

    function scheduleSubmenuClose(panel) {
        if (!panel) {
            return;
        }

        if (closeTimer) {
            window.clearTimeout(closeTimer);
        }

        closeTimer = window.setTimeout(function () {
            var focusInside = panel.contains(document.activeElement);
            if (!panel.matches(':hover') && !focusInside) {
                closeSubmenu(panel);
            }
            closeTimer = null;
        }, 160);
    }

    function bindPanelMenu() {
        var panels = document.querySelectorAll(
            '.side-menu .ui-panelmenu-panel'
        );

        panels.forEach(function (panel) {
            var header = panel.querySelector('.ui-panelmenu-header-link');

            /* Always start collapsed: a page's current module does not force
               its submenu to remain visible until the user interacts. */
            closeSubmenu(panel);

            panel.addEventListener('mouseenter', function () {
                if (!isMobileNavigation()) {
                    openSubmenu(panel);
                }
            });

            panel.addEventListener('mouseleave', function () {
                if (!isMobileNavigation()) {
                    scheduleSubmenuClose(panel);
                }
            });

            panel.addEventListener('focusin', function () {
                if (!isMobileNavigation()) {
                    openSubmenu(panel);
                }
            });

            panel.addEventListener('focusout', function () {
                if (!isMobileNavigation()) {
                    scheduleSubmenuClose(panel);
                }
            });

            if (header) {
                header.setAttribute('aria-haspopup', 'true');
                header.setAttribute('aria-expanded', 'false');

                /* Capture the click before PrimeFaces toggles its own panel.
                   This keeps click behavior predictable and exclusive. */
                header.addEventListener('click', function (event) {
                    event.preventDefault();
                    event.stopPropagation();

                    if (isMobileNavigation()) {
                        if (panel.classList.contains('is-submenu-open')) {
                            closeSubmenu(panel);
                        } else {
                            openSubmenu(panel);
                        }
                    } else if (panel.classList.contains('is-submenu-open')) {
                        closeSubmenu(panel);
                    } else {
                        openSubmenu(panel);
                    }
                }, true);
            }
        });

        /* Escape closes the currently displayed floating submenu. */
        document.addEventListener('keydown', function (event) {
            if (event.key === 'Escape') {
                closeAllSubmenus();
            }
        });
    }

    function bindNavigation() {
        document.addEventListener('keydown', function (event) {
            if (event.key === 'Escape') {
                closeAccountMenu();
                closeMenu();

                document.querySelectorAll(
                    '.side-menu .ui-panelmenu-panel.is-submenu-open'
                ).forEach(function (panel) {
                    panel.classList.remove('is-submenu-open');
                });
            }
        });

        bindPanelMenu();

        var accountTrigger = document.querySelector('.side-user-trigger');

        if (accountTrigger) {
            accountTrigger.addEventListener('click', toggleAccountMenu);
        }

        document.addEventListener('click', function (event) {
            var accountMenu = document.getElementById('accountMenu');

            if (accountMenu && !accountMenu.contains(event.target)) {
                closeAccountMenu();
            }
        });

        document.querySelectorAll('.account-action').forEach(function (link) {
            link.addEventListener('click', closeAccountMenu);
        });

        document.querySelectorAll('.side-menu a.ui-menuitem-link').forEach(
            function (link) {
                link.addEventListener('click', closeMenu);
            }
        );

        markCurrentPage();
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', bindNavigation);
    } else {
        bindNavigation();
    }
}());

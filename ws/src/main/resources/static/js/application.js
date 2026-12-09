/* Shared interactions intentionally do not depend on Bootstrap JS or Monaco's AMD loader. */
(() => {
    document.addEventListener('click', event => {
        const close = event.target.closest?.('[data-app-dismiss="alert"]');
        if (close) {
            const alert = close.closest('.alert');
            if (!alert) return;
            event.preventDefault();
            const hadFocus = alert.contains(document.activeElement);
            const group = alert.parentElement;
            alert.remove();
            if (hadFocus) {
                const next = group?.querySelector('[data-app-dismiss="alert"]') || document.querySelector('main h1');
                if (next) {
                    if (next.tagName === 'H1') next.tabIndex = -1;
                    next.focus({preventScroll: true});
                }
            }
            return;
        }
        const toggle = event.target.closest?.('[data-app-toggle="navigation"]');
        if (toggle) {
            const navigation = document.getElementById(toggle.getAttribute('aria-controls'));
            if (!navigation) return;
            event.preventDefault();
            const expanded = navigation.classList.toggle('show');
            toggle.setAttribute('aria-expanded', String(expanded));
        }
    });
})();

(() => {
    const STORAGE_KEY = 'bada-theme';

    function updateThemeButtons() {
        const isDark = document.documentElement.getAttribute('data-bs-theme') === 'dark';
        document.querySelectorAll('[data-theme-toggle]').forEach(btn => {
            btn.setAttribute('aria-pressed', String(isDark));
            btn.setAttribute('title', isDark ? 'Przełącz na tryb jasny' : 'Przełącz na tryb ciemny');
        });
    }

    function toggleTheme() {
        const current = document.documentElement.getAttribute('data-bs-theme') === 'dark' ? 'dark' : 'light';
        const next = current === 'dark' ? 'light' : 'dark';
        document.documentElement.setAttribute('data-bs-theme', next);
        try {
            localStorage.setItem(STORAGE_KEY, next);
        } catch (_) {}
        updateThemeButtons();
    }

    function updateMaskX(el) {
        const overflow = el.scrollWidth - el.clientWidth;
        el.classList.toggle('mask-start', overflow > 1 && el.scrollLeft > 1);
        el.classList.toggle('mask-end', overflow > 1 && el.scrollLeft < overflow - 1);
    }

    function updateMaskY(el) {
        const overflow = el.scrollHeight - el.clientHeight;
        el.classList.toggle('mask-start', overflow > 1 && el.scrollTop > 1);
        el.classList.toggle('mask-end', overflow > 1 && el.scrollTop < overflow - 1);
    }

    function refreshAllMasks() {
        document.querySelectorAll('.table-responsive').forEach(updateMaskX);
        document.querySelectorAll('.scroll-mask-y').forEach(updateMaskY);
    }

    document.addEventListener('DOMContentLoaded', () => {
        updateThemeButtons();
        document.querySelectorAll('[data-theme-toggle]').forEach(btn => {
            btn.addEventListener('click', toggleTheme);
        });

        document.querySelectorAll('.table-responsive').forEach(el => {
            el.addEventListener('scroll', () => updateMaskX(el), { passive: true });
        });
        document.querySelectorAll('.scroll-mask-y').forEach(el => {
            el.addEventListener('scroll', () => updateMaskY(el), { passive: true });
        });

        window.addEventListener('resize', refreshAllMasks, { passive: true });
        ['shown.bs.tab', 'shown.bs.modal', 'shown.bs.collapse'].forEach(evt => {
            document.addEventListener(evt, refreshAllMasks);
        });
        refreshAllMasks();
    });
})();

document.addEventListener('DOMContentLoaded', () => {

    document.querySelectorAll('[data-confirm]').forEach((element) => {
        element.addEventListener('click', (event) => {
            const message = element.getAttribute('data-confirm') || 'Confirmer cette action ?';
            if (!window.confirm(message)) {
                event.preventDefault();
            }
        });
    });

    const liveClock = document.querySelector('[data-live-clock]');
    if (liveClock) {
        setInterval(() => {
            const now = new Date();
            liveClock.textContent = now.toLocaleTimeString('fr-FR');
        }, 1000);
    }
});

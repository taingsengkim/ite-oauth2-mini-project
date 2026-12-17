document.querySelectorAll("[data-password-toggle]").forEach(button => {
    button.addEventListener("click", () => {
        const input = document.getElementById(button.dataset.passwordToggle);
        const showing = input.type === "password";
        input.type = showing ? "text" : "password";
        button.setAttribute("aria-label", showing ? button.dataset.hide : button.dataset.show);
        button.setAttribute("aria-pressed", String(showing));
    });
});
document.querySelectorAll("form[data-confirm]").forEach(form => {
    form.addEventListener("submit", event => {
        if (!window.confirm(form.dataset.confirm)) event.preventDefault();
    });
});
// Recheck server authentication when Back restores a cached login/account page.
window.addEventListener("pageshow", event => {
    if (event.persisted) window.location.reload();
});

// Convenience countdown only; the server independently enforces resend throttling.
document.querySelectorAll('[data-resend-cooldown]').forEach(button => {
    let seconds = Math.min(60, Math.max(0, Number(button.dataset.resendCooldown) || 0));
    const label = button.querySelector('[data-resend-seconds]');
    const update = () => { button.disabled = seconds > 0; if (label) label.textContent = seconds > 0 ? '(' + seconds + 's)' : ''; };
    update();
    if (seconds > 0) { const timer = window.setInterval(() => { seconds--; update(); if (seconds <= 0) window.clearInterval(timer); }, 1000); }
});
// Do not overwrite a username once the user edits it. Suggestions are never reservations.
document.querySelectorAll('form[data-username-suggestions]').forEach(form => {
    const username = form.elements.namedItem('username');
    const button = form.querySelector('[data-suggest-username]');
    const status = form.querySelector('[data-username-status]');
    const csrf = form.querySelector('input[type="hidden"]');
    const sources = ['givenName', 'familyName', 'email'].map(name => form.elements.namedItem(name));
    let manual = Boolean(username.value.trim());
    let timer;
    let controller;
    let sequence = 0;
    const cancel = () => { clearTimeout(timer); controller?.abort(); sequence++; };
    const suggest = async () => {
        cancel();
        if (manual || !sources.some(input => input.value.trim())) return;
        controller = new AbortController();
        const current = sequence;
        const body = new URLSearchParams();
        sources.forEach(input => body.set(input.name, input.value));
        if (csrf) body.set(csrf.name, csrf.value);
        try {
            const response = await fetch(form.dataset.usernameSuggestions, { method: 'POST', body, credentials: 'same-origin', cache: 'no-store', signal: controller.signal, headers: { Accept: 'application/json' } });
            if (!response.ok) throw new Error('Suggestion unavailable');
            const value = await response.json();
            if (current !== sequence || manual) return;
            if (typeof value.username !== 'string' || !/^[A-Za-z0-9_.-]{3,50}$/.test(value.username)) throw new Error('Invalid suggestion');
            username.value = value.username;
            status.textContent = status.dataset.ready;
        } catch (failure) {
            if (failure.name !== 'AbortError' && current === sequence && !manual) status.textContent = status.dataset.failed;
        }
    };
    username.addEventListener('input', () => { manual = true; cancel(); status.textContent = ''; });
    sources.forEach(input => input.addEventListener('input', () => { if (!manual) { cancel(); timer = setTimeout(suggest, 500); } }));
    button.addEventListener('click', () => { manual = false; void suggest(); });
    if (!manual) void suggest();
});

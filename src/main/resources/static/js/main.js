// Script comuni a tutte le pagine.

// Select che inviano il form appena cambiano (es. "Ordina recensioni"): basta l'attributo data-invia-al-cambio
document.addEventListener("change", e => {
    if (e.target.matches("select[data-invia-al-cambio]")) e.target.form.submit();
});

// Anteprima audio dei brani: un solo <audio id="player"> per pagina,
// ogni bottone con data-anteprima porta l'URL mp3 da 30 secondi in data-anteprima.
document.addEventListener("DOMContentLoaded", () => {
    const player = document.getElementById("player");
    if (!player) return;

    let bottoneAttivo = null;
    const icona = (bottone, classe) => { if (bottone) bottone.querySelector("i").className = classe; };

    document.querySelectorAll("[data-anteprima]").forEach(bottone => {
        bottone.addEventListener("click", () => {
            if (bottoneAttivo === bottone && !player.paused) {   // stesso brano in riproduzione: pausa
                player.pause();
                return;
            }
            if (bottoneAttivo !== bottone) {
                icona(bottoneAttivo, "bi bi-play-circle");
                bottoneAttivo = bottone;
                player.src = bottone.dataset.anteprima;
            }
            player.play();
        });
    });

    player.addEventListener("play", () => icona(bottoneAttivo, "bi bi-pause-circle-fill"));
    player.addEventListener("pause", () => icona(bottoneAttivo, "bi bi-play-circle"));
    player.addEventListener("ended", () => icona(bottoneAttivo, "bi bi-play-circle"));
});

// Profilo: se l'indirizzo finisce con #playlist (o un altro id di scheda), apre quella scheda Bootstrap
document.addEventListener("DOMContentLoaded", () => {
    if (!location.hash) return;
    const bottone = document.querySelector(`[data-bs-toggle="tab"][data-bs-target="${location.hash}"]`);
    if (bottone && window.bootstrap) bootstrap.Tab.getOrCreateInstance(bottone).show();
});

// Requisiti della password spuntati mentre si scrive (registrazione e modifica profilo).
// Le stesse regole le controlla il server (RegoleAccount.PASSWORD): questo e' solo un aiuto.
document.addEventListener("DOMContentLoaded", () => {
    const regole = {
        lunghezza: p => p.length >= 8,
        minuscola: p => /[a-z]/.test(p),
        maiuscola: p => /[A-Z]/.test(p),
        numero:    p => /\d/.test(p),
        simbolo:   p => /[^A-Za-z0-9\s]/.test(p)
    };

    document.querySelectorAll("[data-controllo-password]").forEach(campo => {
        const lista = document.getElementById(campo.dataset.controlloPassword);
        if (!lista) return;
        const aggiorna = () => {
            lista.querySelectorAll("li[data-regola]").forEach(voce => {
                const ok = regole[voce.dataset.regola](campo.value);
                voce.classList.toggle("ok", ok);
                voce.querySelector("i").className = ok ? "bi bi-check-circle-fill" : "bi bi-circle";
            });
        };
        campo.addEventListener("input", aggiorna);
        aggiorna();
    });

    // "Conferma password": avviso subito se non coincide
    document.querySelectorAll("[data-conferma-di]").forEach(conferma => {
        const originale = document.getElementById(conferma.dataset.confermaDi);
        const avviso = conferma.parentElement.querySelector("[data-avviso-conferma]");
        if (!originale || !avviso) return;
        const controlla = () => {
            const diverse = conferma.value !== "" && conferma.value !== originale.value;
            avviso.classList.toggle("d-none", !diverse);
        };
        conferma.addEventListener("input", controlla);
        originale.addEventListener("input", controlla);
    });
});

// Conferma prima dell'invio: ogni form con data-conferma="testo" apre la finestra comune
// (layout/base.html) con i pulsanti Conferma e Annulla. Il form parte solo con Conferma.
document.addEventListener("DOMContentLoaded", () => {
    const finestra = document.getElementById("modaleConferma");
    if (!finestra || typeof bootstrap === "undefined") return;
    const modale = bootstrap.Modal.getOrCreateInstance(finestra);
    const testo = finestra.querySelector("[data-testo-conferma]");
    const conferma = finestra.querySelector("[data-pulsante-conferma]");
    let formDaInviare = null;

    document.querySelectorAll("form[data-conferma]").forEach(form => {
        form.addEventListener("submit", e => {
            if (form.dataset.confermato === "si") return;      // gia' confermato: parte davvero
            e.preventDefault();
            formDaInviare = form;
            testo.textContent = form.dataset.conferma;
            modale.show();
        });
    });

    conferma.addEventListener("click", () => {
        if (!formDaInviare) return;
        formDaInviare.dataset.confermato = "si";
        modale.hide();
        formDaInviare.requestSubmit();
    });
});

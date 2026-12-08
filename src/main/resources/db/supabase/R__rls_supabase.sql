-- =====================================================================
-- AmplyMus - R__rls_supabase.sql  (solo Supabase: profili dev e prod)
--
-- Supabase pubblica in automatico le tabelle dello schema "public" tramite la sua API REST
-- (PostgREST), raggiungibile da chiunque abbia la chiave "anon" del progetto.
-- AmplyMus non usa quell'API: l'applicazione Spring si collega direttamente a Postgres.
-- Attivando la Row Level Security SENZA definire policy, l'API REST non vede ne' modifica
-- alcuna riga, mentre l'applicazione continua a funzionare perche' si collega come
-- proprietario delle tabelle (il proprietario non e' soggetto alla RLS).
--
-- E' una migrazione "ripetibile" (prefisso R__): Flyway la riesegue ogni volta che il file
-- cambia. Quando aggiungi una tabella in una nuova migrazione, aggiungila anche qui.
-- Non gira nei test perche' H2 non conosce la RLS (vedi spring.flyway.locations).
--
-- La tabella flyway_schema_history NON e' qui: Flyway la tiene bloccata mentre esegue le
-- migrazioni e l'ALTER resterebbe in attesa per sempre. Proteggila una volta sola a mano,
-- dall'SQL Editor di Supabase, dopo il primo avvio:
--     ALTER TABLE flyway_schema_history ENABLE ROW LEVEL SECURITY;
-- =====================================================================

ALTER TABLE utente                ENABLE ROW LEVEL SECURITY;
ALTER TABLE follow                ENABLE ROW LEVEL SECURITY;
ALTER TABLE artista               ENABLE ROW LEVEL SECURITY;
ALTER TABLE album                 ENABLE ROW LEVEL SECURITY;
ALTER TABLE brano                 ENABLE ROW LEVEL SECURITY;
ALTER TABLE recensione            ENABLE ROW LEVEL SECURITY;
ALTER TABLE like_recensione       ENABLE ROW LEVEL SECURITY;
ALTER TABLE commento              ENABLE ROW LEVEL SECURITY;
ALTER TABLE segnalazione          ENABLE ROW LEVEL SECURITY;
ALTER TABLE richiesta_verifica    ENABLE ROW LEVEL SECURITY;
ALTER TABLE playlist              ENABLE ROW LEVEL SECURITY;
ALTER TABLE playlist_brano        ENABLE ROW LEVEL SECURITY;
ALTER TABLE preferito             ENABLE ROW LEVEL SECURITY;

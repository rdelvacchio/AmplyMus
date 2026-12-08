-- ============================================================================
-- V2: un amministratore non puo' essere anche utente verificato.
-- Prima si sistemano i dati gia' presenti, poi si aggiunge il vincolo.
-- Per promuovere un utente ad amministratore usare sempre:
--   update utente set amministratore = true, verificato = false where username = '...';
-- ============================================================================

update utente set verificato = false where amministratore = true;

delete from richiesta_verifica
where utente_id in (select id from utente where amministratore = true);

alter table utente
    add constraint ck_utente_admin_non_verificato check (not (amministratore and verificato));

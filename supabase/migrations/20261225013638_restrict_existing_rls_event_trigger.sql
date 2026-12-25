-- The project contains a pre-existing event-trigger helper in public.
-- PostgreSQL invokes event triggers internally; API roles do not need EXECUTE.
revoke all on function public.rls_auto_enable() from public, anon, authenticated;

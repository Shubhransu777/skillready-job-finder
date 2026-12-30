-- Lock down Flyway's metadata table in Supabase public schema.
-- Runs as skillready_app (table owner), which bypasses RLS so future migrations continue working normally.
ALTER TABLE public.flyway_schema_history ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON TABLE public.flyway_schema_history FROM anon, authenticated;

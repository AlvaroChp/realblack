-- Run once, after supabase.sql. Save the returned password in a password manager.
CREATE FUNCTION pg_temp.create_realblack_login()
RETURNS text
LANGUAGE plpgsql
AS $$
DECLARE
    app_password text := replace(gen_random_uuid()::text || gen_random_uuid()::text, '-', '');
BEGIN
    EXECUTE format('CREATE ROLE realblack_app LOGIN PASSWORD %L', app_password);
    GRANT USAGE ON SCHEMA realblack TO realblack_app;
    GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA realblack TO realblack_app;
    GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA realblack TO realblack_app;
    RETURN app_password;
END;
$$;

SELECT pg_temp.create_realblack_login() AS database_password;

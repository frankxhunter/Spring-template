-- Support efficient cleanup of expired tokens.
DO $$
BEGIN
    IF to_regclass('public.refresh_tokens') IS NOT NULL THEN
        CREATE INDEX IF NOT EXISTS idx_refresh_tokens_expires_at ON refresh_tokens (expires_at);
    END IF;

    IF to_regclass('public.email_verification_tokens') IS NOT NULL THEN
        CREATE INDEX IF NOT EXISTS idx_email_verification_tokens_expires_at ON email_verification_tokens (expires_at);
    END IF;

    IF to_regclass('public.password_reset_tokens') IS NOT NULL THEN
        CREATE INDEX IF NOT EXISTS idx_password_reset_tokens_expires_at ON password_reset_tokens (expires_at);
    END IF;
END $$;

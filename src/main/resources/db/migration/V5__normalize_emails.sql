-- Store emails in a canonical form so lookups and uniqueness are case-insensitive.
UPDATE users
SET email = lower(btrim(email))
WHERE email IS NOT NULL
  AND email <> lower(btrim(email));

CREATE UNIQUE INDEX IF NOT EXISTS uk_users_email_lower ON users (lower(email));

-- Persist the role by name instead of ordinal value.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_name = 'users'
          AND column_name = 'role'
          AND data_type IN ('smallint', 'integer', 'bigint')
    ) THEN
        ALTER TABLE users
            ALTER COLUMN role TYPE VARCHAR(255)
            USING (
                CASE role
                    WHEN 0 THEN 'USER'
                    WHEN 1 THEN 'ADMIN'
                    ELSE NULL
                END
            );
    END IF;
END $$;

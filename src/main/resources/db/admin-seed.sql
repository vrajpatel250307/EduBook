-- EduBook Admin Setup SQL
-- Run this ONLY if you prefer a manual insert instead of AdminDataInitializer.
-- The AdminDataInitializer (ApplicationRunner) creates this user automatically on startup.
--
-- BCrypt hash of 'Admin@123' (cost=10):
--   $2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi
-- Generate a fresh hash: https://bcrypt-generator.com  (or use Spring's BCryptPasswordEncoder)

INSERT INTO users (email, password_hash, full_name, role, subscription_tier, is_active)
VALUES (
    'admin@edubook.com',
    '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
    'EduBook Admin',
    'admin',
    'free',
    true
)
ON CONFLICT (email) DO NOTHING;

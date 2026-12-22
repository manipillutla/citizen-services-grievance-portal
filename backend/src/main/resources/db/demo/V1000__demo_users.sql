-- DEMO / DEV ONLY. Loaded only when the 'dev' or 'demo' Spring profile adds classpath:db/demo to Flyway locations.
-- Synthetic accounts, all with the demo password: DemoPass#2026  (BCrypt, cost 10). Never use in a real deployment.

INSERT INTO users (email, password_hash) VALUES
 ('citizen1@demo.example',         '$2b$10$mgk/tmidS1qOL7TZxGlns.BvziKoJuP5fYEKVbrA17bQm5ScH92P6'),
 ('citizen2@demo.example',         '$2b$10$mgk/tmidS1qOL7TZxGlns.BvziKoJuP5fYEKVbrA17bQm5ScH92P6'),
 ('officer.roads@demo.example',    '$2b$10$mgk/tmidS1qOL7TZxGlns.BvziKoJuP5fYEKVbrA17bQm5ScH92P6'),
 ('manager.roads@demo.example',    '$2b$10$mgk/tmidS1qOL7TZxGlns.BvziKoJuP5fYEKVbrA17bQm5ScH92P6'),
 ('manager.triage@demo.example',   '$2b$10$mgk/tmidS1qOL7TZxGlns.BvziKoJuP5fYEKVbrA17bQm5ScH92P6'),
 ('admin@demo.example',            '$2b$10$mgk/tmidS1qOL7TZxGlns.BvziKoJuP5fYEKVbrA17bQm5ScH92P6');

INSERT INTO citizen_profiles (user_id, display_name, preferred_language)
SELECT id, CASE email WHEN 'citizen1@demo.example' THEN 'Demo Citizen One' ELSE 'Demo Citizen Two' END, 'en'
FROM users WHERE email IN ('citizen1@demo.example', 'citizen2@demo.example');

INSERT INTO user_role_assignments (user_id, role_id, department_id)
SELECT u.id, r.id, d.id
FROM (VALUES ('citizen1@demo.example',       'CITIZEN',     NULL),
             ('citizen2@demo.example',       'CITIZEN',     NULL),
             ('officer.roads@demo.example',  'OFFICER',     'ROADS'),
             ('manager.roads@demo.example',  'MANAGER',     'ROADS'),
             ('manager.triage@demo.example', 'MANAGER',     'TRIAGE'),
             ('admin@demo.example',          'SUPER_ADMIN', NULL)) AS v(email, role, dep)
JOIN users u ON u.email = v.email
JOIN roles r ON r.code = v.role
LEFT JOIN departments d ON d.code = v.dep;

INSERT INTO department_memberships (user_id, department_id)
SELECT u.id, d.id
FROM (VALUES ('officer.roads@demo.example',  'ROADS'),
             ('manager.roads@demo.example',  'ROADS'),
             ('manager.triage@demo.example', 'TRIAGE')) AS v(email, dep)
JOIN users u ON u.email = v.email
JOIN departments d ON d.code = v.dep;

-- SCRUM-182 (US18): projetos de demonstração da geração simulada, vinculados ao cliente de teste (V11).
-- O 4º projeto não é importado do PVGIS e serve para testar o estado "sem dados".
-- ON CONFLICT: ambientes que já têm esses registros não falham na migration.
INSERT INTO addresses (id, cep, state, city, neighborhood, street, number, complement) VALUES
    ('a0000000-0000-0000-0000-000000000011', '88010-400', 'SC', 'Florianópolis', 'Centro', 'Rua Felipe Schmidt', '700', NULL),
    ('a0000000-0000-0000-0000-000000000012', '89201-000', 'SC', 'Joinville', 'Centro', 'Rua do Príncipe', '500', NULL),
    ('a0000000-0000-0000-0000-000000000013', '90010-000', 'RS', 'Porto Alegre', 'Centro Histórico', 'Rua dos Andradas', '1500', NULL)
ON CONFLICT DO NOTHING;

INSERT INTO projects (id, customer_id, address_id, name, status, installation_date, created_at, updated_at,
                      latitude, longitude, installed_power_kwp, tilt_deg, azimuth_deg, system_loss_percent) VALUES
    ('e0000000-0000-0000-0000-000000000011', '33333333-3333-3333-3333-333333333333', 'a0000000-0000-0000-0000-000000000011', 'Demo Florianópolis', 'INSTALLED', '2025-12-15 09:00:00', '2025-11-01 10:00:00', '2025-12-15 17:00:00', -27.60, -48.55, 5, 27, 180, 14),
    ('e0000000-0000-0000-0000-000000000012', '33333333-3333-3333-3333-333333333333', 'a0000000-0000-0000-0000-000000000012', 'Demo Joinville', 'INSTALLED', '2025-12-15 09:00:00', '2025-11-01 10:00:00', '2025-12-15 17:00:00', -26.30, -48.85, 8, 26, 180, 14),
    ('e0000000-0000-0000-0000-000000000013', '33333333-3333-3333-3333-333333333333', 'a0000000-0000-0000-0000-000000000013', 'Demo Porto Alegre', 'INSTALLED', '2025-12-15 09:00:00', '2025-11-01 10:00:00', '2025-12-15 17:00:00', -30.03, -51.22, 10, 30, 180, 14),
    ('e0000000-0000-0000-0000-000000000014', '33333333-3333-3333-3333-333333333333', 'a0000000-0000-0000-0000-000000000011', 'Demo Recém-instalado (Florianópolis)', 'INSTALLED', '2026-11-20 09:00:00', '2026-11-01 10:00:00', '2026-11-20 17:00:00', -27.60, -48.55, 5, 27, 180, 14)
ON CONFLICT DO NOTHING;

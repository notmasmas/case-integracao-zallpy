-- SCRUM-182 (US18): localização e dados do sistema fotovoltaico, usados na simulação de geração (PVGIS).
-- Colunas nullable: os projetos já cadastrados não têm esses dados.
-- azimuth_deg segue a convenção do PVGIS (parâmetro aspect): 0 = sul, 180 = norte.
ALTER TABLE projects
    ADD COLUMN latitude NUMERIC(9,6),
    ADD COLUMN longitude NUMERIC(9,6),
    ADD COLUMN installed_power_kwp NUMERIC(8,2),
    ADD COLUMN tilt_deg NUMERIC(5,1),
    ADD COLUMN azimuth_deg NUMERIC(5,1),
    ADD COLUMN system_loss_percent NUMERIC(4,1);

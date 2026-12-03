-- SCRUM-182 (US18): leituras horárias de geração por projeto.
-- read_at é o início da hora, em UTC. A chave única impede duplicidade na reimportação
-- e o índice que ela cria atende as consultas por projeto e período.
CREATE TABLE energy_readings (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects(id),
    read_at TIMESTAMP WITH TIME ZONE NOT NULL,
    power_kw NUMERIC(12,5) NOT NULL CHECK (power_kw >= 0),
    energy_kwh NUMERIC(12,5) NOT NULL CHECK (energy_kwh >= 0),
    CONSTRAINT uq_energy_readings_project_read_at UNIQUE (project_id, read_at)
);

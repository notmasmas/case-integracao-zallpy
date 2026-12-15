package com.branch_master.ecovolt360.energy.application.port;

import com.branch_master.ecovolt360.energy.application.dto.PvgisHourDTO;
import com.branch_master.ecovolt360.energy.domain.entity.SolarSystem;

import java.util.List;

public interface GenerationSeriesProvider {

    List<PvgisHourDTO> fetchHourlySeries(SolarSystem system);
}

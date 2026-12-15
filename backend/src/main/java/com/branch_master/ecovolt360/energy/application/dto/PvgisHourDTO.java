package com.branch_master.ecovolt360.energy.application.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/** Uma hora da série do PVGIS: {@code time} no formato yyyyMMdd:HHmm (UTC) e {@code power} em watts. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PvgisHourDTO(String time, @JsonProperty("P") BigDecimal power) {
}

package com.ubaid.Jailer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PrisonerStatisticsDto {
    private Long totalPrisoners;
    private Long activePrisoners;
    private Long inactivePrisoners;
    private Long maleCount;
    private Long femaleCount;
    private Map<String, Long> stateWiseCount;
    private Map<String, Long> typeWiseCount;
    private Map<String, Long> monthlyAdmissions;
}

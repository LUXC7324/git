package com.kaoyan.archive.dto;

import java.util.List;

public record ArchiveOverviewVO(
        ExamProfileVO profile,
        AdmissionGoalVO currentGoal,
        List<AdmissionGoalVO> goalHistory,
        int profileCompleteness,
        int goalCompleteness
) {
}

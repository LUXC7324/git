package com.kaoyan.archive.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.kaoyan.archive.AdmissionGoal;

import java.time.LocalDateTime;

public record AdmissionGoalVO(
        Long id,
        Integer versionNo,
        String targetSchool,
        String targetMajor,
        Integer targetScore,
        Integer examYear,
        String examSubjects,
        Integer dailyStudyMinutes,
        boolean current,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        LocalDateTime createdAt
) {
    public static AdmissionGoalVO from(AdmissionGoal goal) {
        if (goal == null) {
            return null;
        }
        return new AdmissionGoalVO(
                goal.getId(),
                goal.getVersionNo(),
                goal.getTargetSchool(),
                goal.getTargetMajor(),
                goal.getTargetScore(),
                goal.getExamYear(),
                goal.getExamSubjects(),
                goal.getDailyStudyMinutes(),
                Integer.valueOf(1).equals(goal.getIsCurrent()),
                goal.getCreatedAt()
        );
    }
}

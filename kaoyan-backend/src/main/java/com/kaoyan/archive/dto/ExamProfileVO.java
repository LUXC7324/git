package com.kaoyan.archive.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.kaoyan.archive.ExamProfile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ExamProfileVO(
        String undergraduateSchool,
        String undergraduateMajor,
        BigDecimal gpa,
        String englishLevel,
        String mathLevel,
        String targetMajor,
        String targetRegion,
        LocalDate prepStartDate,
        Integer dailyStudyMinutes,
        Boolean crossMajor,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        LocalDateTime updatedAt
) {
    public static ExamProfileVO from(ExamProfile profile) {
        if (profile == null) {
            return empty();
        }
        Boolean crossMajor = profile.getCrossMajor() == null ? null : profile.getCrossMajor() == 1;
        return new ExamProfileVO(
                profile.getUndergraduateSchool(),
                profile.getUndergraduateMajor(),
                profile.getGpa(),
                profile.getEnglishLevel(),
                profile.getMathLevel(),
                profile.getTargetMajor(),
                profile.getTargetRegion(),
                profile.getPrepStartDate(),
                profile.getDailyStudyMinutes(),
                crossMajor,
                profile.getUpdatedAt()
        );
    }

    public static ExamProfileVO empty() {
        return new ExamProfileVO(null, null, null, null, null, null, null, null, null, null, null);
    }
}

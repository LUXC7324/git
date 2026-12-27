package com.kaoyan.archive.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExamProfileRequest(
        @Size(max = 100, message = "本科院校最多100个字符")
        String undergraduateSchool,

        @Size(max = 100, message = "本科专业最多100个字符")
        String undergraduateMajor,

        @DecimalMin(value = "0.0", message = "GPA 不能小于0")
        @DecimalMax(value = "5.0", message = "GPA 不能超过5.0")
        BigDecimal gpa,

        @Size(max = 30, message = "英语水平最多30个字符")
        String englishLevel,

        @Size(max = 30, message = "数学基础最多30个字符")
        String mathLevel,

        @Size(max = 100, message = "目标专业最多100个字符")
        String targetMajor,

        @Size(max = 100, message = "目标地区最多100个字符")
        String targetRegion,

        LocalDate prepStartDate,

        @Min(value = 30, message = "每日学习时长不能少于30分钟")
        @Max(value = 1440, message = "每日学习时长不能超过1440分钟")
        Integer dailyStudyMinutes,

        Boolean crossMajor
) {
}

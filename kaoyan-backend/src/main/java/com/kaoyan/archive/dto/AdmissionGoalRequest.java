package com.kaoyan.archive.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdmissionGoalRequest(
        @NotBlank(message = "目标院校不能为空")
        @Size(max = 100, message = "目标院校最多100个字符")
        String targetSchool,

        @NotBlank(message = "目标专业不能为空")
        @Size(max = 100, message = "目标专业最多100个字符")
        String targetMajor,

        @Min(value = 0, message = "目标分数不能小于0")
        @Max(value = 1000, message = "目标分数不能超过1000")
        Integer targetScore,

        @NotNull(message = "请选择考试年份")
        @Min(value = 2027, message = "考试年份需为2027-2035")
        @Max(value = 2035, message = "考试年份需为2027-2035")
        Integer examYear,

        @Size(max = 255, message = "考试科目最多255个字符")
        String examSubjects,

        @Min(value = 30, message = "每日学习时长不能少于30分钟")
        @Max(value = 1440, message = "每日学习时长不能超过1440分钟")
        Integer dailyStudyMinutes
) {
}

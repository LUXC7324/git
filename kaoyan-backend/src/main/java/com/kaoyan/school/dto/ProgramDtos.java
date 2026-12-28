package com.kaoyan.school.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 院校与专业数据服务使用的请求/响应对象。
 * 使用 Java record，字段名直接对应前端 JSON。
 */
public final class ProgramDtos {

    private ProgramDtos() {
    }

    public record SchoolInfo(
            Long id,
            String name,
            String code,
            String province,
            String city,
            List<String> tags,
            String schoolType,
            String website
    ) {
    }

    public record StatInfo(
            Integer year,
            Integer enrollmentCount,
            Integer recommendedExemptCount,
            Integer reexamLine,
            Integer admissionMinScore,
            BigDecimal admissionAvgScore,
            BigDecimal applicationAdmitRatio,
            String sourceName,
            String sourceUrl,
            String note,
            LocalDateTime updatedAt
    ) {
    }

    public record ProgramCard(
            Long id,
            Long schoolId,
            String schoolName,
            String province,
            String city,
            List<String> schoolTags,
            String collegeName,
            String majorCode,
            String majorName,
            String category,
            String degreeType,
            String studyMode,
            List<String> examSubjects,
            String tuition,
            String duration,
            String campus,
            Integer latestYear,
            Integer reexamLine,
            Integer admissionMinScore,
            BigDecimal admissionAvgScore,
            BigDecimal applicationAdmitRatio,
            Integer enrollmentCount,
            Integer recommendedExemptCount,
            String dataSource,
            String dataNote,
            boolean favorite
    ) {
    }

    public record ProgramDetail(
            Long id,
            SchoolInfo school,
            String collegeName,
            String majorCode,
            String majorName,
            String category,
            String degreeType,
            String studyMode,
            List<String> examSubjects,
            List<String> referenceBooks,
            String tuition,
            String duration,
            String campus,
            String sourceName,
            String sourceUrl,
            String dataNote,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            List<StatInfo> stats,
            boolean favorite
    ) {
    }

    public record PageResult<T>(
            List<T> items,
            long total,
            int page,
            int size,
            int totalPages
    ) {
    }

    public record FilterOptions(
            List<String> provinces,
            List<String> schoolTags,
            List<String> categories,
            List<String> degreeTypes,
            List<String> studyModes,
            List<String> subjects,
            List<Integer> years,
            int schoolCount,
            int programCount
    ) {
    }

    /**
     * 管理端更新专业目录信息（空字段表示不修改）。
     * 修改会写入变更日志，并给收藏该专业的用户发站内提醒。
     */
    public record ProgramUpdateRequest(
            String collegeName,
            String majorCode,
            String majorName,
            String category,
            String degreeType,
            String studyMode,
            List<String> examSubjects,
            List<String> referenceBooks,
            String tuition,
            String duration,
            String campus,
            String sourceName,
            String sourceUrl,
            String dataNote
    ) {
    }

    /**
     * 管理端新增或更新某一年份的招生录取统计。
     */
    public record StatUpsertRequest(
            @NotNull(message = "统计年份不能为空") Integer year,
            Integer enrollmentCount,
            Integer recommendedExemptCount,
            Integer reexamLine,
            Integer admissionMinScore,
            BigDecimal admissionAvgScore,
            BigDecimal applicationAdmitRatio,
            String sourceName,
            String sourceUrl,
            String note
    ) {
    }

    public record NotificationItem(
            Long id,
            String type,
            String title,
            String content,
            Long programId,
            String programName,
            String schoolName,
            boolean read,
            LocalDateTime createdAt
    ) {
    }
}

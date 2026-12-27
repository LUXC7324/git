package com.kaoyan.archive;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.kaoyan.archive.dto.AdmissionGoalRequest;
import com.kaoyan.archive.dto.AdmissionGoalVO;
import com.kaoyan.archive.dto.ArchiveOverviewVO;
import com.kaoyan.archive.dto.ExamProfileRequest;
import com.kaoyan.archive.dto.ExamProfileVO;
import com.kaoyan.archive.mapper.AdmissionGoalMapper;
import com.kaoyan.archive.mapper.ExamProfileMapper;
import com.kaoyan.auth.AuthService;
import com.kaoyan.common.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class ArchiveService {

    private final ExamProfileMapper profileMapper;
    private final AdmissionGoalMapper goalMapper;
    private final AuthService authService;

    public ArchiveService(
            ExamProfileMapper profileMapper,
            AdmissionGoalMapper goalMapper,
            AuthService authService
    ) {
        this.profileMapper = profileMapper;
        this.goalMapper = goalMapper;
        this.authService = authService;
    }

    /**
     * 档案首页：档案内容、当前择校目标、全部历史版本与两项完整度。
     */
    public ArchiveOverviewVO overview() {
        Long userId = authService.currentUserEntity().getId();
        return buildOverview(userId);
    }

    /**
     * 保存考研档案（同一用户只保留一条档案，重复保存覆盖字段）。
     */
    @Transactional
    public ArchiveOverviewVO saveProfile(ExamProfileRequest request) {
        Long userId = authService.currentUserEntity().getId();

        String undergraduateSchool = clean(request.undergraduateSchool());
        String undergraduateMajor = clean(request.undergraduateMajor());
        BigDecimal gpa = request.gpa();
        String englishLevel = clean(request.englishLevel());
        String mathLevel = clean(request.mathLevel());
        String targetMajor = clean(request.targetMajor());
        String targetRegion = clean(request.targetRegion());
        LocalDate prepStartDate = request.prepStartDate();
        Integer dailyStudyMinutes = request.dailyStudyMinutes();
        Integer crossMajor = request.crossMajor() == null ? null : (request.crossMajor() ? 1 : 0);
        LocalDateTime now = LocalDateTime.now();

        ExamProfile existing = profileMapper.selectOne(
                new LambdaQueryWrapper<ExamProfile>().eq(ExamProfile::getUserId, userId)
        );
        if (existing == null) {
            ExamProfile profile = new ExamProfile();
            profile.setUserId(userId);
            profile.setUndergraduateSchool(undergraduateSchool);
            profile.setUndergraduateMajor(undergraduateMajor);
            profile.setGpa(gpa);
            profile.setEnglishLevel(englishLevel);
            profile.setMathLevel(mathLevel);
            profile.setTargetMajor(targetMajor);
            profile.setTargetRegion(targetRegion);
            profile.setPrepStartDate(prepStartDate);
            profile.setDailyStudyMinutes(dailyStudyMinutes);
            profile.setCrossMajor(crossMajor);
            profile.setCreatedAt(now);
            profile.setUpdatedAt(now);
            profileMapper.insert(profile);
        } else {
            // 使用 UpdateWrapper 显式 set 可空字段，保证清空表单字段时数据库也能更新为 NULL。
            LambdaUpdateWrapper<ExamProfile> update = new LambdaUpdateWrapper<ExamProfile>()
                    .eq(ExamProfile::getUserId, userId)
                    .set(ExamProfile::getUndergraduateSchool, undergraduateSchool)
                    .set(ExamProfile::getUndergraduateMajor, undergraduateMajor)
                    .set(ExamProfile::getGpa, gpa)
                    .set(ExamProfile::getEnglishLevel, englishLevel)
                    .set(ExamProfile::getMathLevel, mathLevel)
                    .set(ExamProfile::getTargetMajor, targetMajor)
                    .set(ExamProfile::getTargetRegion, targetRegion)
                    .set(ExamProfile::getPrepStartDate, prepStartDate)
                    .set(ExamProfile::getDailyStudyMinutes, dailyStudyMinutes)
                    .set(ExamProfile::getCrossMajor, crossMajor)
                    .set(ExamProfile::getUpdatedAt, now);
            profileMapper.update(null, update);
        }
        return buildOverview(userId);
    }

    /**
     * 保存择校目标：内容变化时生成新版本，旧版本保留为历史记录；内容完全相同时不产生冗余版本。
     */
    @Transactional
    public ArchiveOverviewVO saveGoal(AdmissionGoalRequest request) {
        Long userId = authService.currentUserEntity().getId();
        String targetSchool = clean(request.targetSchool());
        String targetMajor = clean(request.targetMajor());
        if (targetSchool == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "目标院校不能为空");
        }
        if (targetMajor == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "目标专业不能为空");
        }
        String examSubjects = clean(request.examSubjects());
        Integer targetScore = request.targetScore();
        Integer examYear = request.examYear();
        Integer dailyStudyMinutes = request.dailyStudyMinutes();

        List<AdmissionGoal> history = loadGoals(userId);
        AdmissionGoal current = history.stream()
                .filter(goal -> Integer.valueOf(1).equals(goal.getIsCurrent()))
                .findFirst()
                .orElse(null);

        boolean unchanged = current != null
                && Objects.equals(current.getTargetSchool(), targetSchool)
                && Objects.equals(current.getTargetMajor(), targetMajor)
                && Objects.equals(current.getTargetScore(), targetScore)
                && Objects.equals(current.getExamYear(), examYear)
                && Objects.equals(current.getExamSubjects(), examSubjects)
                && Objects.equals(current.getDailyStudyMinutes(), dailyStudyMinutes);
        if (unchanged) {
            return buildOverview(userId);
        }

        int nextVersion = history.stream()
                .map(AdmissionGoal::getVersionNo)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0) + 1;

        if (current != null) {
            goalMapper.update(
                    null,
                    new LambdaUpdateWrapper<AdmissionGoal>()
                            .eq(AdmissionGoal::getUserId, userId)
                            .eq(AdmissionGoal::getIsCurrent, 1)
                            .set(AdmissionGoal::getIsCurrent, 0)
            );
        }

        AdmissionGoal goal = new AdmissionGoal();
        goal.setUserId(userId);
        goal.setVersionNo(nextVersion);
        goal.setTargetSchool(targetSchool);
        goal.setTargetMajor(targetMajor);
        goal.setTargetScore(targetScore);
        goal.setExamYear(examYear);
        goal.setExamSubjects(examSubjects);
        goal.setDailyStudyMinutes(dailyStudyMinutes);
        goal.setIsCurrent(1);
        goal.setCreatedAt(LocalDateTime.now());
        goalMapper.insert(goal);

        return buildOverview(userId);
    }

    private ArchiveOverviewVO buildOverview(Long userId) {
        ExamProfile profile = profileMapper.selectOne(
                new LambdaQueryWrapper<ExamProfile>().eq(ExamProfile::getUserId, userId)
        );
        List<AdmissionGoal> goals = loadGoals(userId);
        AdmissionGoal current = goals.stream()
                .filter(goal -> Integer.valueOf(1).equals(goal.getIsCurrent()))
                .findFirst()
                .orElse(null);

        List<AdmissionGoalVO> goalHistory = goals.stream().map(AdmissionGoalVO::from).toList();
        return new ArchiveOverviewVO(
                ExamProfileVO.from(profile),
                AdmissionGoalVO.from(current),
                goalHistory,
                profileCompleteness(profile),
                goalCompleteness(current)
        );
    }

    private List<AdmissionGoal> loadGoals(Long userId) {
        return goalMapper.selectList(
                new LambdaQueryWrapper<AdmissionGoal>()
                        .eq(AdmissionGoal::getUserId, userId)
                        .orderByDesc(AdmissionGoal::getVersionNo)
        );
    }

    private int profileCompleteness(ExamProfile profile) {
        if (profile == null) {
            return 0;
        }
        Object[] values = {
                profile.getUndergraduateSchool(),
                profile.getUndergraduateMajor(),
                profile.getGpa(),
                profile.getEnglishLevel(),
                profile.getMathLevel(),
                profile.getTargetMajor(),
                profile.getTargetRegion(),
                profile.getPrepStartDate(),
                profile.getDailyStudyMinutes(),
                profile.getCrossMajor()
        };
        return percentageFilled(values);
    }

    private int goalCompleteness(AdmissionGoal goal) {
        if (goal == null) {
            return 0;
        }
        Object[] values = {
                goal.getTargetSchool(),
                goal.getTargetMajor(),
                goal.getTargetScore(),
                goal.getExamYear(),
                goal.getExamSubjects(),
                goal.getDailyStudyMinutes()
        };
        return percentageFilled(values);
    }

    private int percentageFilled(Object[] values) {
        int filled = 0;
        for (Object value : values) {
            if (value instanceof String text) {
                if (!text.isBlank()) {
                    filled++;
                }
            } else if (value != null) {
                filled++;
            }
        }
        return (int) Math.round(filled * 100.0 / values.length);
    }

    private String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

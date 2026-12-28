package com.kaoyan.school;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.kaoyan.auth.AuthService;
import com.kaoyan.common.BusinessException;
import com.kaoyan.school.dto.ProgramDtos.FilterOptions;
import com.kaoyan.school.dto.ProgramDtos.NotificationItem;
import com.kaoyan.school.dto.ProgramDtos.PageResult;
import com.kaoyan.school.dto.ProgramDtos.ProgramCard;
import com.kaoyan.school.dto.ProgramDtos.ProgramDetail;
import com.kaoyan.school.dto.ProgramDtos.ProgramUpdateRequest;
import com.kaoyan.school.dto.ProgramDtos.SchoolInfo;
import com.kaoyan.school.dto.ProgramDtos.StatInfo;
import com.kaoyan.school.dto.ProgramDtos.StatUpsertRequest;
import com.kaoyan.school.mapper.AdmissionStatMapper;
import com.kaoyan.school.mapper.ProgramChangeLogMapper;
import com.kaoyan.school.mapper.ProgramFavoriteMapper;
import com.kaoyan.school.mapper.SchoolMapper;
import com.kaoyan.school.mapper.SchoolProgramMapper;
import com.kaoyan.school.mapper.UserNotificationMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 院校与专业数据服务：浏览、筛选、详情、对比、收藏、更新提醒和管理端数据维护。
 * 数据量在毕业设计阶段较小，筛选在服务层完成；后续可平滑改为 SQL 分页与索引查询。
 */
@Service
public class ProgramService {

    private static final String DEFAULT_SOURCE = "演示数据（非官方）";
    private static final String[] TAG_ORDER = {"985", "211", "双一流", "普通本科"};

    private final SchoolMapper schoolMapper;
    private final SchoolProgramMapper programMapper;
    private final AdmissionStatMapper statMapper;
    private final ProgramFavoriteMapper favoriteMapper;
    private final UserNotificationMapper notificationMapper;
    private final ProgramChangeLogMapper changeLogMapper;
    private final AuthService authService;

    public ProgramService(
            SchoolMapper schoolMapper,
            SchoolProgramMapper programMapper,
            AdmissionStatMapper statMapper,
            ProgramFavoriteMapper favoriteMapper,
            UserNotificationMapper notificationMapper,
            ProgramChangeLogMapper changeLogMapper,
            AuthService authService
    ) {
        this.schoolMapper = schoolMapper;
        this.programMapper = programMapper;
        this.statMapper = statMapper;
        this.favoriteMapper = favoriteMapper;
        this.notificationMapper = notificationMapper;
        this.changeLogMapper = changeLogMapper;
        this.authService = authService;
    }

    public PageResult<ProgramCard> search(
            String keyword,
            String province,
            String schoolTag,
            String category,
            String degreeType,
            String studyMode,
            String subject,
            Integer year,
            int page,
            int size
    ) {
        Long userId = authService.currentUserEntity().getId();
        int safePage = Math.max(1, page);
        int safeSize = Math.min(50, Math.max(1, size));
        Set<Long> favoriteIds = favoriteIds(userId);

        List<School> schools = schoolMapper.selectList(null);
        Map<Long, School> schoolMap = schools.stream()
                .collect(Collectors.toMap(School::getId, s -> s, (a, b) -> a));
        List<SchoolProgram> programs = programMapper.selectList(null);
        Map<Long, List<AdmissionStat>> statsByProgram = loadStatsByProgram();

        String keywordNorm = lower(keyword);
        String subjectNorm = lower(subject);
        List<ProgramCard> matched = new ArrayList<>();
        for (SchoolProgram program : programs) {
            School school = schoolMap.get(program.getSchoolId());
            if (school == null) {
                continue;
            }
            if (!matchesText(keywordNorm, school, program)) {
                continue;
            }
            if (notBlank(province) && !province.equals(school.getProvince())) {
                continue;
            }
            if (notBlank(schoolTag) && !parseTags(school.getTags()).contains(schoolTag)) {
                continue;
            }
            if (notBlank(category) && !category.equals(program.getCategory())) {
                continue;
            }
            if (notBlank(degreeType) && !degreeType.equals(program.getDegreeType())) {
                continue;
            }
            if (notBlank(studyMode) && !studyMode.equals(program.getStudyMode())) {
                continue;
            }
            if (subjectNorm != null && !lower(program.getExamSubjects()).contains(subjectNorm)) {
                continue;
            }
            List<AdmissionStat> stats = statsByProgram.getOrDefault(program.getId(), List.of());
            AdmissionStat selected = selectStat(stats, year);
            if (year != null && selected == null) {
                continue;
            }
            matched.add(toCard(program, school, selected, favoriteIds.contains(program.getId())));
        }
        matched.sort(Comparator.comparing(ProgramCard::schoolId).thenComparing(ProgramCard::id));
        long total = matched.size();
        int totalPages = (int) Math.ceil(total / (double) safeSize);
        int from = Math.min(Math.max(0, (safePage - 1) * safeSize), matched.size());
        int to = Math.min(from + safeSize, matched.size());
        List<ProgramCard> items = new ArrayList<>(matched.subList(from, to));
        return new PageResult<>(items, total, safePage, safeSize, totalPages);
    }

    public FilterOptions filters() {
        List<School> schools = schoolMapper.selectList(null);
        List<SchoolProgram> programs = programMapper.selectList(null);
        List<AdmissionStat> stats = statMapper.selectList(null);
        LinkedHashSet<String> provinces = new LinkedHashSet<>();
        LinkedHashSet<String> tags = new LinkedHashSet<>();
        for (School school : schools) {
            provinces.add(school.getProvince());
            tags.addAll(parseTags(school.getTags()));
        }
        List<String> orderedTags = new ArrayList<>();
        for (String tag : TAG_ORDER) {
            if (tags.contains(tag)) {
                orderedTags.add(tag);
            }
        }
        for (String tag : tags) {
            if (!orderedTags.contains(tag)) {
                orderedTags.add(tag);
            }
        }
        LinkedHashSet<String> categories = new LinkedHashSet<>();
        LinkedHashSet<String> degreeTypes = new LinkedHashSet<>();
        LinkedHashSet<String> studyModes = new LinkedHashSet<>();
        LinkedHashSet<String> subjects = new LinkedHashSet<>();
        for (SchoolProgram program : programs) {
            categories.add(program.getCategory());
            degreeTypes.add(program.getDegreeType());
            studyModes.add(program.getStudyMode());
            subjects.addAll(split(program.getExamSubjects(), "\\|"));
        }
        Set<Integer> years = stats.stream()
                .map(AdmissionStat::getStatYear)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<Integer> sortedYears = years.stream().sorted(Comparator.reverseOrder()).toList();
        return new FilterOptions(
                new ArrayList<>(provinces),
                orderedTags,
                new ArrayList<>(categories),
                new ArrayList<>(degreeTypes),
                new ArrayList<>(studyModes),
                new ArrayList<>(subjects),
                sortedYears,
                schools.size(),
                programs.size()
        );
    }

    public ProgramDetail detail(Long id) {
        Long userId = authService.currentUserEntity().getId();
        SchoolProgram program = requireProgram(id);
        return toDetail(program, favoriteIds(userId).contains(id));
    }

    public List<ProgramDetail> compare(Collection<Long> rawIds) {
        List<Long> ids = rawIds == null ? List.of() : rawIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (ids.size() < 2 || ids.size() > 4) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "请选择 2–4 个院校专业进行对比");
        }
        Long userId = authService.currentUserEntity().getId();
        Set<Long> favoriteIds = favoriteIds(userId);
        List<ProgramDetail> result = new ArrayList<>();
        for (Long id : ids) {
            SchoolProgram program = requireProgram(id);
            result.add(toDetail(program, favoriteIds.contains(id)));
        }
        return result;
    }

    public List<ProgramCard> favorites() {
        Long userId = authService.currentUserEntity().getId();
        List<ProgramFavorite> favorites = favoriteMapper.selectList(
                new LambdaQueryWrapper<ProgramFavorite>()
                        .eq(ProgramFavorite::getUserId, userId)
                        .orderByDesc(ProgramFavorite::getCreatedAt)
        );
        if (favorites.isEmpty()) {
            return List.of();
        }
        Set<Long> ids = favorites.stream().map(ProgramFavorite::getProgramId).collect(Collectors.toSet());
        Map<Long, School> schoolMap = schoolMapper.selectList(null).stream()
                .collect(Collectors.toMap(School::getId, s -> s, (a, b) -> a));
        Map<Long, List<AdmissionStat>> statsByProgram = loadStatsByProgram();
        List<ProgramCard> cards = new ArrayList<>();
        for (Long id : ids) {
            SchoolProgram program = programMapper.selectById(id);
            if (program == null) {
                continue;
            }
            School school = schoolMap.get(program.getSchoolId());
            if (school == null) {
                continue;
            }
            AdmissionStat selected = selectStat(statsByProgram.getOrDefault(id, List.of()), null);
            cards.add(toCard(program, school, selected, true));
        }
        cards.sort(Comparator.comparing(ProgramCard::schoolId).thenComparing(ProgramCard::id));
        return cards;
    }

    @Transactional
    public boolean setFavorite(Long id, boolean favorite) {
        Long userId = authService.currentUserEntity().getId();
        requireProgram(id);
        ProgramFavorite existing = favoriteMapper.selectOne(
                new LambdaQueryWrapper<ProgramFavorite>()
                        .eq(ProgramFavorite::getUserId, userId)
                        .eq(ProgramFavorite::getProgramId, id)
        );
        if (favorite && existing == null) {
            ProgramFavorite row = new ProgramFavorite();
            row.setUserId(userId);
            row.setProgramId(id);
            row.setCreatedAt(LocalDateTime.now());
            favoriteMapper.insert(row);
        } else if (!favorite && existing != null) {
            favoriteMapper.deleteById(existing.getId());
        }
        return favorite;
    }

    public List<NotificationItem> notifications() {
        Long userId = authService.currentUserEntity().getId();
        List<UserNotification> rows = notificationMapper.selectList(
                new LambdaQueryWrapper<UserNotification>()
                        .eq(UserNotification::getUserId, userId)
                        .orderByDesc(UserNotification::getCreatedAt)
                        .orderByDesc(UserNotification::getId)
        );
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<Long, SchoolProgram> programMap = programMapper.selectList(null).stream()
                .collect(Collectors.toMap(SchoolProgram::getId, p -> p, (a, b) -> a));
        Map<Long, School> schoolMap = schoolMapper.selectList(null).stream()
                .collect(Collectors.toMap(School::getId, s -> s, (a, b) -> a));
        List<NotificationItem> result = new ArrayList<>();
        for (UserNotification row : rows) {
            SchoolProgram program = row.getRelatedProgramId() == null ? null : programMap.get(row.getRelatedProgramId());
            School school = program == null ? null : schoolMap.get(program.getSchoolId());
            result.add(new NotificationItem(
                    row.getId(), row.getType(), row.getTitle(), row.getContent(),
                    row.getRelatedProgramId(),
                    program == null ? null : program.getMajorName(),
                    school == null ? null : school.getName(),
                    Integer.valueOf(1).equals(row.getIsRead()),
                    row.getCreatedAt()
            ));
        }
        return result;
    }

    public long unreadCount() {
        Long userId = authService.currentUserEntity().getId();
        return notificationMapper.selectCount(
                new LambdaQueryWrapper<UserNotification>()
                        .eq(UserNotification::getUserId, userId)
                        .eq(UserNotification::getIsRead, 0)
        );
    }

    public void markRead(Long notificationId) {
        Long userId = authService.currentUserEntity().getId();
        UserNotification row = notificationMapper.selectById(notificationId);
        if (row == null || !userId.equals(row.getUserId())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "提醒不存在");
        }
        if (!Integer.valueOf(1).equals(row.getIsRead())) {
            notificationMapper.update(
                    null,
                    new LambdaUpdateWrapper<UserNotification>()
                            .eq(UserNotification::getId, notificationId)
                            .set(UserNotification::getIsRead, 1)
            );
        }
    }

    public void markAllRead() {
        Long userId = authService.currentUserEntity().getId();
        notificationMapper.update(
                null,
                new LambdaUpdateWrapper<UserNotification>()
                        .eq(UserNotification::getUserId, userId)
                        .eq(UserNotification::getIsRead, 0)
                        .set(UserNotification::getIsRead, 1)
        );
    }

    /**
     * 管理端更新招生目录/考试科目/参考书等，写变更日志并通知收藏用户。
     */
    @Transactional
    public ProgramDetail adminUpdateProgram(Long id, ProgramUpdateRequest request) {
        requireAdmin();
        SchoolProgram program = requireProgram(id);
        List<String> changes = new ArrayList<>();

        if (request.collegeName() != null) {
            String value = requiredText(request.collegeName(), "学院名称不能为空");
            if (!Objects.equals(value, program.getCollegeName())) {
                program.setCollegeName(value);
                changes.add("学院名称");
                log(program.getId(), "招生目录", "学院名称更新", null, value);
            }
        }
        if (request.majorCode() != null) {
            String value = requiredText(request.majorCode(), "专业代码不能为空");
            if (!Objects.equals(value, program.getMajorCode())) {
                program.setMajorCode(value);
                changes.add("专业代码");
                log(program.getId(), "招生目录", "专业代码更新", null, value);
            }
        }
        if (request.majorName() != null) {
            String value = requiredText(request.majorName(), "专业名称不能为空");
            if (!Objects.equals(value, program.getMajorName())) {
                program.setMajorName(value);
                changes.add("专业名称");
                log(program.getId(), "招生目录", "专业名称更新", null, value);
            }
        }
        if (request.category() != null) {
            String value = requiredText(request.category(), "专业门类不能为空");
            if (!Objects.equals(value, program.getCategory())) {
                program.setCategory(value);
                changes.add("专业门类");
                log(program.getId(), "招生目录", "专业门类更新", null, value);
            }
        }
        if (request.degreeType() != null) {
            String value = requiredText(request.degreeType(), "学位类型不能为空");
            if (!Objects.equals(value, program.getDegreeType())) {
                program.setDegreeType(value);
                changes.add("学位类型");
                log(program.getId(), "招生目录", "学位类型更新", null, value);
            }
        }
        if (request.studyMode() != null) {
            String value = requiredText(request.studyMode(), "学习方式不能为空");
            if (!Objects.equals(value, program.getStudyMode())) {
                program.setStudyMode(value);
                changes.add("学习方式");
                log(program.getId(), "招生目录", "学习方式更新", null, value);
            }
        }
        if (request.examSubjects() != null) {
            String value = String.join("|", cleanList(request.examSubjects()));
            if (value.isBlank()) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "考试科目不能为空");
            }
            if (!Objects.equals(value, program.getExamSubjects())) {
                String old = program.getExamSubjects();
                program.setExamSubjects(value);
                changes.add("考试科目");
                log(program.getId(), "考试科目", "考试科目更新", old, value);
            }
        }
        if (request.referenceBooks() != null) {
            String value = String.join("\n", cleanList(request.referenceBooks()));
            if (!Objects.equals(value, program.getReferenceBooks())) {
                String old = program.getReferenceBooks();
                program.setReferenceBooks(value);
                changes.add("参考书目");
                log(program.getId(), "参考书目", "参考书目更新", old, value);
            }
        }
        if (request.tuition() != null) {
            String value = trimToNull(request.tuition());
            if (!Objects.equals(value, program.getTuition())) {
                program.setTuition(value);
                changes.add("学费");
                log(program.getId(), "招生目录", "学费更新", null, value);
            }
        }
        if (request.duration() != null) {
            String value = trimToNull(request.duration());
            if (!Objects.equals(value, program.getDuration())) {
                program.setDuration(value);
                changes.add("学制");
                log(program.getId(), "招生目录", "学制更新", null, value);
            }
        }
        if (request.campus() != null) {
            String value = trimToNull(request.campus());
            if (!Objects.equals(value, program.getCampus())) {
                program.setCampus(value);
                changes.add("校区");
                log(program.getId(), "招生目录", "校区更新", null, value);
            }
        }
        if (request.sourceName() != null) {
            String value = trimToNull(request.sourceName());
            if (!Objects.equals(value, program.getSourceName())) {
                program.setSourceName(value == null ? DEFAULT_SOURCE : value);
                changes.add("数据来源");
            }
        }
        if (request.sourceUrl() != null) {
            String value = trimToNull(request.sourceUrl());
            if (!Objects.equals(value, program.getSourceUrl())) {
                program.setSourceUrl(value);
                changes.add("来源链接");
            }
        }
        if (request.dataNote() != null) {
            String value = trimToNull(request.dataNote());
            if (!Objects.equals(value, program.getDataNote())) {
                program.setDataNote(value);
                changes.add("数据说明");
            }
        }
        if (changes.isEmpty()) {
            return toDetail(program, favoriteIds(authService.currentUserEntity().getId()).contains(id));
        }
        program.setUpdatedAt(LocalDateTime.now());
        programMapper.updateById(program);
        notifyFavorites(program, "你收藏的专业数据有更新",
                "「" + schoolName(program) + " · " + program.getMajorName() + "」的"
                        + String.join("、", changes) + "已更新，请查看最新信息。");
        return toDetail(program, favoriteIds(authService.currentUserEntity().getId()).contains(id));
    }

    /**
     * 管理端新增/更新某年度的招生录取统计，写变更日志并通知收藏用户。
     */
    @Transactional
    public ProgramDetail adminUpsertStat(Long id, StatUpsertRequest request) {
        requireAdmin();
        SchoolProgram program = requireProgram(id);
        if (request.year() == null || request.year() < 2020 || request.year() > 2100) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "统计年份不正确");
        }
        AdmissionStat existing = statMapper.selectOne(
                new LambdaQueryWrapper<AdmissionStat>()
                        .eq(AdmissionStat::getProgramId, id)
                        .eq(AdmissionStat::getStatYear, request.year())
        );
        LocalDateTime now = LocalDateTime.now();
        List<String> changes = new ArrayList<>();
        if (existing == null) {
            AdmissionStat row = new AdmissionStat();
            row.setProgramId(id);
            row.setStatYear(request.year());
            row.setEnrollmentCount(request.enrollmentCount());
            row.setRecommendedExemptCount(request.recommendedExemptCount());
            row.setReexamLine(request.reexamLine());
            row.setAdmissionMinScore(request.admissionMinScore());
            row.setAdmissionAvgScore(request.admissionAvgScore());
            row.setApplicationAdmitRatio(request.applicationAdmitRatio());
            row.setSourceName(trimToNull(request.sourceName()) == null ? "管理员维护" : request.sourceName().trim());
            row.setSourceUrl(trimToNull(request.sourceUrl()));
            row.setNote(trimToNull(request.note()));
            row.setUpdatedAt(now);
            statMapper.insert(row);
            log(id, "招生数据", "新增 " + request.year() + " 年招生数据", null, null);
            notifyFavorites(program, "你收藏的专业新增了招生数据",
                    "「" + schoolName(program) + " · " + program.getMajorName() + "」新增了 "
                            + request.year() + " 年招生录取数据，请查看最新信息。");
            touchProgram(program, now);
            return toDetail(program, favoriteIds(authService.currentUserEntity().getId()).contains(id));
        }

        changes.addAll(updateStatFields(existing, request, id));
        if (changes.isEmpty()) {
            return toDetail(program, favoriteIds(authService.currentUserEntity().getId()).contains(id));
        }
        existing.setUpdatedAt(now);
        statMapper.updateById(existing);
        notifyFavorites(program, "你收藏的专业数据有更新",
                "「" + schoolName(program) + " · " + program.getMajorName() + "」"
                        + request.year() + " 年招生数据的" + String.join("、", changes) + "已更新。");
        touchProgram(program, now);
        return toDetail(program, favoriteIds(authService.currentUserEntity().getId()).contains(id));
    }

    private List<String> updateStatFields(AdmissionStat row, StatUpsertRequest request, Long programId) {
        List<String> changed = new ArrayList<>();
        if (!Objects.equals(row.getEnrollmentCount(), request.enrollmentCount())) {
            Integer oldValue = row.getEnrollmentCount();
            row.setEnrollmentCount(request.enrollmentCount());
            changed.add("招生人数");
            log(programId, "招生数据", "招生人数更新", String.valueOf(oldValue), String.valueOf(request.enrollmentCount()));
        }
        if (!Objects.equals(row.getRecommendedExemptCount(), request.recommendedExemptCount())) {
            row.setRecommendedExemptCount(request.recommendedExemptCount());
            changed.add("推免人数");
            log(programId, "招生数据", "推免人数更新", null, String.valueOf(request.recommendedExemptCount()));
        }
        if (!Objects.equals(row.getReexamLine(), request.reexamLine())) {
            Integer oldValue = row.getReexamLine();
            row.setReexamLine(request.reexamLine());
            changed.add("复试线");
            log(programId, "分数线", "复试线更新", String.valueOf(oldValue), String.valueOf(request.reexamLine()));
        }
        if (!Objects.equals(row.getAdmissionMinScore(), request.admissionMinScore())) {
            row.setAdmissionMinScore(request.admissionMinScore());
            changed.add("录取最低分");
            log(programId, "分数线", "录取最低分更新", null, String.valueOf(request.admissionMinScore()));
        }
        if (!Objects.equals(row.getAdmissionAvgScore(), request.admissionAvgScore())) {
            row.setAdmissionAvgScore(request.admissionAvgScore());
            changed.add("录取平均分");
            log(programId, "分数线", "录取平均分更新", null, String.valueOf(request.admissionAvgScore()));
        }
        if (!Objects.equals(row.getApplicationAdmitRatio(), request.applicationAdmitRatio())) {
            row.setApplicationAdmitRatio(request.applicationAdmitRatio());
            changed.add("报录比");
            log(programId, "招生数据", "报录比更新", null, String.valueOf(request.applicationAdmitRatio()));
        }
        String sourceName = trimToNull(request.sourceName());
        if (sourceName != null && !Objects.equals(row.getSourceName(), sourceName)) {
            row.setSourceName(sourceName);
            changed.add("数据来源");
        }
        String sourceUrl = trimToNull(request.sourceUrl());
        if (!Objects.equals(row.getSourceUrl(), sourceUrl)) {
            row.setSourceUrl(sourceUrl);
            changed.add("来源链接");
        }
        String note = trimToNull(request.note());
        if (!Objects.equals(row.getNote(), note)) {
            row.setNote(note);
            changed.add("统计说明");
        }
        return changed;
    }

    private void touchProgram(SchoolProgram program, LocalDateTime now) {
        program.setUpdatedAt(now);
        programMapper.update(
                null,
                new LambdaUpdateWrapper<SchoolProgram>()
                        .eq(SchoolProgram::getId, program.getId())
                        .set(SchoolProgram::getUpdatedAt, now)
        );
    }

    private void notifyFavorites(SchoolProgram program, String title, String content) {
        List<ProgramFavorite> favorites = favoriteMapper.selectList(
                new LambdaQueryWrapper<ProgramFavorite>().eq(ProgramFavorite::getProgramId, program.getId())
        );
        Set<Long> userIds = favorites.stream().map(ProgramFavorite::getUserId).collect(Collectors.toSet());
        LocalDateTime now = LocalDateTime.now();
        for (Long userId : userIds) {
            UserNotification notification = new UserNotification();
            notification.setUserId(userId);
            notification.setType("DATA_UPDATE");
            notification.setTitle(title);
            notification.setContent(content.length() > 480 ? content.substring(0, 480) + "…" : content);
            notification.setRelatedProgramId(program.getId());
            notification.setIsRead(0);
            notification.setCreatedAt(now);
            notificationMapper.insert(notification);
        }
    }

    private String schoolName(SchoolProgram program) {
        School school = schoolMapper.selectById(program.getSchoolId());
        return school == null ? "目标院校" : school.getName();
    }

    private void log(Long programId, String type, String summary, String oldValue, String newValue) {
        ProgramChangeLog row = new ProgramChangeLog();
        row.setProgramId(programId);
        row.setChangeType(type);
        row.setSummary(summary);
        row.setOldValue(oldValue);
        row.setNewValue(newValue);
        row.setCreatedAt(LocalDateTime.now());
        changeLogMapper.insert(row);
    }

    private void requireAdmin() {
        if (!"ADMIN".equals(authService.currentUserEntity().getRole())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "仅平台管理员可以维护院校数据");
        }
    }

    private SchoolProgram requireProgram(Long id) {
        SchoolProgram program = id == null ? null : programMapper.selectById(id);
        if (program == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "院校专业不存在");
        }
        return program;
    }

    private ProgramDetail toDetail(SchoolProgram program, boolean favorite) {
        School school = schoolMapper.selectById(program.getSchoolId());
        if (school == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "院校不存在");
        }
        List<AdmissionStat> stats = statMapper.selectList(
                new LambdaQueryWrapper<AdmissionStat>()
                        .eq(AdmissionStat::getProgramId, program.getId())
                        .orderByAsc(AdmissionStat::getStatYear)
        );
        return new ProgramDetail(
                program.getId(),
                toSchoolInfo(school),
                program.getCollegeName(),
                program.getMajorCode(),
                program.getMajorName(),
                program.getCategory(),
                program.getDegreeType(),
                program.getStudyMode(),
                split(program.getExamSubjects(), "\\|"),
                split(program.getReferenceBooks(), "\\r?\\n"),
                program.getTuition(),
                program.getDuration(),
                program.getCampus(),
                program.getSourceName() == null ? DEFAULT_SOURCE : program.getSourceName(),
                program.getSourceUrl(),
                program.getDataNote(),
                program.getCreatedAt(),
                program.getUpdatedAt(),
                stats.stream().map(this::toStatInfo).toList(),
                favorite
        );
    }

    private ProgramCard toCard(SchoolProgram program, School school, AdmissionStat stat, boolean favorite) {
        return new ProgramCard(
                program.getId(),
                school.getId(),
                school.getName(),
                school.getProvince(),
                school.getCity(),
                parseTags(school.getTags()),
                program.getCollegeName(),
                program.getMajorCode(),
                program.getMajorName(),
                program.getCategory(),
                program.getDegreeType(),
                program.getStudyMode(),
                split(program.getExamSubjects(), "\\|"),
                program.getTuition(),
                program.getDuration(),
                program.getCampus(),
                stat == null ? null : stat.getStatYear(),
                stat == null ? null : stat.getReexamLine(),
                stat == null ? null : stat.getAdmissionMinScore(),
                stat == null ? null : stat.getAdmissionAvgScore(),
                stat == null ? null : stat.getApplicationAdmitRatio(),
                stat == null ? null : stat.getEnrollmentCount(),
                stat == null ? null : stat.getRecommendedExemptCount(),
                stat == null ? DEFAULT_SOURCE : stat.getSourceName(),
                program.getDataNote(),
                favorite
        );
    }

    private SchoolInfo toSchoolInfo(School school) {
        return new SchoolInfo(
                school.getId(), school.getName(), school.getCode(),
                school.getProvince(), school.getCity(), parseTags(school.getTags()),
                school.getSchoolType(), school.getWebsite()
        );
    }

    private StatInfo toStatInfo(AdmissionStat stat) {
        return new StatInfo(
                stat.getStatYear(), stat.getEnrollmentCount(), stat.getRecommendedExemptCount(),
                stat.getReexamLine(), stat.getAdmissionMinScore(), stat.getAdmissionAvgScore(),
                stat.getApplicationAdmitRatio(), stat.getSourceName(), stat.getSourceUrl(),
                stat.getNote(), stat.getUpdatedAt()
        );
    }

    private Map<Long, List<AdmissionStat>> loadStatsByProgram() {
        Map<Long, List<AdmissionStat>> map = new HashMap<>();
        for (AdmissionStat stat : statMapper.selectList(null)) {
            map.computeIfAbsent(stat.getProgramId(), key -> new ArrayList<>()).add(stat);
        }
        return map;
    }

    private AdmissionStat selectStat(List<AdmissionStat> stats, Integer year) {
        if (year != null) {
            return stats.stream()
                    .filter(stat -> year.equals(stat.getStatYear()))
                    .findFirst()
                    .orElse(null);
        }
        return stats.stream()
                .max(Comparator.comparing(AdmissionStat::getStatYear))
                .orElse(null);
    }

    private Set<Long> favoriteIds(Long userId) {
        return favoriteMapper.selectList(
                        new LambdaQueryWrapper<ProgramFavorite>().eq(ProgramFavorite::getUserId, userId)
                ).stream()
                .map(ProgramFavorite::getProgramId)
                .collect(Collectors.toSet());
    }

    private boolean matchesText(String keywordNorm, School school, SchoolProgram program) {
        if (keywordNorm == null) {
            return true;
        }
        return StreamContains.any(keywordNorm,
                school.getName(), school.getProvince(), school.getCity(),
                program.getCollegeName(), program.getMajorCode(), program.getMajorName(),
                program.getExamSubjects(), program.getReferenceBooks());
    }

    private List<String> parseTags(String tags) {
        List<String> parsed = split(tags, ",");
        return parsed.isEmpty() ? List.of("普通本科") : parsed;
    }

    private List<String> split(String value, String regex) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split(regex))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private List<String> cleanList(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private String lower(String value) {
        return value == null || value.isBlank() ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    private boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String requiredText(String value, String message) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, message);
        }
        return trimmed;
    }

    /** Collections/strings helper to avoid null in keyword matching. */
    private static final class StreamContains {
        private StreamContains() {
        }

        static boolean any(String needle, String... haystacks) {
            for (String haystack : haystacks) {
                if (haystack != null && haystack.toLowerCase(Locale.ROOT).contains(needle)) {
                    return true;
                }
            }
            return false;
        }
    }
}

package com.kaoyan.school;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kaoyan.school.mapper.AdmissionStatMapper;
import com.kaoyan.school.mapper.SchoolMapper;
import com.kaoyan.school.mapper.SchoolProgramMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 首次启动时导入院校、专业与历年招生统计的演示数据。
 * 仅在 school 表为空且 app.data.seed-schools=true 时执行，不会覆盖用户/管理员已经修改的数据。
 */
@Component
public class SchoolDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SchoolDataSeeder.class);

    private final SchoolMapper schoolMapper;
    private final SchoolProgramMapper programMapper;
    private final AdmissionStatMapper statMapper;
    private final ObjectMapper objectMapper;
    private final boolean seedEnabled;

    public SchoolDataSeeder(
            SchoolMapper schoolMapper,
            SchoolProgramMapper programMapper,
            AdmissionStatMapper statMapper,
            ObjectMapper objectMapper,
            @Value("${app.data.seed-schools:true}") boolean seedEnabled
    ) {
        this.schoolMapper = schoolMapper;
        this.programMapper = programMapper;
        this.statMapper = statMapper;
        this.objectMapper = objectMapper;
        this.seedEnabled = seedEnabled;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (!seedEnabled) {
            return;
        }
        if (schoolMapper.selectCount(null) > 0) {
            log.info("School seed skipped: school table already has data");
            return;
        }

        ClassPathResource resource = new ClassPathResource("school-seed.json");
        try (InputStream input = resource.getInputStream()) {
            JsonNode root = objectMapper.readTree(input);
            JsonNode schools = root.path("schools");
            int schoolCount = 0;
            int programCount = 0;
            int statCount = 0;
            LocalDateTime now = LocalDateTime.now();

            for (JsonNode schoolNode : schools) {
                School school = new School();
                school.setName(text(schoolNode, "name"));
                school.setCode(text(schoolNode, "code"));
                school.setProvince(text(schoolNode, "province"));
                school.setCity(text(schoolNode, "city"));
                school.setTags(text(schoolNode, "tags"));
                school.setSchoolType(text(schoolNode, "schoolType"));
                school.setWebsite(text(schoolNode, "website"));
                schoolMapper.insert(school);
                schoolCount++;

                for (JsonNode programNode : schoolNode.path("programs")) {
                    SchoolProgram program = new SchoolProgram();
                    program.setSchoolId(school.getId());
                    program.setCollegeName(text(programNode, "collegeName"));
                    program.setMajorCode(text(programNode, "majorCode"));
                    program.setMajorName(text(programNode, "majorName"));
                    program.setCategory(text(programNode, "category"));
                    program.setDegreeType(text(programNode, "degreeType"));
                    program.setStudyMode(text(programNode, "studyMode"));
                    program.setExamSubjects(joinArray(programNode.path("examSubjects"), "|"));
                    program.setReferenceBooks(joinArray(programNode.path("referenceBooks"), "\n"));
                    program.setTuition(text(programNode, "tuition"));
                    program.setDuration(text(programNode, "duration"));
                    program.setCampus(text(programNode, "campus"));
                    program.setSourceName(text(programNode, "sourceName"));
                    program.setSourceUrl(text(programNode, "sourceUrl"));
                    program.setDataNote(text(programNode, "dataNote"));
                    program.setCreatedAt(now);
                    program.setUpdatedAt(now);
                    programMapper.insert(program);
                    programCount++;

                    for (JsonNode statNode : programNode.path("stats")) {
                        AdmissionStat stat = new AdmissionStat();
                        stat.setProgramId(program.getId());
                        stat.setStatYear(integer(statNode, "statYear"));
                        stat.setEnrollmentCount(integer(statNode, "enrollmentCount"));
                        stat.setRecommendedExemptCount(integer(statNode, "recommendedExemptCount"));
                        stat.setReexamLine(integer(statNode, "reexamLine"));
                        stat.setAdmissionMinScore(integer(statNode, "admissionMinScore"));
                        stat.setAdmissionAvgScore(decimal(statNode, "admissionAvgScore"));
                        stat.setApplicationAdmitRatio(decimal(statNode, "applicationAdmitRatio"));
                        stat.setSourceName(text(statNode, "sourceName"));
                        stat.setSourceUrl(text(statNode, "sourceUrl"));
                        stat.setNote(text(statNode, "note"));
                        stat.setUpdatedAt(now);
                        statMapper.insert(stat);
                        statCount++;
                    }
                }
            }
            log.info("School seed imported: {} schools, {} programs, {} stats", schoolCount, programCount, statCount);
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static Integer integer(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asInt();
    }

    private static BigDecimal decimal(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        return value.isNumber() ? value.decimalValue() : new BigDecimal(value.asText());
    }

    private static String joinArray(JsonNode array, String delimiter) {
        if (array == null || !array.isArray()) {
            return "";
        }
        List<String> values = new ArrayList<>();
        array.forEach(item -> values.add(item.asText()));
        return String.join(delimiter, values);
    }
}

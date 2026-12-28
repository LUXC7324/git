package com.kaoyan.school;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("school_program")
public class SchoolProgram {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long schoolId;
    private String collegeName;
    private String majorCode;
    private String majorName;
    private String category;
    private String degreeType;
    private String studyMode;
    private String examSubjects;
    private String referenceBooks;
    private String tuition;
    private String duration;
    private String campus;
    private String sourceName;
    private String sourceUrl;
    private String dataNote;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

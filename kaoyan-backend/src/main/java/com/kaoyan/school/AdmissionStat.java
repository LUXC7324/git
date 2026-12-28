package com.kaoyan.school;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("admission_stat")
public class AdmissionStat {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long programId;
    private Integer statYear;
    private Integer enrollmentCount;
    private Integer recommendedExemptCount;
    private Integer reexamLine;
    private Integer admissionMinScore;
    private BigDecimal admissionAvgScore;
    private BigDecimal applicationAdmitRatio;
    private String sourceName;
    private String sourceUrl;
    private String note;
    private LocalDateTime updatedAt;
}

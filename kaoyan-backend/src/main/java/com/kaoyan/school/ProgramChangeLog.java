package com.kaoyan.school;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("program_change_log")
public class ProgramChangeLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long programId;
    private String changeType;
    private String summary;
    private String oldValue;
    private String newValue;
    private LocalDateTime createdAt;
}

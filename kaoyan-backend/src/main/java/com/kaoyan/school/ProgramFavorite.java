package com.kaoyan.school;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("program_favorite")
public class ProgramFavorite {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long programId;
    private LocalDateTime createdAt;
}

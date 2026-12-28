package com.kaoyan.school;

import com.kaoyan.common.ApiResponse;
import com.kaoyan.school.dto.ProgramDtos.ProgramDetail;
import com.kaoyan.school.dto.ProgramDtos.ProgramUpdateRequest;
import com.kaoyan.school.dto.ProgramDtos.StatUpsertRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端维护接口。当前项目还没有独立管理端 Web 页面，
 * 先提供接口，后续管理员端页面直接复用；服务层会校验 ADMIN 角色。
 */
@RestController
@RequestMapping("/api/admin/programs")
public class AdminProgramController {

    private final ProgramService programService;

    public AdminProgramController(ProgramService programService) {
        this.programService = programService;
    }

    @PutMapping("/{id}")
    public ApiResponse<ProgramDetail> updateProgram(
            @PathVariable Long id,
            @RequestBody ProgramUpdateRequest request
    ) {
        return ApiResponse.ok(programService.adminUpdateProgram(id, request));
    }

    @PutMapping("/{id}/stats")
    public ApiResponse<ProgramDetail> upsertStat(
            @PathVariable Long id,
            @Valid @RequestBody StatUpsertRequest request
    ) {
        return ApiResponse.ok(programService.adminUpsertStat(id, request));
    }
}

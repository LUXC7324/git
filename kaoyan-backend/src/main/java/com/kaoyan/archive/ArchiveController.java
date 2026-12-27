package com.kaoyan.archive;

import com.kaoyan.archive.dto.AdmissionGoalRequest;
import com.kaoyan.archive.dto.ArchiveOverviewVO;
import com.kaoyan.archive.dto.ExamProfileRequest;
import com.kaoyan.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/archive")
public class ArchiveController {

    private final ArchiveService archiveService;

    public ArchiveController(ArchiveService archiveService) {
        this.archiveService = archiveService;
    }

    @GetMapping
    public ApiResponse<ArchiveOverviewVO> overview() {
        return ApiResponse.ok(archiveService.overview());
    }

    @PutMapping("/profile")
    public ApiResponse<ArchiveOverviewVO> saveProfile(@Valid @RequestBody ExamProfileRequest request) {
        return ApiResponse.ok(archiveService.saveProfile(request));
    }

    @PutMapping("/goal")
    public ApiResponse<ArchiveOverviewVO> saveGoal(@Valid @RequestBody AdmissionGoalRequest request) {
        return ApiResponse.ok(archiveService.saveGoal(request));
    }
}

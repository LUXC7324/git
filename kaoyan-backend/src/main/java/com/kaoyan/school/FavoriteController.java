package com.kaoyan.school;

import com.kaoyan.common.ApiResponse;
import com.kaoyan.school.dto.ProgramDtos.ProgramCard;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    private final ProgramService programService;

    public FavoriteController(ProgramService programService) {
        this.programService = programService;
    }

    @GetMapping
    public ApiResponse<List<ProgramCard>> list() {
        return ApiResponse.ok(programService.favorites());
    }
}

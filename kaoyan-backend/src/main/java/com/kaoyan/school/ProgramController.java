package com.kaoyan.school;

import com.kaoyan.common.ApiResponse;
import com.kaoyan.common.BusinessException;
import com.kaoyan.school.dto.ProgramDtos.FilterOptions;
import com.kaoyan.school.dto.ProgramDtos.PageResult;
import com.kaoyan.school.dto.ProgramDtos.ProgramCard;
import com.kaoyan.school.dto.ProgramDtos.ProgramDetail;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/programs")
public class ProgramController {

    private final ProgramService programService;

    public ProgramController(ProgramService programService) {
        this.programService = programService;
    }

    @GetMapping
    public ApiResponse<PageResult<ProgramCard>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String province,
            @RequestParam(required = false) String schoolTag,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String degreeType,
            @RequestParam(required = false) String studyMode,
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) Integer year,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "6") int size
    ) {
        return ApiResponse.ok(programService.search(
                keyword, province, schoolTag, category, degreeType, studyMode, subject, year, page, size
        ));
    }

    @GetMapping("/filters")
    public ApiResponse<FilterOptions> filters() {
        return ApiResponse.ok(programService.filters());
    }

    @GetMapping("/compare")
    public ApiResponse<List<ProgramDetail>> compare(@RequestParam(required = false) String ids) {
        List<Long> parsed = new ArrayList<>();
        if (ids != null && !ids.isBlank()) {
            for (String part : ids.split(",")) {
                String text = part.trim();
                if (text.isEmpty()) {
                    continue;
                }
                try {
                    parsed.add(Long.parseLong(text));
                } catch (NumberFormatException ex) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "对比项编号格式不正确");
                }
            }
        }
        return ApiResponse.ok(programService.compare(parsed));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProgramDetail> detail(@PathVariable Long id) {
        return ApiResponse.ok(programService.detail(id));
    }

    @PostMapping("/{id}/favorite")
    public ApiResponse<Boolean> addFavorite(@PathVariable Long id) {
        return ApiResponse.ok(programService.setFavorite(id, true));
    }

    @DeleteMapping("/{id}/favorite")
    public ApiResponse<Boolean> removeFavorite(@PathVariable Long id) {
        return ApiResponse.ok(programService.setFavorite(id, false));
    }
}

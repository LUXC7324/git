package com.kaoyan.school;

import com.kaoyan.common.ApiResponse;
import com.kaoyan.school.dto.ProgramDtos.NotificationItem;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final ProgramService programService;

    public NotificationController(ProgramService programService) {
        this.programService = programService;
    }

    @GetMapping
    public ApiResponse<List<NotificationItem>> list() {
        return ApiResponse.ok(programService.notifications());
    }

    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Long>> unreadCount() {
        return ApiResponse.ok(Map.of("count", programService.unreadCount()));
    }

    @PostMapping("/{id}/read")
    public ApiResponse<Void> markRead(@PathVariable Long id) {
        programService.markRead(id);
        return ApiResponse.ok();
    }

    @PostMapping("/read-all")
    public ApiResponse<Void> markAllRead() {
        programService.markAllRead();
        return ApiResponse.ok();
    }
}

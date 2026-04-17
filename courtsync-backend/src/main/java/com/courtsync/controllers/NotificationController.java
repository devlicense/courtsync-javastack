package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.exceptions.NotFoundException;
import com.courtsync.models.Notification;
import com.courtsync.repositories.NotificationRepository;
import com.courtsync.security.RoleGuard;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository notificationRepository;
    private final MongoTemplate mongoTemplate;
    private final RoleGuard roleGuard;

    public NotificationController(NotificationRepository notificationRepository,
                                  MongoTemplate mongoTemplate,
                                  RoleGuard roleGuard) {
        this.notificationRepository = notificationRepository;
        this.mongoTemplate = mongoTemplate;
        this.roleGuard = roleGuard;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> list(@RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int limit,
                                                 @RequestParam(required = false) Boolean unreadOnly) {
        String userId = roleGuard.currentUserId();
        PageRequest pr = PageRequest.of(Math.max(0, page - 1), limit, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Notification> pageResult = Boolean.TRUE.equals(unreadOnly)
            ? notificationRepository.findByUserAndIsRead(userId, false, pr)
            : notificationRepository.findByUser(userId, pr);

        long unreadCount = notificationRepository.countByUserAndIsRead(userId, false);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("notifications", pageResult.getContent());
        out.put("unreadCount", unreadCount);
        out.put("pagination", Map.of("page", page, "limit", limit, "total", pageResult.getTotalElements()));
        return ApiResponse.ok(out);
    }

    @PutMapping("/{id}/read")
    public ApiResponse<Map<String, Object>> markRead(@PathVariable String id) {
        String userId = roleGuard.currentUserId();
        Notification n = notificationRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Notification not found"));
        if (!userId.equals(n.getUser())) throw new NotFoundException("Notification not found");
        n.setIsRead(true);
        return ApiResponse.ok(Map.of("notification", notificationRepository.save(n)));
    }

    @PutMapping("/read-all")
    public ApiResponse<Object> readAll() {
        String userId = roleGuard.currentUserId();
        mongoTemplate.updateMulti(
            new Query(Criteria.where("user").is(userId).and("isRead").is(false)),
            new Update().set("isRead", true),
            Notification.class);
        return ApiResponse.message("All notifications marked as read");
    }
}

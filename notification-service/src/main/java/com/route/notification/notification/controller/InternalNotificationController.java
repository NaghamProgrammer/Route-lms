package com.route.notification.notification.controller;

import com.route.notification.notification.dto.NotificationEvent;
import com.route.notification.notification.dto.NotificationResponse;
import com.route.notification.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/notifications")
@RequiredArgsConstructor
@Tag(name = "Internal")
public class InternalNotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "Receive an event from lms-service (needs the X-Internal-Key header)")
    @Parameter(name = "X-Internal-Key", in = ParameterIn.HEADER, required = true,
            description = "Secret shared between the two services")
    @SecurityRequirements
    @PostMapping
    public ResponseEntity<NotificationResponse> receive(@Valid @RequestBody NotificationEvent event) {
        return ResponseEntity.status(HttpStatus.CREATED).body(notificationService.create(event));
    }
}
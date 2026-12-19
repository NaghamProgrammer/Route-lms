package com.route.lms.certificate.controller;

import com.route.lms.certificate.dto.CertificateResponse;
import com.route.lms.certificate.dto.CertificateVerificationResponse;
import com.route.lms.certificate.service.CertificateService;
import com.route.lms.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/certificates")
@RequiredArgsConstructor
@Tag(name = "Certificates")
public class CertificateController {

    private final CertificateService certificateService;

    @Operation(summary = "Verify a certificate by its code (public)")
    @SecurityRequirements
    @GetMapping("/verify/{code}")
    public CertificateVerificationResponse verify(@PathVariable String code) {
        return certificateService.verify(code);
    }

    @Operation(summary = "My certificates, with their verification codes (STUDENT)")
    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/me")
    public List<CertificateResponse> mine(@AuthenticationPrincipal AuthUser user) {
        return certificateService.myCertificates(user);
    }
}
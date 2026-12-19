package com.route.lms.certificate.service;

import com.route.lms.certificate.dto.CertificateResponse;
import com.route.lms.certificate.dto.CertificateVerificationResponse;
import com.route.lms.certificate.repository.CertificateRepository;
import com.route.lms.common.exception.ApiException;
import com.route.lms.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CertificateService {

    private final CertificateRepository certificateRepository;

    @Transactional(readOnly = true)
    public CertificateVerificationResponse verify(String code) {
        return certificateRepository.findDetailsByVerificationCode(code.trim().toUpperCase())
                .map(CertificateVerificationResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CERTIFICATE_NOT_FOUND",
                        "No certificate matches this code"));
    }

    @Transactional(readOnly = true)
    public List<CertificateResponse> myCertificates(AuthUser currentUser) {
        return certificateRepository.findAllByStudentId(currentUser.id()).stream()
                .map(CertificateResponse::from)
                .toList();
    }
}
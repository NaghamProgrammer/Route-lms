package com.route.lms.certificate.repository;

import com.route.lms.certificate.entity.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    boolean existsByVerificationCode(String verificationCode);

    @Query("select c from Certificate c join fetch c.enrollment e join fetch e.student "
            + "join fetch e.cohort co join fetch co.course where c.verificationCode = :code")
    Optional<Certificate> findDetailsByVerificationCode(@Param("code") String code);

    @Query("select c from Certificate c join fetch c.enrollment e join fetch e.cohort co "
            + "join fetch co.course where e.student.id = :studentId order by c.issuedAt desc")
    List<Certificate> findAllByStudentId(@Param("studentId") Long studentId);
}
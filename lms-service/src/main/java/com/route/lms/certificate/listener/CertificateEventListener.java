package com.route.lms.certificate.listener;

import com.route.lms.certificate.event.CertificateIssuedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class CertificateEventListener {

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCertificateIssued(CertificateIssuedEvent event) {
        log.info("Certificate issued: id={} student={} ({}) course='{}' grade={} code={}",
                event.certificateId(), event.studentId(), event.studentName(), event.courseTitle(),
                event.finalGrade(), event.verificationCode());
    }
}
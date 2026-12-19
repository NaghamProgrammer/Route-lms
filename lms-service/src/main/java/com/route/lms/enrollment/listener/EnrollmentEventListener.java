package com.route.lms.enrollment.listener;

import com.route.lms.enrollment.event.EnrollmentConfirmedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class EnrollmentEventListener {

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onEnrollmentConfirmed(EnrollmentConfirmedEvent event) {
        log.info("Welcome {}! You are now enrolled in '{}' ({})",
                event.studentName(), event.courseTitle(), event.cohortName());
    }
}
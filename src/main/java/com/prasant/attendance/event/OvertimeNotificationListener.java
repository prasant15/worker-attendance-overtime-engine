package com.prasant.attendance.event;

import com.prasant.attendance.service.SmsNotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class OvertimeNotificationListener {
    private static final Logger log = LoggerFactory.getLogger(OvertimeNotificationListener.class);

    private final SmsNotificationService smsNotificationService;

    public OvertimeNotificationListener(SmsNotificationService smsNotificationService) {
        this.smsNotificationService = smsNotificationService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterSettlementCommit(OvertimeSettledEvent event) {
        try {
            smsNotificationService.sendSettlementSms(event);
        } catch (RuntimeException ex) {
            // Settlement has already committed. Notification failure should go to retry queue/log, not rollback data.
            log.error("SMS failed after settlement commit for worker {} month {}. Queue retry. Reason: {}",
                    event.workerId(), event.month(), ex.getMessage(), ex);
        }
    }
}

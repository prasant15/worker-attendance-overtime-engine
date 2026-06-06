package com.prasant.attendance.service;

import com.prasant.attendance.event.OvertimeSettledEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SmsNotificationService {
    private static final Logger log = LoggerFactory.getLogger(SmsNotificationService.class);

    public void sendSettlementSms(OvertimeSettledEvent event) {
        // Replace this log with Twilio/Gupshup/SNS later. Do not call it inside DB transactions.
        log.info("SMS queued to {}: Your {} overtime of ₹{} has been settled.",
                event.phone(), event.month(), event.totalAmount());
    }
}

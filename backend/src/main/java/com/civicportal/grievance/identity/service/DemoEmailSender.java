package com.civicportal.grievance.identity.service;
import java.time.*;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class DemoEmailSender implements EmailSender {
    private final JdbcClient jdbc;
    public DemoEmailSender(JdbcClient jdbc){this.jdbc=jdbc;}
    public void passwordReset(UUID userId,String recipient,String token,Instant expiry){
        jdbc.sql("delete from notification_outbox where expires_at<now() or (user_id=:id and kind='PASSWORD_RESET')").param("id",userId).update();
        jdbc.sql("insert into notification_outbox(user_id,recipient,kind,body,expires_at) values(:id,:email,'PASSWORD_RESET',:body,:expires)")
            .param("id",userId).param("email",recipient).param("body","/reset-password#token="+token)
            .param("expires",OffsetDateTime.ofInstant(expiry,ZoneOffset.UTC)).update();
    }
}

package com.TravelWebsite.GetAwayGuru.service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.slf4j.*;
@Service
public class WelcomeMail {
    private static final Logger log=LoggerFactory.getLogger(WelcomeMail.class);
    private final JavaMailSender sender; private final boolean enabled; private final String from;
    public WelcomeMail(JavaMailSender sender,@Value("${app.mail.enabled}") boolean enabled,@Value("${spring.mail.username}") String from){this.sender=sender;this.enabled=enabled;this.from=from;}
    public void send(String email,String username){if(!enabled)return;try{SimpleMailMessage msg=new SimpleMailMessage();msg.setFrom(from);msg.setTo(email);msg.setSubject("Welcome to Get Away Guru");msg.setText("Welcome, "+username+"! Your account is ready.");sender.send(msg);}catch(RuntimeException ex){log.warn("Welcome email could not be delivered");}}
}

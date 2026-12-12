package com.example.events.service;

import com.example.events.entity.AppUser;
import com.example.events.entity.Event;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {
    private static final Logger log=LoggerFactory.getLogger(EmailNotificationService.class);
    private final ObjectProvider<JavaMailSender> sender;private final boolean enabled;private final String from;
    public EmailNotificationService(ObjectProvider<JavaMailSender> sender,@Value("${app.email.enabled:false}") boolean enabled,@Value("${app.email.from:no-reply@gather.local}") String from){this.sender=sender;this.enabled=enabled;this.from=from;}
    public void registrationConfirmed(AppUser user,Event event){
        if(!enabled)return;JavaMailSender mail=sender.getIfAvailable();if(mail==null){log.warn("Email is enabled but no SMTP sender is configured");return;}
        try{SimpleMailMessage message=new SimpleMailMessage();message.setFrom(from);message.setTo(user.getEmail());message.setSubject("You're registered: "+event.getTitle());message.setText("Hi "+user.getName()+",\n\nYour place is confirmed for "+event.getTitle()+" on "+event.getStartsAt()+".\n\nSee you there,\nGather");mail.send(message);}
        catch(RuntimeException ex){log.warn("Registration email could not be sent for event {}",event.getId());}
    }
}

package com.example.AppStarter.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;

@Service
public class EmailService {

    @Value("${app.email.host}")
    private String host;

    @Value("${app.email.port}")
    private String port;

    @Value("${app.email.username}")
    private String username;

    @Value("${app.email.password}")
    private String password;

    public boolean sendEmail(String subject,String message,String to){


        Properties properties=System.getProperties();
        properties.put("mail.smtp.host",this.host);
        properties.put("mail.smtp.port",this.port);
        properties.put("mail.smtp.ssl.enable","true");
        properties.put("mail.smtp.auth","true");

        Session session=Session.getInstance(properties, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username,password);
            }
        });

        MimeMessage m=new MimeMessage(session);
        try {
          m.setFrom(new InternetAddress(username));
          m.addRecipient(Message.RecipientType.TO,new InternetAddress(to));
          m.setSubject(subject);
          m.setContent(message,"text/html");

            Transport.send(m);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }

    }
}

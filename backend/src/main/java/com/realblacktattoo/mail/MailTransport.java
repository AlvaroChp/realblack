package com.realblacktattoo.mail;

@FunctionalInterface
interface MailTransport {
    void send(String recipient, String subject, String body);
}

package com.company.mail.send.dto;

import java.util.List;

public class OutgoingMailEvent {

    private Long messageId;
    private String userId;
    private String from;
    private List<String> to;
    private List<String> cc;
    private String subject;
    private String bodyText;
    private String bodyHtml;

    public OutgoingMailEvent() {
        // default constructor for serializers/deserializers
    }

    public OutgoingMailEvent(Long messageId,
                             String userId,
                             String from,
                             List<String> to,
                             List<String> cc,
                             String subject,
                             String bodyText,
                             String bodyHtml) {
        this.messageId = messageId;
        this.userId = userId;
        this.from = from;
        this.to = to;
        this.cc = cc;
        this.subject = subject;
        this.bodyText = bodyText;
        this.bodyHtml = bodyHtml;
    }

    public Long getMessageId() {
        return messageId;
    }

    public void setMessageId(Long messageId) {
        this.messageId = messageId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getFrom() {
        return from;
    }

    public void setFrom(String from) {
        this.from = from;
    }

    public List<String> getTo() {
        return to;
    }

    public void setTo(List<String> to) {
        this.to = to;
    }

    public List<String> getCc() {
        return cc;
    }

    public void setCc(List<String> cc) {
        this.cc = cc;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getBodyText() {
        return bodyText;
    }

    public void setBodyText(String bodyText) {
        this.bodyText = bodyText;
    }

    public String getBodyHtml() {
        return bodyHtml;
    }

    public void setBodyHtml(String bodyHtml) {
        this.bodyHtml = bodyHtml;
    }
}

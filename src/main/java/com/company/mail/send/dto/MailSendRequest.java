package com.company.mail.send.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

public class MailSendRequest {

    @NotNull
    private Long userId;

    @NotBlank
    @Email
    private String fromAddr;

    @NotEmpty
    private List<@Email String> toAddrs = new ArrayList<>();

    private List<@Email String> ccAddrs = new ArrayList<>();

    @Size(max = 512)
    private String subject;

    @Size(max = 20000)
    private String bodyText;

    @Size(max = 20000)
    private String bodyHtml;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getFromAddr() {
        return fromAddr;
    }

    public void setFromAddr(String fromAddr) {
        this.fromAddr = fromAddr;
    }

    public List<String> getToAddrs() {
        return toAddrs;
    }

    public void setToAddrs(List<String> toAddrs) {
        this.toAddrs = toAddrs;
    }

    public List<String> getCcAddrs() {
        return ccAddrs;
    }

    public void setCcAddrs(List<String> ccAddrs) {
        this.ccAddrs = ccAddrs;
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

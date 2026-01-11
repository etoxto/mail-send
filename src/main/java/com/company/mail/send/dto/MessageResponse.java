package com.company.mail.send.dto;

import com.company.mail.send.entity.MessageEntity;
import com.company.mail.send.model.MessageStatus;

public class MessageResponse {

    private Long messageId;
    private MessageStatus status;

    public MessageResponse(Long messageId, MessageStatus status) {
        this.messageId = messageId;
        this.status = status;
    }

    public static MessageResponse fromEntity(MessageEntity entity) {
        return new MessageResponse(entity.getId(), entity.getStatus());
    }

    public Long getMessageId() {
        return messageId;
    }

    public MessageStatus getStatus() {
        return status;
    }
}

package com.company.mail.send.service;

import com.company.mail.send.dto.MailDraftRequest;
import com.company.mail.send.dto.MailSendRequest;
import com.company.mail.send.dto.OutgoingMailEvent;
import com.company.mail.send.entity.MessageEntity;
import com.company.mail.send.kafka.OutgoingMailProducer;
import com.company.mail.send.model.MessageStatus;
import com.company.mail.send.repository.MessageRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MailSendService {

    private final MessageRepository messageRepository;
    private final OutgoingMailProducer outgoingMailProducer;

    public MailSendService(MessageRepository messageRepository, OutgoingMailProducer outgoingMailProducer) {
        this.messageRepository = messageRepository;
        this.outgoingMailProducer = outgoingMailProducer;
    }

    @Transactional
    public MessageEntity sendMail(MailSendRequest request) {
        MessageEntity entity = new MessageEntity();
        applyMessageData(entity, request.getUserId(), request.getFromAddr(), request.getToAddrs(), request.getCcAddrs(),
                request.getSubject(), request.getBodyText(), request.getBodyHtml());
        ensureRecipientsPresent(entity.getToAddrs());
        entity.setDraft(false);
        entity.setStatus(MessageStatus.QUEUED);
        MessageEntity saved = messageRepository.save(entity);
        publishQueued(saved);
        return saved;
    }

    @Transactional
    public MessageEntity createDraft(MailDraftRequest request) {
        MessageEntity entity = new MessageEntity();
        applyMessageData(entity, request.getUserId(), request.getFromAddr(), request.getToAddrs(), request.getCcAddrs(),
                request.getSubject(), request.getBodyText(), request.getBodyHtml());
        entity.setDraft(true);
        entity.setStatus(MessageStatus.DRAFT);
        return messageRepository.save(entity);
    }

    @Transactional
    public MessageEntity updateDraft(Long draftId, MailDraftRequest request) {
        MessageEntity draft = loadDraft(draftId);
        applyMessageData(draft, request.getUserId(), request.getFromAddr(), request.getToAddrs(), request.getCcAddrs(),
                request.getSubject(), request.getBodyText(), request.getBodyHtml());
        return messageRepository.save(draft);
    }

    @Transactional
    public MessageEntity sendDraft(Long draftId) {
        MessageEntity draft = loadDraft(draftId);
        ensureRecipientsPresent(draft.getToAddrs());
        draft.setDraft(false);
        draft.setStatus(MessageStatus.QUEUED);
        MessageEntity saved = messageRepository.save(draft);
        publishQueued(saved);
        return saved;
    }

    private MessageEntity loadDraft(Long draftId) {
        MessageEntity entity = messageRepository.findById(draftId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Draft not found"));
        if (!entity.isDraft()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message is not a draft");
        }
        return entity;
    }

    private void applyMessageData(MessageEntity entity,
                                  String userId,
                                  String from,
                                  List<String> to,
                                  List<String> cc,
                                  String subject,
                                  String bodyText,
                                  String bodyHtml) {
        entity.setUserId(userId);
        entity.setFromAddr(from);
        entity.setToAddrs(normalizeAddresses(to));
        entity.setCcAddrs(normalizeAddresses(cc));
        entity.setSubject(subject);
        entity.setBodyText(bodyText);
        entity.setBodyHtml(bodyHtml);
    }

    private List<String> normalizeAddresses(List<String> input) {
        if (input == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(input.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(address -> !address.isEmpty())
                .toList());
    }

    private void ensureRecipientsPresent(List<String> recipients) {
        if (recipients == null || recipients.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Recipient list cannot be empty");
        }
    }

    private void publishQueued(MessageEntity entity) {
        OutgoingMailEvent event = new OutgoingMailEvent(
                entity.getId(),
                entity.getUserId(),
                entity.getFromAddr(),
                List.copyOf(entity.getToAddrs()),
                List.copyOf(entity.getCcAddrs()),
                entity.getSubject(),
                entity.getBodyText(),
                entity.getBodyHtml()
        );
        outgoingMailProducer.publish(event);
    }
}

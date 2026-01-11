package com.company.mail.send.controller;

import com.company.mail.send.dto.MailDraftRequest;
import com.company.mail.send.dto.MailSendRequest;
import com.company.mail.send.dto.MessageResponse;
import com.company.mail.send.entity.MessageEntity;
import com.company.mail.send.service.MailSendService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/mail")
public class MailSendController {

    private final MailSendService mailSendService;

    public MailSendController(MailSendService mailSendService) {
        this.mailSendService = mailSendService;
    }

    @PostMapping("/send")
    public ResponseEntity<MessageResponse> sendMail(@Valid @RequestBody MailSendRequest request) {
        MessageEntity entity = mailSendService.sendMail(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(MessageResponse.fromEntity(entity));
    }

    @PostMapping("/drafts")
    public ResponseEntity<MessageResponse> createDraft(@Valid @RequestBody MailDraftRequest request) {
        MessageEntity entity = mailSendService.createDraft(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(MessageResponse.fromEntity(entity));
    }

    @PutMapping("/drafts/{draftId}")
    public ResponseEntity<MessageResponse> updateDraft(@PathVariable Long draftId,
                                                       @Valid @RequestBody MailDraftRequest request) {
        MessageEntity entity = mailSendService.updateDraft(draftId, request);
        return ResponseEntity.ok(MessageResponse.fromEntity(entity));
    }

    @PostMapping("/drafts/{draftId}/send")
    public ResponseEntity<MessageResponse> sendDraft(@PathVariable Long draftId) {
        MessageEntity entity = mailSendService.sendDraft(draftId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(MessageResponse.fromEntity(entity));
    }
}

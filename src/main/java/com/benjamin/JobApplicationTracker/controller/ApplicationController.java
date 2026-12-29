package com.benjamin.JobApplicationTracker.controller;

import com.benjamin.JobApplicationTracker.dto.ApplicationDto;
import com.benjamin.JobApplicationTracker.dto.ApplicationStateRequest;
import com.benjamin.JobApplicationTracker.dto.ContactResponse;
import com.benjamin.JobApplicationTracker.dto.ResponseDto;
import com.benjamin.JobApplicationTracker.security.SecurityUser;
import com.benjamin.JobApplicationTracker.service.IApplicationService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/applications", produces = {MediaType.APPLICATION_JSON_VALUE})
@AllArgsConstructor
public class ApplicationController {

    private final IApplicationService applicationService;

    @GetMapping
    public ResponseEntity<List<ApplicationDto>> getAll(@AuthenticationPrincipal SecurityUser securityUser) {
        List<ApplicationDto> applications = applicationService.findAll(securityUser.getUser().getId());
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(applications);
    }

    @PatchMapping(path = "/{id}/state")
    public ResponseEntity<ApplicationDto> changeState(@PathVariable Long id, @RequestBody ApplicationStateRequest applicationStateRequest, @AuthenticationPrincipal SecurityUser securityUser) {
        ApplicationDto applicationDto = applicationService.changeState(id, securityUser.getUser().getId(), applicationStateRequest);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(applicationDto);
    }

    @DeleteMapping(path = "/{id}")
    public ResponseEntity<ResponseDto> deleteApplication(@PathVariable Long id, @AuthenticationPrincipal SecurityUser securityUser) {
        applicationService.delete(id, securityUser.getUser().getId());
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ResponseDto("200", "Application deleted successfully"));
    }

    @PostMapping(path = "/{id}/contacts")
    public ResponseEntity<ResponseDto> linkContacts(@PathVariable Long id,
                                                    @RequestBody List<Long> contactIds,
                                                    @AuthenticationPrincipal SecurityUser securityUser) {
        applicationService.linkContacts(id, securityUser.getUser().getId(), contactIds);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ResponseDto("200", "Contacts linked successfully"));
    }

    @GetMapping(path = "/{id}/contacts")
    public ResponseEntity<List<ContactResponse>> findContacts(@PathVariable Long id,
                                                              @AuthenticationPrincipal SecurityUser securityUser) {
        List<ContactResponse> contacts = applicationService.findContacts(id, securityUser.getUser().getId());
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(contacts);
    }
}

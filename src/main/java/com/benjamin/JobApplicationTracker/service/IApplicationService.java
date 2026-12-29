package com.benjamin.JobApplicationTracker.service;

import com.benjamin.JobApplicationTracker.dto.ApplicationDto;
import com.benjamin.JobApplicationTracker.dto.ApplicationRequest;
import com.benjamin.JobApplicationTracker.dto.ApplicationStateRequest;
import com.benjamin.JobApplicationTracker.dto.ContactResponse;

import java.util.List;

public interface IApplicationService {

    ApplicationDto save(ApplicationRequest applicationRequest, Long positionId, Long userId);

    ApplicationDto changeState(Long id, Long userId, ApplicationStateRequest applicationStateRequest);

    void delete(Long id, Long userId);

    void linkContacts(Long id, Long userId, List<Long> contactIds);

    List<ContactResponse> findContacts(Long id, Long userId);
}

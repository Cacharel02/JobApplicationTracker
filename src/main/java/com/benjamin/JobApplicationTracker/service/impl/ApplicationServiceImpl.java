package com.benjamin.JobApplicationTracker.service.impl;

import com.benjamin.JobApplicationTracker.dto.ApplicationDto;
import com.benjamin.JobApplicationTracker.dto.ApplicationRequest;
import com.benjamin.JobApplicationTracker.dto.ApplicationStateRequest;
import com.benjamin.JobApplicationTracker.dto.ContactResponse;
import com.benjamin.JobApplicationTracker.entity.Application;
import com.benjamin.JobApplicationTracker.entity.ApplicationContact;
import com.benjamin.JobApplicationTracker.entity.ApplicationState;
import com.benjamin.JobApplicationTracker.entity.Contact;
import com.benjamin.JobApplicationTracker.entity.Position;
import com.benjamin.JobApplicationTracker.exception.ApplicationAlreadyExistsException;
import com.benjamin.JobApplicationTracker.exception.ApplicationIdNotFoundException;
import com.benjamin.JobApplicationTracker.exception.ApplicationNotDeletableException;
import com.benjamin.JobApplicationTracker.exception.ApplicationStateRequiredException;
import com.benjamin.JobApplicationTracker.exception.ContactCompanyMismatchException;
import com.benjamin.JobApplicationTracker.exception.ContactIdNotFoundException;
import com.benjamin.JobApplicationTracker.exception.InvalidApplicationStateTransitionException;
import com.benjamin.JobApplicationTracker.exception.PositionIdNotFoundException;
import com.benjamin.JobApplicationTracker.mapper.ApplicationMapper;
import com.benjamin.JobApplicationTracker.mapper.ContactMapper;
import com.benjamin.JobApplicationTracker.repository.ApplicationContactRepository;
import com.benjamin.JobApplicationTracker.repository.ApplicationRepository;
import com.benjamin.JobApplicationTracker.repository.ContactRepository;
import com.benjamin.JobApplicationTracker.repository.PositionRepository;
import com.benjamin.JobApplicationTracker.service.IApplicationService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class ApplicationServiceImpl implements IApplicationService {

    private final ApplicationRepository applicationRepository;
    private final PositionRepository positionRepository;
    private final ContactRepository contactRepository;
    private final ApplicationContactRepository applicationContactRepository;

    @Override
    public List<ApplicationDto> findAll(Long userId) {
        return applicationRepository.findAllByOwner(userId).stream()
                .map(ApplicationMapper::toApplicationDto)
                .toList();
    }

    @Override
    @Transactional
    public ApplicationDto save(ApplicationRequest applicationRequest, Long positionId, Long userId) {
        Position position = positionRepository.findByIdAndCompanyUserId(positionId, userId)
                .orElseThrow(() -> new PositionIdNotFoundException(positionId));

        if (applicationRepository.existsByPositionId(positionId)) {
            throw new ApplicationAlreadyExistsException(positionId);
        }

        Application application = new Application();
        application.setState(ApplicationState.TO_SEND);
        application.setApplicationChannel(applicationRequest.getApplicationChannel());
        application.setPosition(position);
        //position.setApplication(application);

        List<Contact> contacts = validateContacts(application, userId, applicationRequest.getContactIds());
        applicationRepository.save(application);
        applicationContactRepository.saveAll(buildLinks(application, contacts, Set.of()));
        return ApplicationMapper.toApplicationDto(application);
    }

    @Override
    @Transactional
    public ApplicationDto changeState(Long id, Long userId, ApplicationStateRequest applicationStateRequest) {
        if (applicationStateRequest == null || applicationStateRequest.getState() == null) {
            throw new ApplicationStateRequiredException();
        }

        Application application = applicationRepository.findByIdAndOwner(id, userId)
                .orElseThrow(() -> new ApplicationIdNotFoundException(id));

        ApplicationState targetState = applicationStateRequest.getState();
        if (application.getState() == targetState) {
            return ApplicationMapper.toApplicationDto(application);
        }

        if (!application.getState().canTransitionTo(targetState)) {
            throw new InvalidApplicationStateTransitionException(application.getState(), targetState);
        }

        application.setState(targetState);
        if (targetState == ApplicationState.SENT && application.getDate() == null) {
            application.setDate(LocalDate.now());
        }
        applicationRepository.save(application);
        return ApplicationMapper.toApplicationDto(application);
    }

    @Override
    @Transactional
    public void delete(Long id, Long userId) {
        Application application = applicationRepository.findByIdAndOwner(id, userId)
                .orElseThrow(() -> new ApplicationIdNotFoundException(id));

        if (application.getState() != ApplicationState.TO_SEND) {
            throw new ApplicationNotDeletableException(id, application.getState());
        }

        application.getPosition().setApplication(null);
        applicationRepository.delete(application);
    }

    @Override
    @Transactional
    public void linkContacts(Long id, Long userId, List<Long> contactIds) {
        Application application = applicationRepository.findByIdAndOwner(id, userId)
                .orElseThrow(() -> new ApplicationIdNotFoundException(id));

        List<Contact> contacts = validateContacts(application, userId, contactIds);
        if (contacts.isEmpty()) {
            return;
        }

        Set<Long> alreadyLinked = applicationContactRepository.findContactIdsByApplicationId(id);
        applicationContactRepository.saveAll(buildLinks(application, contacts, alreadyLinked));
    }

    private List<Contact> validateContacts(Application application, Long userId, Collection<Long> contactIds) {
        if (contactIds == null || contactIds.isEmpty()) {
            return List.of();
        }

        Set<Long> requestedIds = new HashSet<>(contactIds);
        List<Contact> contacts = contactRepository.findAllByIdsAndOwner(requestedIds, userId);
        Set<Long> foundIds = contacts.stream()
                .map(Contact::getId)
                .collect(Collectors.toSet());

        for (Long contactId : requestedIds) {
            if (!foundIds.contains(contactId)) {
                throw new ContactIdNotFoundException(contactId);
            }
        }

        Long companyId = application.getPosition().getCompany().getId();
        for (Contact contact : contacts) {
            if (!contact.getCompany().getId().equals(companyId)) {
                throw new ContactCompanyMismatchException(contact.getId());
            }
        }
        return contacts;
    }

    private List<ApplicationContact> buildLinks(Application application, List<Contact> contacts, Set<Long> alreadyLinked) {
        return contacts.stream()
                .filter(contact -> !alreadyLinked.contains(contact.getId()))
                .map(contact -> {
                    ApplicationContact link = new ApplicationContact();
                    link.setApplication(application);
                    link.setContact(contact);
                    return link;
                })
                .toList();
    }

    @Override
    public List<ContactResponse> findContacts(Long id, Long userId) {
        applicationRepository.findByIdAndOwner(id, userId)
                .orElseThrow(() -> new ApplicationIdNotFoundException(id));

        return applicationContactRepository.findAllByApplicationId(id).stream()
                .map(link -> ContactMapper.toContactResponse(link.getContact()))
                .toList();
    }
}

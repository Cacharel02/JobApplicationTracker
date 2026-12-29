package com.benjamin.JobApplicationTracker.service.impl;

import com.benjamin.JobApplicationTracker.dto.PositionRequest;
import com.benjamin.JobApplicationTracker.dto.PositionResponse;
import com.benjamin.JobApplicationTracker.entity.Application;
import com.benjamin.JobApplicationTracker.entity.ApplicationState;
import com.benjamin.JobApplicationTracker.entity.Company;
import com.benjamin.JobApplicationTracker.entity.Position;
import com.benjamin.JobApplicationTracker.exception.CompanyIdNotFoundException;
import com.benjamin.JobApplicationTracker.exception.PositionIdNotFoundException;
import com.benjamin.JobApplicationTracker.exception.PositionNotDeletableException;
import com.benjamin.JobApplicationTracker.mapper.PositionMapper;
import com.benjamin.JobApplicationTracker.repository.CompanyRepository;
import com.benjamin.JobApplicationTracker.repository.PositionRepository;
import com.benjamin.JobApplicationTracker.service.IPositionService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
public class PositionServiceImpl implements IPositionService {

    private final PositionRepository positionRepository;
    private final CompanyRepository companyRepository;

    @Override
    public void save(PositionRequest positionRequest, Long companyId, Long userId) {
        Company company = companyRepository.findByIdAndUserId(companyId, userId)
                .orElseThrow(() -> new CompanyIdNotFoundException(companyId));
        Position position = PositionMapper.positionRequestToPosition(positionRequest, company);
        positionRepository.save(position);
    }

    @Override
    public List<PositionResponse> findAllByUserId(Long userId) {
        List<Position> positions = positionRepository.findAllByOwner(userId);
        return positions.stream().map(PositionMapper::toPositionResponse).toList();
    }

    @Override
    @Transactional
    public PositionResponse update(Long id, Long userId, PositionRequest positionRequest) {
        Position position = findPositionByIdAndCompanyUserId(id, userId);
        position.setTitle(positionRequest.getTitle());
        position.setDescription(positionRequest.getDescription());
        position.setLocation(positionRequest.getLocation());
        position.setPublicationChannel(positionRequest.getPublicationChannel());
        positionRepository.save(position);
        return PositionMapper.toPositionResponse(position);
    }

    @Override
    @Transactional
    public void delete(Long id, Long userId) {
        Position position = findPositionByIdAndCompanyUserId(id, userId);
        Application application = position.getApplication();
        if (application != null && application.getState() == ApplicationState.SENT) {
            throw new PositionNotDeletableException(id);
        }
        positionRepository.delete(position);
    }

    private Position findPositionByIdAndCompanyUserId(Long id, Long userId) {
        return positionRepository.findByIdAndCompanyUserId(id, userId)
                .orElseThrow(() -> new PositionIdNotFoundException(id));
    }
}

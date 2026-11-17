package com.kuet.rideease.service;

import com.kuet.rideease.dto.ComplaintDto;
import com.kuet.rideease.entity.*;
import com.kuet.rideease.exception.ResourceNotFoundException;
import com.kuet.rideease.repository.ComplaintRepository;
import com.kuet.rideease.repository.RideRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final RideRepository rideRepository;
    private final AuthHelperService authHelperService;

    @Transactional(readOnly = true)
    public List<ComplaintDto> getComplaintsForCurrentUser() {
        User current = authHelperService.getCurrentUser();
        if (current.hasRole(RoleName.ROLE_ADMIN)) {
            return complaintRepository.findAllByOrderByCreatedAtDesc()
                    .stream()
                    .map(this::toDto)
                    .toList();
        }
        return complaintRepository.findByUserIdOrderByCreatedAtDesc(current.getId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ComplaintDto getComplaintById(Long id) {
        Complaint complaint = getEntityById(id);
        User current = authHelperService.getCurrentUser();
        if (!current.hasRole(RoleName.ROLE_ADMIN) && !complaint.getUser().getId().equals(current.getId())) {
            throw new AccessDeniedException("You don't have access to this page.");
        }
        return toDto(complaint);
    }

    @Transactional
    public ComplaintDto createComplaint(ComplaintDto.CreateRequest request) {
        User current = authHelperService.getCurrentUser();
        Ride ride = null;
        if (request.getRideId() != null) {
            ride = rideRepository.findById(request.getRideId())
                    .orElseThrow(() -> new ResourceNotFoundException("Selected trip was not found."));
        }
        Complaint saved = complaintRepository.save(Complaint.builder()
                .user(current)
                .ride(ride)
                .subject(request.getSubject().trim())
                .message(request.getMessage().trim())
                .status(ComplaintStatus.OPEN)
                .createdAt(LocalDateTime.now())
                .build());
        return toDto(saved);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ComplaintDto updateComplaint(Long id, ComplaintDto.UpdateRequest request) {
        Complaint complaint = getEntityById(id);
        if (request.getAdminReply() != null && !request.getAdminReply().isBlank()) {
            complaint.setAdminReply(request.getAdminReply().trim());
        }
        if (request.getStatus() != null) {
            complaint.setStatus(request.getStatus());
            if (request.getStatus() == ComplaintStatus.RESOLVED) {
                complaint.setResolvedAt(LocalDateTime.now());
            } else {
                complaint.setResolvedAt(null);
            }
        }
        return toDto(complaintRepository.save(complaint));
    }

    @Transactional
    public void deleteComplaint(Long id) {
        Complaint complaint = getEntityById(id);
        User current = authHelperService.getCurrentUser();
        if (!current.hasRole(RoleName.ROLE_ADMIN) && !complaint.getUser().getId().equals(current.getId())) {
            throw new AccessDeniedException("You don't have access to this action.");
        }
        complaintRepository.delete(complaint);
    }

    private Complaint getEntityById(Long id) {
        return complaintRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Support message not found."));
    }

    private ComplaintDto toDto(Complaint c) {
        return ComplaintDto.builder()
                .id(c.getId())
                .userId(c.getUser().getId())
                .userName(c.getUser().getName())
                .userEmail(c.getUser().getEmail())
                .rideId(c.getRide() != null ? c.getRide().getId() : null)
                .subject(c.getSubject())
                .message(c.getMessage())
                .adminReply(c.getAdminReply())
                .status(c.getStatus())
                .statusText(c.getStatus().getFriendlyText())
                .createdAt(c.getCreatedAt())
                .resolvedAt(c.getResolvedAt())
                .build();
    }
}

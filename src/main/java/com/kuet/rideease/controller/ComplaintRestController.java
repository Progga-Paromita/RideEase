package com.kuet.rideease.controller;

import com.kuet.rideease.dto.ComplaintDto;
import com.kuet.rideease.service.ComplaintService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/complaints")
@RequiredArgsConstructor
public class ComplaintRestController {

    private final ComplaintService complaintService;

    @GetMapping
    public ResponseEntity<List<ComplaintDto>> getComplaints() {
        return ResponseEntity.ok(complaintService.getComplaintsForCurrentUser());
    }

    @PostMapping
    public ResponseEntity<ComplaintDto> createComplaint(@Valid @RequestBody ComplaintDto.CreateRequest request) {
        ComplaintDto created = complaintService.createComplaint(request);
        return ResponseEntity
                .created(URI.create("/api/complaints/" + created.getId()))
                .body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ComplaintDto> getComplaintById(@PathVariable Long id) {
        return ResponseEntity.ok(complaintService.getComplaintById(id));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ComplaintDto> updateComplaint(@PathVariable Long id,
                                                        @Valid @RequestBody ComplaintDto.UpdateRequest request) {
        return ResponseEntity.ok(complaintService.updateComplaint(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteComplaint(@PathVariable Long id) {
        complaintService.deleteComplaint(id);
        return ResponseEntity.noContent().build();
    }
}

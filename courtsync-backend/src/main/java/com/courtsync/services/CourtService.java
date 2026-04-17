package com.courtsync.services;

import com.courtsync.exceptions.NotFoundException;
import com.courtsync.models.Court;
import com.courtsync.repositories.CourtRepository;
import org.springframework.stereotype.Service;

@Service
public class CourtService {

    private final CourtRepository courtRepository;

    public CourtService(CourtRepository courtRepository) {
        this.courtRepository = courtRepository;
    }

    public Court create(Court c) {
        return courtRepository.save(c);
    }

    public Court update(String id, Court patch) {
        Court existing = courtRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Court not found"));
        if (patch.getName() != null) existing.setName(patch.getName());
        if (patch.getType() != null) existing.setType(patch.getType());
        if (patch.getSurface() != null) existing.setSurface(patch.getSurface());
        if (patch.getIsActive() != null) existing.setIsActive(patch.getIsActive());
        return courtRepository.save(existing);
    }

    public void softDelete(String id) {
        Court existing = courtRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Court not found"));
        existing.setIsActive(false);
        courtRepository.save(existing);
    }
}

package com.assessment.platform.controller;

import com.assessment.platform.dto.SchoolDto;
import com.assessment.platform.repository.SchoolRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/schools")
public class SchoolController {

    private final SchoolRepository schoolRepository;

    public SchoolController(SchoolRepository schoolRepository) {
        this.schoolRepository = schoolRepository;
    }

    @GetMapping
    public List<SchoolDto> listSchools() {
        return schoolRepository.findByActiveTrueOrderByNameAsc().stream()
                .filter(s -> !s.isCustom())
                .map(s -> new SchoolDto(s.getId(), s.getName(), s.getCode(), s.getCity(), s.getBoard()))
                .toList();
    }
}


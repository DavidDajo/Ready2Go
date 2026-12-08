package com.example.ready2gobackend.service.impl;

import com.example.ready2gobackend.dto.CompanyRequest;
import com.example.ready2gobackend.dto.CompanyResponse;
import com.example.ready2gobackend.exception.ResourceNotFoundException;
import com.example.ready2gobackend.model.Company;
import com.example.ready2gobackend.repository.CompanyRepository;
import com.example.ready2gobackend.service.CompanyService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CompanyServiceImpl implements CompanyService {


    private final CompanyRepository companyRepository;

    @Override
    @Transactional
    public CompanyResponse createCompany(CompanyRequest request) {
        Company company = Company.builder()
                .name(request.getName().trim())
                .logoUrl(request.getLogoUrl())
                .build();
        return toResponse(companyRepository.save(company));
    }

    @Override
    public CompanyResponse getCompanyById(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    public List<CompanyResponse> getAllCompanies() {
        return companyRepository.findAll().stream().map(this::toResponse).toList();
    }


    @Override
    @Transactional
    public CompanyResponse updateCompany(Long id, CompanyRequest request) {
        Company company = findOrThrow(id);
        company.setName(request.getName().trim());
        company.setLogoUrl(request.getLogoUrl());
        return toResponse(companyRepository.save(company));
    }

    @Override
    @Transactional
    public void deleteCompany(Long id) {
        if(!companyRepository.existsById(id)) {
            throw new ResourceNotFoundException("Company not found with id: " + id);
        }
        companyRepository.deleteById(id);
    }


    // -------- HELPER METHODS ----------
    private CompanyResponse toResponse(Company company) {
        return CompanyResponse.builder()
                .id(company.getId())
                .name(company.getName())
                .logoUrl(company.getLogoUrl())
                .build();
    }

    private Company findOrThrow(Long id) {
        return companyRepository.findById(id)
                .orElseThrow(()-> new ResourceNotFoundException("Company not found with id: " + id));
    }
}

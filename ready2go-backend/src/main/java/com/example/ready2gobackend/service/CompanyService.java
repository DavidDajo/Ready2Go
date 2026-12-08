package com.example.ready2gobackend.service;

import com.example.ready2gobackend.dto.CompanyRequest;
import com.example.ready2gobackend.dto.CompanyResponse;

import java.util.List;

public interface CompanyService {

    CompanyResponse createCompany(CompanyRequest request);

    CompanyResponse getCompanyById(Long id);

    List<CompanyResponse> getAllCompanies();

    CompanyResponse updateCompany(Long id, CompanyRequest request);

    void deleteCompany(Long id);
}

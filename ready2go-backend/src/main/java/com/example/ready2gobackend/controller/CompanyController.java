package com.example.ready2gobackend.controller;

import com.example.ready2gobackend.dto.CompanyRequest;
import com.example.ready2gobackend.dto.CompanyResponse;
import com.example.ready2gobackend.security.AccessGuard;
import com.example.ready2gobackend.security.CurrentUserId;
import com.example.ready2gobackend.service.CompanyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/companies")
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService companyService;
    private final AccessGuard  accessGuard;

    // ---- public-----

    @GetMapping
    public List<CompanyResponse> getAll() {
        return companyService.getAllCompanies();
    }

    @GetMapping("/{id}")
    public CompanyResponse getById(@PathVariable("id") Long id) {
        return companyService.getCompanyById(id);
    }


    // ----- admin ---

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompanyResponse create(@CurrentUserId Long userId,
                                  @Valid @RequestBody CompanyRequest request) {
        accessGuard.requireAdmin(userId);
        return companyService.createCompany(request);
    }

    @PutMapping("/{id}")
    public CompanyResponse update(@CurrentUserId Long userId,
                                  @PathVariable("id") Long id,
                                  @Valid @RequestBody CompanyRequest request) {
        accessGuard.requireAdmin(userId);
        return companyService.updateCompany(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long userId,
                       @PathVariable("id") Long id) {
        accessGuard.requireAdmin(userId);
        companyService.deleteCompany(id);
    }
}

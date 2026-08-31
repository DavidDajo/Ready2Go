package com.example.ready2gobackend.repository;

import com.example.ready2gobackend.model.Company;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Long> {

}

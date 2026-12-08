package com.example.ready2gobackend.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CompanyResponse {
    private Long id;
    private String name;
    private String logoUrl;
}

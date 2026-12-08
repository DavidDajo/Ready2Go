package com.example.ready2gobackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;


//TEMPORARY: until the file storage service exists, the client sends a file path/URL as text.
//The real version will be a multipart file upload.
@Data
public class StudentDocumentRequest {

    @NotBlank
    private String fileUrl;
}

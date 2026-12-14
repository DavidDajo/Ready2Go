package com.example.ready2gobackend.dto;

import org.springframework.core.io.Resource;

// A stored document ready to be streamed back to the client
public record DocumentFile(Resource content, String contentType, String filename) {
}

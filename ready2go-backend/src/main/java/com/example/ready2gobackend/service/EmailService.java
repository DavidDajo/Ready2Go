package com.example.ready2gobackend.service;

import java.util.Map;

public interface EmailService {

    // Renders templates/email/<template>.html with the variables and sends it as HTML.
    // inlineImages: content id -> PNG bytes, referenced in the template as src="cid:<content id>".
    void send(String to, String subject, String template, Map<String, Object> variables, Map<String, byte[]> inlineImages);
}

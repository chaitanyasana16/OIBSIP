package com.library.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Form DTO for member contact/support query submission.
 */
public class QueryForm {

    @NotBlank(message = "Subject is required.")
    @Size(max = 150, message = "Subject must be at most 150 characters.")
    private String subject;

    @NotBlank(message = "Message is required.")
    @Size(max = 1000, message = "Message must be at most 1000 characters.")
    private String message;

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}

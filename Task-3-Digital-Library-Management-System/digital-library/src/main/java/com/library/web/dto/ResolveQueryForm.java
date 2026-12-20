package com.library.web.dto;

import jakarta.validation.constraints.Size;

/**
 * Form DTO for admin reply note when resolving a query.
 */
public class ResolveQueryForm {

    @Size(max = 1000, message = "Admin note must be at most 1000 characters.")
    private String adminNote;

    public String getAdminNote() { return adminNote; }
    public void setAdminNote(String adminNote) { this.adminNote = adminNote; }
}

package com.avianpulse.api.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Input payload sent by an assigned veterinarian to finalize a consultation with clinical findings.
 */
public record ConsultationCompleteRequest(
    @NotBlank
    String clinicalNotes,

    @NotBlank
    String diagnosis
){}
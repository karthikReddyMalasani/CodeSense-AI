package com.codesense.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.UUID;

@Data
public class ChatRequestDto {
    private UUID projectId;
    private UUID repositoryId;
    private UUID conversationId;
    @NotBlank
    @Size(min = 3, max = 5000, message = "Question must be between 3 and 5000 characters")
    private String question;
}

package com.lifememo.memo.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateMemoRequest(
        String title,
        @NotBlank(message = "body must not be blank") String body
) {}

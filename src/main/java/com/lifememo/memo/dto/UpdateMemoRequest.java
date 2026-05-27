package com.lifememo.memo.dto;

public record UpdateMemoRequest(
        String title,
        String body
) {}

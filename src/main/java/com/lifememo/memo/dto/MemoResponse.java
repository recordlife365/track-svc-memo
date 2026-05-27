package com.lifememo.memo.dto;

import com.lifememo.memo.model.Memo;

import java.time.OffsetDateTime;
import java.util.UUID;

public record MemoResponse(
        UUID id,
        UUID userId,
        String title,
        String body,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static MemoResponse from(Memo memo) {
        return new MemoResponse(
                memo.getId(),
                memo.getUserId(),
                memo.getTitle(),
                memo.getBody(),
                memo.getCreatedAt(),
                memo.getUpdatedAt()
        );
    }
}

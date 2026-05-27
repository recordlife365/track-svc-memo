package com.lifememo.memo.service;

import com.lifememo.memo.dto.CreateMemoRequest;
import com.lifememo.memo.dto.MemoResponse;
import com.lifememo.memo.dto.UpdateMemoRequest;
import com.lifememo.memo.exception.ResourceNotFoundException;
import com.lifememo.memo.model.Memo;
import com.lifememo.memo.repository.MemoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MemoService {

    private final MemoRepository memoRepository;

    public Page<MemoResponse> listMemos(UUID userId, int page, int size, String q) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Memo> memos = (q != null && !q.isBlank())
                ? memoRepository.searchByUserIdAndQuery(userId, q, pageable)
                : memoRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return memos.map(MemoResponse::from);
    }

    @Transactional
    public MemoResponse createMemo(UUID userId, CreateMemoRequest request) {
        Memo memo = new Memo();
        memo.setUserId(userId);
        memo.setBody(request.body());
        memo.setTitle(resolveTitle(request.title(), request.body()));
        return MemoResponse.from(memoRepository.save(memo));
    }

    public MemoResponse getMemo(UUID userId, UUID memoId) {
        Memo memo = memoRepository.findByIdAndUserId(memoId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Memo not found: " + memoId));
        return MemoResponse.from(memo);
    }

    @Transactional
    public MemoResponse updateMemo(UUID userId, UUID memoId, UpdateMemoRequest request) {
        Memo memo = memoRepository.findByIdAndUserId(memoId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Memo not found: " + memoId));
        if (request.body() != null && !request.body().isBlank()) {
            memo.setBody(request.body());
        }
        memo.setTitle(request.title() != null ? request.title() : memo.getTitle());
        return MemoResponse.from(memoRepository.save(memo));
    }

    @Transactional
    public void deleteMemo(UUID userId, UUID memoId) {
        Memo memo = memoRepository.findByIdAndUserId(memoId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Memo not found: " + memoId));
        memoRepository.delete(memo);
    }

    private String resolveTitle(String title, String body) {
        if (title != null && !title.isBlank()) {
            return title;
        }
        String firstLine = body.lines().findFirst().orElse("").trim();
        return firstLine.isEmpty() ? null : (firstLine.length() > 100 ? firstLine.substring(0, 100) : firstLine);
    }
}

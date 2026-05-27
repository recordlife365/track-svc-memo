package com.lifememo.memo.controller;

import com.lifememo.memo.dto.CreateMemoRequest;
import com.lifememo.memo.dto.MemoResponse;
import com.lifememo.memo.dto.UpdateMemoRequest;
import com.lifememo.memo.service.MemoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/memos")
@RequiredArgsConstructor
@Tag(name = "Memos", description = "CRUD operations for personal memos")
@SecurityRequirement(name = "bearerAuth")
public class MemoController {

    private final MemoService memoService;

    @GetMapping
    @Operation(summary = "List memos", description = "Returns a paginated list of the authenticated user's memos, ordered newest first. Supports optional full-text search via the q parameter.")
    @ApiResponse(responseCode = "200", description = "Page of memos")
    @ApiResponse(responseCode = "401", description = "Not authenticated")
    public ResponseEntity<Page<MemoResponse>> listMemos(
            @AuthenticationPrincipal String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(memoService.listMemos(UUID.fromString(userId), page, size, q));
    }

    @PostMapping
    @Operation(summary = "Create a memo")
    @ApiResponse(responseCode = "201", description = "Memo created")
    @ApiResponse(responseCode = "400", description = "Validation error")
    @ApiResponse(responseCode = "401", description = "Not authenticated")
    public ResponseEntity<MemoResponse> createMemo(
            @AuthenticationPrincipal String userId,
            @RequestBody @Valid CreateMemoRequest request) {
        MemoResponse created = memoService.createMemo(UUID.fromString(userId), request);
        return ResponseEntity.created(URI.create("/memos/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a memo by ID")
    @ApiResponse(responseCode = "200", description = "Memo found")
    @ApiResponse(responseCode = "401", description = "Not authenticated")
    @ApiResponse(responseCode = "404", description = "Memo not found or does not belong to the user")
    public ResponseEntity<MemoResponse> getMemo(
            @AuthenticationPrincipal String userId,
            @PathVariable UUID id) {
        return ResponseEntity.ok(memoService.getMemo(UUID.fromString(userId), id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a memo")
    @ApiResponse(responseCode = "200", description = "Memo updated")
    @ApiResponse(responseCode = "401", description = "Not authenticated")
    @ApiResponse(responseCode = "404", description = "Memo not found or does not belong to the user")
    public ResponseEntity<MemoResponse> updateMemo(
            @AuthenticationPrincipal String userId,
            @PathVariable UUID id,
            @RequestBody UpdateMemoRequest request) {
        return ResponseEntity.ok(memoService.updateMemo(UUID.fromString(userId), id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a memo")
    @ApiResponse(responseCode = "204", description = "Memo deleted")
    @ApiResponse(responseCode = "401", description = "Not authenticated")
    @ApiResponse(responseCode = "404", description = "Memo not found or does not belong to the user")
    public ResponseEntity<Void> deleteMemo(
            @AuthenticationPrincipal String userId,
            @PathVariable UUID id) {
        memoService.deleteMemo(UUID.fromString(userId), id);
        return ResponseEntity.noContent().build();
    }
}

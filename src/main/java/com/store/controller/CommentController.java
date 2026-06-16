package com.store.controller;

import com.store.dto.ApiMapper;
import com.store.dto.CommentRequest;
import com.store.dto.CommentResponse;
import com.store.security.SecurityUtils;
import com.store.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products/{productId}/comments")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public CommentResponse create(@PathVariable Long productId,
                                  @Valid @RequestBody CommentRequest request) {
        Long userId = SecurityUtils.currentUserId();
        return ApiMapper.toCommentResponse(commentService.addComment(productId, userId, request.getText()));
    }

    @GetMapping
    public List<CommentResponse> list(@PathVariable Long productId) {
        return commentService.listByProduct(productId).stream()
                .map(ApiMapper::toCommentResponse)
                .toList();
    }

    @GetMapping("/{commentId}")
    public CommentResponse get(@PathVariable Long productId, @PathVariable Long commentId) {
        return ApiMapper.toCommentResponse(commentService.findById(productId, commentId));
    }

    @PutMapping("/{commentId}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public CommentResponse update(@PathVariable Long productId,
                                  @PathVariable Long commentId,
                                  @Valid @RequestBody CommentRequest request) {
        return ApiMapper.toCommentResponse(commentService.update(productId, commentId, request.getText()));
    }

    @DeleteMapping("/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long productId, @PathVariable Long commentId) {
        commentService.delete(productId, commentId);
    }

    @PostMapping("/{commentId}/likes")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public CommentResponse like(@PathVariable Long productId,
                                @PathVariable Long commentId) {
        Long userId = SecurityUtils.currentUserId();
        return ApiMapper.toCommentResponse(commentService.likeComment(commentId, userId));
    }
}

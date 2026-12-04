package com.confhub.paper.controller;

import com.confhub.common.api.ApiResponse;
import com.confhub.common.security.AuthContext;
import com.confhub.paper.dto.PaperDetailResponse;
import com.confhub.paper.dto.PaperListItemResponse;
import com.confhub.paper.dto.PaperSaveRequest;
import com.confhub.paper.dto.PaperTypeResponse;
import com.confhub.paper.service.PaperService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class PaperController {

    private final PaperService paperService;

    public PaperController(PaperService paperService) {
        this.paperService = paperService;
    }

    @GetMapping("/paper-types")
    public ApiResponse<List<PaperTypeResponse>> paperTypes() {
        return ApiResponse.ok(paperService.listTypes());
    }

    @GetMapping("/papers")
    public ApiResponse<List<PaperListItemResponse>> list(
            HttpServletRequest request,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(paperService.list(AuthContext.requireUserId(request), q, status));
    }

    @GetMapping("/papers/{id}")
    public ApiResponse<PaperDetailResponse> detail(HttpServletRequest request, @PathVariable long id) {
        return ApiResponse.ok(paperService.getDetail(AuthContext.requireUserId(request), id));
    }

    @PostMapping("/papers")
    public ResponseEntity<ApiResponse<PaperDetailResponse>> create(
            HttpServletRequest request,
            @Valid @RequestBody PaperSaveRequest body) {
        PaperDetailResponse detail = paperService.createDraft(AuthContext.requireUserId(request), body);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(detail));
    }

    @PutMapping("/papers/{id}")
    public ApiResponse<PaperDetailResponse> update(
            HttpServletRequest request,
            @PathVariable long id,
            @Valid @RequestBody PaperSaveRequest body) {
        return ApiResponse.ok(paperService.updateDraft(AuthContext.requireUserId(request), id, body));
    }

    @DeleteMapping("/papers/{id}")
    public ResponseEntity<Void> delete(HttpServletRequest request, @PathVariable long id) {
        paperService.deleteDraft(AuthContext.requireUserId(request), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/papers/{id}/submit")
    public ApiResponse<PaperDetailResponse> submit(HttpServletRequest request, @PathVariable long id) {
        return ApiResponse.ok(paperService.submit(AuthContext.requireUserId(request), id));
    }
}

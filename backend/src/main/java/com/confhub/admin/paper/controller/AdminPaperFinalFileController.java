package com.confhub.admin.paper.controller;

import com.confhub.common.security.RequireRole;
import com.confhub.paper.controller.PaperFinalFileController;
import com.confhub.paper.service.PaperFinalFileService;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/papers/{paperId}/final-file")
@RequireRole("ADMIN")
public class AdminPaperFinalFileController {

    private final PaperFinalFileService paperFinalFileService;

    public AdminPaperFinalFileController(PaperFinalFileService paperFinalFileService) {
        this.paperFinalFileService = paperFinalFileService;
    }

    @GetMapping
    public ResponseEntity<Resource> download(@PathVariable long paperId) {
        return PaperFinalFileController.response(
                paperFinalFileService.downloadForAdmin(paperId));
    }
}

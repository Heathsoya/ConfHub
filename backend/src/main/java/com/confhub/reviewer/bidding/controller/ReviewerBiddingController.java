package com.confhub.reviewer.bidding.controller;

import com.confhub.common.api.ApiResponse;
import com.confhub.common.security.AuthContext;
import com.confhub.common.security.RequireRole;
import com.confhub.reviewer.bidding.dto.BidRequest;
import com.confhub.reviewer.bidding.dto.ConflictRequest;
import com.confhub.reviewer.bidding.dto.ReviewBiddingItem;
import com.confhub.reviewer.bidding.service.ReviewBiddingService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reviewer/bidding")
@RequireRole("REVIEWER")
public class ReviewerBiddingController {

    private final ReviewBiddingService reviewBiddingService;

    public ReviewerBiddingController(ReviewBiddingService reviewBiddingService) {
        this.reviewBiddingService = reviewBiddingService;
    }

    @GetMapping("/papers")
    public ApiResponse<List<ReviewBiddingItem>> papers(HttpServletRequest request) {
        return ApiResponse.ok(reviewBiddingService.list(AuthContext.requireUserId(request)));
    }

    @PutMapping("/papers/{paperId}")
    public ApiResponse<Void> bid(HttpServletRequest request,
                                 @PathVariable long paperId,
                                 @RequestBody BidRequest body) {
        reviewBiddingService.putBid(AuthContext.requireUserId(request), paperId, body);
        return ApiResponse.ok();
    }

    @DeleteMapping("/papers/{paperId}")
    public ApiResponse<Void> withdrawBid(HttpServletRequest request,
                                         @PathVariable long paperId) {
        reviewBiddingService.deleteBid(AuthContext.requireUserId(request), paperId);
        return ApiResponse.ok();
    }

    @PostMapping("/conflicts/{paperId}")
    public ApiResponse<Void> declareConflict(HttpServletRequest request,
                                             @PathVariable long paperId,
                                             @RequestBody ConflictRequest body) {
        reviewBiddingService.declareConflict(
                AuthContext.requireUserId(request), paperId, body);
        return ApiResponse.ok();
    }

    @DeleteMapping("/conflicts/{paperId}")
    public ApiResponse<Void> withdrawConflict(HttpServletRequest request,
                                              @PathVariable long paperId) {
        reviewBiddingService.withdrawConflict(AuthContext.requireUserId(request), paperId);
        return ApiResponse.ok();
    }
}

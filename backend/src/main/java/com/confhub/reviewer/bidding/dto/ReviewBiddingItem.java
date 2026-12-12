package com.confhub.reviewer.bidding.dto;

/**
 * 评审专家竞标列表项：论文信息 + 本人竞标/冲突状态。
 */
public record ReviewBiddingItem(
        long paperId,
        String paperNo,
        String titleZh,
        String titleEn,
        String status,
        String keywords,
        String bidPreference,
        String bidNote,
        boolean declaredConflict,
        String conflictReason) {
}

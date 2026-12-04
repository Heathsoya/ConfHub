package com.confhub.portal.dto;

/**
 * 会议基本信息；record 只读投影，由 Jackson 直接序列化。
 */
public record ConferenceInfoResponse(
        int id,
        String name,
        String introduction,
        String cfpText,
        String venue,
        String contactEmail,
        String contactPhone) {
}

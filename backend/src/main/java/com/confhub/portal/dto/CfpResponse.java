package com.confhub.portal.dto;

import java.util.List;

public record CfpResponse(
        ConferenceInfoResponse conference,
        List<ImportantDateItem> importantDates,
        List<TopicItem> topics,
        List<MaterialItem> materials) {
}

package com.confhub.portal.dto;

import java.util.List;

public record HomeResponse(
        ConferenceInfoResponse conference,
        List<OrganizerItem> organizers,
        List<ImportantDateItem> importantDates,
        List<NoticeItem> urgentNotices) {
}

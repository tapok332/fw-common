package kh.karazin.foodwise.common.event.payload;

import java.util.UUID;

public record ProfileUpdatedPayload(
        UUID profileId,
        UUID userId,
        String name,
        String avatar
) {}

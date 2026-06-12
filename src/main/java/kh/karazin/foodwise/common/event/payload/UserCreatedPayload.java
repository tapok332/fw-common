package kh.karazin.foodwise.common.event.payload;

public record UserCreatedPayload(
        String userId,
        String email,
        String name
) {}

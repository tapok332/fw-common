package kh.karazin.foodwise.common.dto.internal;

/**
 * Geographic coordinates as exposed in {@link InternalStoreDto#location()}.
 */
public record InternalLocationDto(
        Double latitude,
        Double longitude
) {
}

package kh.karazin.foodwise.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Pagination info.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PagingResponse(
        Integer limit,
        String nextCursor
) {}

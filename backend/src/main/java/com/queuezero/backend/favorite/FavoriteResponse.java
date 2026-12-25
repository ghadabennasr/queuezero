package com.queuezero.backend.favorite;

/** A saved location with its latest simulated queue. The wait is null when it is closed. */
public record FavoriteResponse(
        long id,
        String name,
        String governorate,
        String categoryName,
        boolean open,
        Double estimatedWaitMinutes) {
}

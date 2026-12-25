package com.queuezero.backend.favorite;

import com.queuezero.backend.queue.QueueRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FavoriteService {

    private final FavoriteRepository favorites;
    private final QueueRepository queues;

    public FavoriteService(FavoriteRepository favorites, QueueRepository queues) {
        this.favorites = favorites;
        this.queues = queues;
    }

    public List<FavoriteResponse> list(long userId) {
        return favorites.findByUser(userId);
    }

    public void add(long userId, long locationId) {
        if (!queues.locationExists(locationId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Location not found");
        }
        try {
            favorites.add(userId, locationId);
        } catch (DataIntegrityViolationException e) {
            // The token is still valid, but its account was deleted.
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account no longer exists");
        }
    }

    public void remove(long userId, long locationId) {
        favorites.remove(userId, locationId);
    }
}

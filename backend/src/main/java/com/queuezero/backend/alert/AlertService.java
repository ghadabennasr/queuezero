package com.queuezero.backend.alert;

import com.queuezero.backend.queue.QueueRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AlertService {

    private final AlertRepository alerts;
    private final QueueRepository queues;

    public AlertService(AlertRepository alerts, QueueRepository queues) {
        this.alerts = alerts;
        this.queues = queues;
    }

    public List<AlertResponse> list(long userId) {
        return alerts.findByUser(userId);
    }

    /** If the wait is already short enough, the alert fires now instead of at the next simulation step. */
    public void set(long userId, long locationId, int maxMinutes) {
        if (!queues.locationExists(locationId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Location not found");
        }
        try {
            alerts.save(userId, locationId, maxMinutes);
        } catch (DataIntegrityViolationException e) {
            // The token is still valid, but its account was deleted.
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account no longer exists");
        }
        alerts.fireDueAlerts();
    }

    public void remove(long userId, long locationId) {
        alerts.delete(userId, locationId);
    }

    /** Called after every simulation step. */
    public int fireDueAlerts() {
        return alerts.fireDueAlerts();
    }

    public List<NotificationResponse> unread(long userId) {
        return alerts.findUnread(userId);
    }

    public void markRead(long userId, long notificationId) {
        alerts.markRead(userId, notificationId);
    }
}

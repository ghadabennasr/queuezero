package com.queuezero.backend.prediction;

import com.queuezero.backend.location.OpeningHours;
import com.queuezero.backend.location.OpeningHoursRepository;
import com.queuezero.backend.queue.CurrentQueueResponse;
import com.queuezero.backend.queue.QueueRepository;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PredictionService {

    private static final String DATA_SOURCE = "SIMULATED";
    private static final String DISCLAIMER = "Simulated data. Predictions are estimates based on "
            + "simulated history, not guarantees. The range covers the middle half of comparable past days.";
    private static final long STALE_AFTER_MINUTES = 30;
    private static final int BLEND_HORIZON_MINUTES = 120;
    private static final String[] WEEKDAY_NAMES = {
            "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    };

    private final WaitPredictor predictor;
    private final PredictionRepository predictionRepository;
    private final QueueRepository queueRepository;
    private final OpeningHoursRepository hoursRepository;
    private final ZoneId zone;
    private final int historyDays;

    public PredictionService(WaitPredictor predictor,
                             PredictionRepository predictionRepository,
                             QueueRepository queueRepository,
                             OpeningHoursRepository hoursRepository,
                             @Value("${queuezero.simulation.zone:Africa/Tunis}") String zoneId,
                             @Value("${queuezero.prediction.history-days:28}") int historyDays) {
        this.predictor = predictor;
        this.predictionRepository = predictionRepository;
        this.queueRepository = queueRepository;
        this.hoursRepository = hoursRepository;
        this.zone = ZoneId.of(zoneId);
        this.historyDays = historyDays;
    }

    /** The current wait compared with what is typical for this weekday and time. */
    public PredictionResponse predictNow(long locationId) {
        requireLocation(locationId);
        CurrentQueueResponse latest = queueRepository.findLatest(locationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No queue data yet for this location"));
        ZonedDateTime now = ZonedDateTime.now(zone);
        ModelInfo model = predictor.model();
        OffsetDateTime generatedAt = OffsetDateTime.now(ZoneOffset.UTC);

        if (!latest.open()) {
            return new PredictionResponse(locationId, generatedAt, false, null, null, null, null,
                    "closed", Confidence.LOW.name(), 0, "closed", model, DATA_SOURCE, DISCLAIMER);
        }

        SlotPrediction typical = predictor.predict(locationId, List.of(now)).get(0);
        double current = latest.estimatedWaitMinutes();
        if (!typical.available()) {
            return new PredictionResponse(locationId, generatedAt, true, round1(current), null, null, null,
                    "unknown", Confidence.LOW.name(), 0, "insufficient-history", model, DATA_SOURCE, DISCLAIMER);
        }

        Confidence confidence = isStale(latest, now) ? Confidence.LOW : typical.confidence();
        return new PredictionResponse(locationId, generatedAt, true,
                round1(current), round1(typical.minutes()), round1(typical.low()), round1(typical.high()),
                compare(current, typical), confidence.name(), typical.daysUsed(), "history",
                model, DATA_SOURCE, DISCLAIMER);
    }

    /** Predictions for the next hours, one slot per step. Closed slots are marked as closed. */
    public ForecastResponse forecast(long locationId, int hours, int stepMinutes) {
        if (hours < 1 || hours > 48) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "hours must be between 1 and 48");
        }
        if (stepMinutes != 30 && stepMinutes != 60) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "stepMinutes must be 30 or 60");
        }
        requireLocation(locationId);

        ZonedDateTime now = ZonedDateTime.now(zone);
        List<ZonedDateTime> targets = slotTimes(now, hours, stepMinutes);
        Map<Integer, OpeningHours> opening = openingByWeekday(locationId);

        List<ZonedDateTime> openTargets = new ArrayList<>();
        for (ZonedDateTime target : targets) {
            if (isOpenAt(opening, target)) {
                openTargets.add(target);
            }
        }
        Map<ZonedDateTime, SlotPrediction> predictions = new HashMap<>();
        if (!openTargets.isEmpty()) {
            List<SlotPrediction> list = predictor.predict(locationId, openTargets);
            for (int i = 0; i < openTargets.size(); i++) {
                predictions.put(openTargets.get(i), list.get(i));
            }
        }

        // The current queue is a strong hint for the next two hours, if it is fresh.
        Double currentWait = null;
        Optional<CurrentQueueResponse> latest = queueRepository.findLatest(locationId);
        if (latest.isPresent() && latest.get().open() && !isStale(latest.get(), now)) {
            currentWait = latest.get().estimatedWaitMinutes();
        }

        List<ForecastSlot> slots = new ArrayList<>();
        for (ZonedDateTime target : targets) {
            SlotPrediction p = predictions.get(target);
            if (p == null) {
                slots.add(new ForecastSlot(target.toOffsetDateTime(), false, null, null, null, null, "closed"));
            } else if (!p.available()) {
                slots.add(new ForecastSlot(target.toOffsetDateTime(), true, null, null, null,
                        Confidence.LOW.name(), "insufficient-history"));
            } else {
                double minutes = p.minutes();
                double low = p.low();
                double high = p.high();
                String basis = "history";
                long ahead = Duration.between(now, target).toMinutes();
                if (currentWait != null && ahead <= BLEND_HORIZON_MINUTES) {
                    double weight = Math.exp(-ahead / 45.0);
                    minutes = weight * currentWait + (1.0 - weight) * minutes;
                    low = Math.min(low, minutes);
                    high = Math.max(high, minutes);
                    basis = "history+current";
                }
                slots.add(new ForecastSlot(target.toOffsetDateTime(), true,
                        round1(minutes), round1(low), round1(high), p.confidence().name(), basis));
            }
        }
        return new ForecastResponse(locationId, OffsetDateTime.now(ZoneOffset.UTC), hours, stepMinutes,
                predictor.model(), DATA_SOURCE, DISCLAIMER, slots);
    }

    /** Typical waiting time per hour for a weekday, with the busiest and quietest hours. */
    public StatisticsResponse statistics(long locationId, Integer weekdayParam) {
        requireLocation(locationId);
        ZonedDateTime now = ZonedDateTime.now(zone);
        int weekday = weekdayParam == null ? now.getDayOfWeek().getValue() - 1 : weekdayParam;
        if (weekday < 0 || weekday > 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "weekday must be between 0 (Monday) and 6 (Sunday)");
        }

        OffsetDateTime since = OffsetDateTime.now(ZoneOffset.UTC).minusDays(historyDays);
        List<HistoricalObservation> history =
                predictionRepository.observations(locationId, since, zone.getId());
        LocalDate today = now.toLocalDate();
        List<HistoricalStatistics.HourStat> hourly = HistoricalStatistics.hourly(history, today, weekday);
        int days = HistoricalStatistics.distinctDays(history, today, weekday);

        List<HourStatResponse> hourlyResponse = new ArrayList<>();
        for (HistoricalStatistics.HourStat h : hourly) {
            hourlyResponse.add(new HourStatResponse(h.hour(), round1(h.typicalWait()), h.days()));
        }

        List<TimeWindow> peaks = hourly.stream()
                .filter(h -> h.typicalWait() > 0.5)
                .sorted(Comparator.comparingDouble(HistoricalStatistics.HourStat::typicalWait).reversed()
                        .thenComparingInt(HistoricalStatistics.HourStat::hour))
                .limit(3)
                .map(this::toWindow)
                .toList();
        List<TimeWindow> best = hourly.stream()
                .sorted(Comparator.comparingDouble(HistoricalStatistics.HourStat::typicalWait)
                        .thenComparingInt(HistoricalStatistics.HourStat::hour))
                .limit(3)
                .map(this::toWindow)
                .toList();

        String note = hourly.isEmpty()
                ? "Not enough open-hours history for this weekday (the location may be closed that day)."
                : "Typical waits come from comparable past days; the busiest and quietest hours are not guarantees.";
        return new StatisticsResponse(locationId, weekday, WEEKDAY_NAMES[weekday], days,
                hourlyResponse, peaks, best, note, predictor.model(), DATA_SOURCE, DISCLAIMER);
    }

    private TimeWindow toWindow(HistoricalStatistics.HourStat h) {
        String label = String.format("%02d:00-%02d:00", h.hour(), h.hour() + 1);
        return new TimeWindow(h.hour(), h.hour() + 1, label, round1(h.typicalWait()));
    }

    private static String compare(double current, SlotPrediction typical) {
        double margin = 2.0;
        if (current > typical.high() + margin) {
            return "busier_than_usual";
        }
        if (current < typical.low() - margin) {
            return "quieter_than_usual";
        }
        return "about_usual";
    }

    private boolean isStale(CurrentQueueResponse latest, ZonedDateTime now) {
        long ageMinutes = Duration.between(latest.capturedAt().toInstant(), now.toInstant()).toMinutes();
        return ageMinutes > STALE_AFTER_MINUTES;
    }

    /** Slot start times: the next multiple of stepMinutes after now, for the requested number of hours. */
    private List<ZonedDateTime> slotTimes(ZonedDateTime now, int hours, int stepMinutes) {
        int minutesOfDay = now.getHour() * 60 + now.getMinute();
        int next = (minutesOfDay / stepMinutes + 1) * stepMinutes;
        ZonedDateTime first = now.toLocalDate().atStartOfDay(zone).plusMinutes(next);
        int count = hours * 60 / stepMinutes;
        List<ZonedDateTime> times = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            times.add(first.plusMinutes((long) i * stepMinutes));
        }
        return times;
    }

    private Map<Integer, OpeningHours> openingByWeekday(long locationId) {
        Map<Integer, OpeningHours> map = new HashMap<>();
        for (OpeningHours h : hoursRepository.findByLocationIdOrderByWeekdayAsc(locationId)) {
            map.put((int) h.getWeekday(), h);
        }
        return map;
    }

    private static boolean isOpenAt(Map<Integer, OpeningHours> opening, ZonedDateTime time) {
        OpeningHours h = opening.get(time.getDayOfWeek().getValue() - 1);
        if (h == null || h.isClosed() || h.getOpenTime() == null || h.getCloseTime() == null) {
            return false;
        }
        LocalTime t = time.toLocalTime();
        return !t.isBefore(h.getOpenTime()) && t.isBefore(h.getCloseTime());
    }

    private void requireLocation(long locationId) {
        if (!queueRepository.locationExists(locationId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Location not found");
        }
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}

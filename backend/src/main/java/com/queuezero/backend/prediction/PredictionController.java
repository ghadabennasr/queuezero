package com.queuezero.backend.prediction;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/locations/{id}")
public class PredictionController {

    private final PredictionService service;

    public PredictionController(PredictionService service) {
        this.service = service;
    }

    @GetMapping("/prediction")
    public PredictionResponse prediction(@PathVariable long id) {
        return service.predictNow(id);
    }

    @GetMapping("/prediction/forecast")
    public ForecastResponse forecast(@PathVariable long id,
                                     @RequestParam(defaultValue = "6") int hours,
                                     @RequestParam(defaultValue = "30") int stepMinutes) {
        return service.forecast(id, hours, stepMinutes);
    }

    @GetMapping("/statistics")
    public StatisticsResponse statistics(@PathVariable long id,
                                         @RequestParam(required = false) Integer weekday) {
        return service.statistics(id, weekday);
    }
}

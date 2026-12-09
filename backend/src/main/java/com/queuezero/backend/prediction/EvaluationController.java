package com.queuezero.backend.prediction;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/locations/{id}/prediction")
public class EvaluationController {

    private final EvaluationService service;

    public EvaluationController(EvaluationService service) {
        this.service = service;
    }

    @GetMapping("/evaluation")
    public EvaluationResponse evaluation(@PathVariable long id,
                                         @RequestParam(defaultValue = "7") int days) {
        return service.evaluate(id, days);
    }
}

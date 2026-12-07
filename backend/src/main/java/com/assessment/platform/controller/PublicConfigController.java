package com.assessment.platform.controller;

import com.assessment.platform.config.AppProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/config")
public class PublicConfigController {

    private final AppProperties props;

    public PublicConfigController(AppProperties props) {
        this.props = props;
    }

    @GetMapping("/public")
    public Map<String, Object> publicConfig() {
        return Map.of("pilotMode", props.isPilotMode());
    }
}


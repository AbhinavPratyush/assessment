package com.assessment.platform.controller;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.config.BrandingProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/config")
public class PublicConfigController {

    private final AppProperties props;
    private final BrandingProperties branding;

    public PublicConfigController(AppProperties props) {
        this(props, new BrandingProperties());
    }

    @Autowired
    public PublicConfigController(AppProperties props, BrandingProperties branding) {
        this.props = props;
        this.branding = branding;
    }

    @GetMapping("/public")
    public Map<String, Object> publicConfig() {
        return Map.of(
                "pilotMode", props.isPilotMode(),
                "branding", Map.of(
                        "orgName", branding.getOrgName(),
                        "logoUrl", "/branding/org-logo.png",
                        "logoSmallUrl", "/branding/org-logo-small.png"
                )
        );
    }
}

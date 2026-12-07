package com.assessment.platform.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "app.scoring")
public class ScoringConfigProperties {

    private Map<String, String> defaultPoles = new LinkedHashMap<>(Map.of(
            "EI", "I",
            "SN", "N",
            "TF", "F",
            "JP", "P"
    ));

    private double balancedMax = 56.9999;
    private double slightMax = 69.9999;
    private double clearMax = 84.9999;

    public Map<String, String> getDefaultPoles() { return defaultPoles; }
    public void setDefaultPoles(Map<String, String> defaultPoles) { this.defaultPoles = defaultPoles; }
    public double getBalancedMax() { return balancedMax; }
    public void setBalancedMax(double balancedMax) { this.balancedMax = balancedMax; }
    public double getSlightMax() { return slightMax; }
    public void setSlightMax(double slightMax) { this.slightMax = slightMax; }
    public double getClearMax() { return clearMax; }
    public void setClearMax(double clearMax) { this.clearMax = clearMax; }
}


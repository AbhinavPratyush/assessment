package com.assessment.platform.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "branding")
public class BrandingProperties {

    private String orgName = "[School / Organisation name and contact]";
    private String logo = "classpath:branding/org-logo.png";
    private String logoSmall = "classpath:branding/org-logo-small.png";
    private String watermark = "classpath:branding/org-logo-watermark.png";

    public String getOrgName() { return orgName; }
    public void setOrgName(String orgName) { this.orgName = orgName; }
    public String getLogo() { return logo; }
    public void setLogo(String logo) { this.logo = logo; }
    public String getLogoSmall() { return logoSmall; }
    public void setLogoSmall(String logoSmall) { this.logoSmall = logoSmall; }
    public String getWatermark() { return watermark; }
    public void setWatermark(String watermark) { this.watermark = watermark; }
}


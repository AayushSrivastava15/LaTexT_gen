package com.app.pdf.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "app.pdf")
public class PdfProcessingProperties {

    private long maxSizeMb = 20;
    private int maxPages = 50;
    private List<String> allowedMimeTypes = List.of("application/pdf");
    private double columnGapThreshold = 30.0;
    private double headingScoreThreshold = 50.0;

    public long getMaxSizeMb() {
        return maxSizeMb;
    }

    public void setMaxSizeMb(long maxSizeMb) {
        this.maxSizeMb = maxSizeMb;
    }

    public int getMaxPages() {
        return maxPages;
    }

    public void setMaxPages(int maxPages) {
        this.maxPages = maxPages;
    }

    public List<String> getAllowedMimeTypes() {
        return allowedMimeTypes;
    }

    public void setAllowedMimeTypes(List<String> allowedMimeTypes) {
        this.allowedMimeTypes = allowedMimeTypes;
    }

    public double getColumnGapThreshold() {
        return columnGapThreshold;
    }

    public void setColumnGapThreshold(double columnGapThreshold) {
        this.columnGapThreshold = columnGapThreshold;
    }

    public double getHeadingScoreThreshold() {
        return headingScoreThreshold;
    }

    public void setHeadingScoreThreshold(double headingScoreThreshold) {
        this.headingScoreThreshold = headingScoreThreshold;
    }

    public long getMaxSizeBytes() {
        return maxSizeMb * 1024 * 1024;
    }
}

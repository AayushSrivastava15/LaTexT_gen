package com.app.latex.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app.latex")
public class LatexCompilationProperties {

    private String compiler = "xelatex";
    private String mode = "auto"; // "auto" | "docker" | "mock"
    private int timeoutSeconds = 20;
    private int maxOutputMb = 10;
    private int maxLogMb = 5;
    private int maxConcurrentJobs = 5;
    private String dockerImage = "reverse-overleaf-compiler:latest";
    private String cpuLimit = "1.5";
    private String memoryLimit = "512m";
    private int pidsLimit = 64;

    public String getCompiler() {
        return compiler;
    }

    public void setCompiler(String compiler) {
        this.compiler = compiler;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public int getMaxOutputMb() {
        return maxOutputMb;
    }

    public void setMaxOutputMb(int maxOutputMb) {
        this.maxOutputMb = maxOutputMb;
    }

    public int getMaxLogMb() {
        return maxLogMb;
    }

    public void setMaxLogMb(int maxLogMb) {
        this.maxLogMb = maxLogMb;
    }

    public int getMaxConcurrentJobs() {
        return maxConcurrentJobs;
    }

    public void setMaxConcurrentJobs(int maxConcurrentJobs) {
        this.maxConcurrentJobs = maxConcurrentJobs;
    }

    public String getDockerImage() {
        return dockerImage;
    }

    public void setDockerImage(String dockerImage) {
        this.dockerImage = dockerImage;
    }

    public String getCpuLimit() {
        return cpuLimit;
    }

    public void setCpuLimit(String cpuLimit) {
        this.cpuLimit = cpuLimit;
    }

    public String getMemoryLimit() {
        return memoryLimit;
    }

    public void setMemoryLimit(String memoryLimit) {
        this.memoryLimit = memoryLimit;
    }

    public int getPidsLimit() {
        return pidsLimit;
    }

    public void setPidsLimit(int pidsLimit) {
        this.pidsLimit = pidsLimit;
    }
}

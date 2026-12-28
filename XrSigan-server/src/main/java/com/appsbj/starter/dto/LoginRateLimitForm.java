package com.appsbj.starter.dto;

/**
 * 系统设置 - 登录限流表单
 */
public class LoginRateLimitForm {

    private boolean enabled = true;
    private boolean failOpen = true;

    private boolean webEnabled = true;
    private boolean webBurstEnabled = true;
    private int webBurstLimit = 2;
    private int webBurstWindowSeconds = 2;
    private boolean webSustainedEnabled = true;
    private int webSustainedLimit = 10;
    private int webSustainedWindowSeconds = 60;
    private int webBlockSeconds = 300;
    private int webMaxFailedAttempts = 5;
    private int webLockDurationSeconds = 1800;

    private boolean apiEnabled = true;
    private boolean apiBurstEnabled = true;
    private int apiBurstLimit = 5;
    private int apiBurstWindowSeconds = 2;
    private boolean apiSustainedEnabled = true;
    private int apiSustainedLimit = 20;
    private int apiSustainedWindowSeconds = 60;
    private int apiBlockSeconds = 300;
    private int apiMaxFailedAttempts = 5;
    private int apiLockDurationSeconds = 1800;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isFailOpen() {
        return failOpen;
    }

    public void setFailOpen(boolean failOpen) {
        this.failOpen = failOpen;
    }

    public boolean isWebEnabled() {
        return webEnabled;
    }

    public void setWebEnabled(boolean webEnabled) {
        this.webEnabled = webEnabled;
    }

    public boolean isWebBurstEnabled() {
        return webBurstEnabled;
    }

    public void setWebBurstEnabled(boolean webBurstEnabled) {
        this.webBurstEnabled = webBurstEnabled;
    }

    public int getWebBurstLimit() {
        return webBurstLimit;
    }

    public void setWebBurstLimit(int webBurstLimit) {
        this.webBurstLimit = webBurstLimit;
    }

    public int getWebBurstWindowSeconds() {
        return webBurstWindowSeconds;
    }

    public void setWebBurstWindowSeconds(int webBurstWindowSeconds) {
        this.webBurstWindowSeconds = webBurstWindowSeconds;
    }

    public boolean isWebSustainedEnabled() {
        return webSustainedEnabled;
    }

    public void setWebSustainedEnabled(boolean webSustainedEnabled) {
        this.webSustainedEnabled = webSustainedEnabled;
    }

    public int getWebSustainedLimit() {
        return webSustainedLimit;
    }

    public void setWebSustainedLimit(int webSustainedLimit) {
        this.webSustainedLimit = webSustainedLimit;
    }

    public int getWebSustainedWindowSeconds() {
        return webSustainedWindowSeconds;
    }

    public void setWebSustainedWindowSeconds(int webSustainedWindowSeconds) {
        this.webSustainedWindowSeconds = webSustainedWindowSeconds;
    }

    public int getWebBlockSeconds() {
        return webBlockSeconds;
    }

    public void setWebBlockSeconds(int webBlockSeconds) {
        this.webBlockSeconds = webBlockSeconds;
    }

    public int getWebMaxFailedAttempts() {
        return webMaxFailedAttempts;
    }

    public void setWebMaxFailedAttempts(int webMaxFailedAttempts) {
        this.webMaxFailedAttempts = webMaxFailedAttempts;
    }

    public int getWebLockDurationSeconds() {
        return webLockDurationSeconds;
    }

    public void setWebLockDurationSeconds(int webLockDurationSeconds) {
        this.webLockDurationSeconds = webLockDurationSeconds;
    }

    public boolean isApiEnabled() {
        return apiEnabled;
    }

    public void setApiEnabled(boolean apiEnabled) {
        this.apiEnabled = apiEnabled;
    }

    public boolean isApiBurstEnabled() {
        return apiBurstEnabled;
    }

    public void setApiBurstEnabled(boolean apiBurstEnabled) {
        this.apiBurstEnabled = apiBurstEnabled;
    }

    public int getApiBurstLimit() {
        return apiBurstLimit;
    }

    public void setApiBurstLimit(int apiBurstLimit) {
        this.apiBurstLimit = apiBurstLimit;
    }

    public int getApiBurstWindowSeconds() {
        return apiBurstWindowSeconds;
    }

    public void setApiBurstWindowSeconds(int apiBurstWindowSeconds) {
        this.apiBurstWindowSeconds = apiBurstWindowSeconds;
    }

    public boolean isApiSustainedEnabled() {
        return apiSustainedEnabled;
    }

    public void setApiSustainedEnabled(boolean apiSustainedEnabled) {
        this.apiSustainedEnabled = apiSustainedEnabled;
    }

    public int getApiSustainedLimit() {
        return apiSustainedLimit;
    }

    public void setApiSustainedLimit(int apiSustainedLimit) {
        this.apiSustainedLimit = apiSustainedLimit;
    }

    public int getApiSustainedWindowSeconds() {
        return apiSustainedWindowSeconds;
    }

    public void setApiSustainedWindowSeconds(int apiSustainedWindowSeconds) {
        this.apiSustainedWindowSeconds = apiSustainedWindowSeconds;
    }

    public int getApiBlockSeconds() {
        return apiBlockSeconds;
    }

    public void setApiBlockSeconds(int apiBlockSeconds) {
        this.apiBlockSeconds = apiBlockSeconds;
    }

    public int getApiMaxFailedAttempts() {
        return apiMaxFailedAttempts;
    }

    public void setApiMaxFailedAttempts(int apiMaxFailedAttempts) {
        this.apiMaxFailedAttempts = apiMaxFailedAttempts;
    }

    public int getApiLockDurationSeconds() {
        return apiLockDurationSeconds;
    }

    public void setApiLockDurationSeconds(int apiLockDurationSeconds) {
        this.apiLockDurationSeconds = apiLockDurationSeconds;
    }
}

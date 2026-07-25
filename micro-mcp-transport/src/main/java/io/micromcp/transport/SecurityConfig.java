package io.micromcp.transport;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SecurityConfig {

    private boolean enabled = false;
    private String bearerToken = "";
    private List<String> allowedOrigins = new ArrayList<String>();

    // API key authentication: apiKey -> principal
    private Map<String, String> apiKeys = new HashMap<String, String>();

    // Role-based authorization: principal -> roles
    private Map<String, List<String>> userRoles = new HashMap<String, List<String>>();

    // Role permissions: role -> ["resourcePattern:action"]
    private Map<String, List<String>> rolePermissions = new HashMap<String, List<String>>();

    // Direct ACL: principal -> ["resourcePattern:action"]
    private Map<String, List<String>> acl = new HashMap<String, List<String>>();

    // Rate limiting
    private boolean rateLimitEnabled = false;
    private int rateLimitMaxRequests = 100;
    private long rateLimitWindowMs = 60000;
    private String rateLimitKeyStrategy = "BY_SESSION";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getBearerToken() {
        return bearerToken;
    }

    public void setBearerToken(String bearerToken) {
        this.bearerToken = bearerToken;
    }

    public List<String> getAllowedOrigins() {
        return allowedOrigins;
    }

    public void setAllowedOrigins(List<String> allowedOrigins) {
        this.allowedOrigins = allowedOrigins != null ? allowedOrigins : new ArrayList<String>();
    }

    public Map<String, String> getApiKeys() {
        return apiKeys;
    }

    public void setApiKeys(Map<String, String> apiKeys) {
        this.apiKeys = apiKeys != null ? apiKeys : new HashMap<String, String>();
    }

    public Map<String, List<String>> getUserRoles() {
        return userRoles;
    }

    public void setUserRoles(Map<String, List<String>> userRoles) {
        this.userRoles = userRoles != null ? userRoles : new HashMap<String, List<String>>();
    }

    public Map<String, List<String>> getRolePermissions() {
        return rolePermissions;
    }

    public void setRolePermissions(Map<String, List<String>> rolePermissions) {
        this.rolePermissions = rolePermissions != null ? rolePermissions : new HashMap<String, List<String>>();
    }

    public Map<String, List<String>> getAcl() {
        return acl;
    }

    public void setAcl(Map<String, List<String>> acl) {
        this.acl = acl != null ? acl : new HashMap<String, List<String>>();
    }

    public boolean isRateLimitEnabled() {
        return rateLimitEnabled;
    }

    public void setRateLimitEnabled(boolean rateLimitEnabled) {
        this.rateLimitEnabled = rateLimitEnabled;
    }

    public int getRateLimitMaxRequests() {
        return rateLimitMaxRequests;
    }

    public void setRateLimitMaxRequests(int rateLimitMaxRequests) {
        this.rateLimitMaxRequests = rateLimitMaxRequests;
    }

    public long getRateLimitWindowMs() {
        return rateLimitWindowMs;
    }

    public void setRateLimitWindowMs(long rateLimitWindowMs) {
        this.rateLimitWindowMs = rateLimitWindowMs;
    }

    public String getRateLimitKeyStrategy() {
        return rateLimitKeyStrategy;
    }

    public void setRateLimitKeyStrategy(String rateLimitKeyStrategy) {
        this.rateLimitKeyStrategy = rateLimitKeyStrategy != null ? rateLimitKeyStrategy : "BY_SESSION";
    }
}

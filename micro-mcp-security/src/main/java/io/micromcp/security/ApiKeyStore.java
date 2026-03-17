package io.micromcp.security;

import java.util.*;

public class ApiKeyStore {
    private final Map<String, List<String>> keyToRoles = new HashMap<>();

    public void addKey(String key, List<String> roles) {
        keyToRoles.put(key, new ArrayList<>(roles));
    }

    public boolean isValid(String key) { return keyToRoles.containsKey(key); }

    public List<String> getRoles(String key) {
        return keyToRoles.getOrDefault(key, Collections.emptyList());
    }
}

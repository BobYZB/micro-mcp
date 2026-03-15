package io.micromcp.config;

import java.util.ArrayList;
import java.util.List;

public class ScannerConfig {
    private List<String> basePackages = new ArrayList<String>();
    private boolean recursive = true;

    public List<String> getBasePackages() {
        return basePackages;
    }

    public void setBasePackages(List<String> basePackages) {
        this.basePackages = basePackages;
    }

    public boolean isRecursive() {
        return recursive;
    }

    public void setRecursive(boolean recursive) {
        this.recursive = recursive;
    }
}

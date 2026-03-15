package io.micromcp.core;

@FunctionalInterface
public interface ResourceReader {
    ResourceContent read(String uri) throws ResourceReadException;
}

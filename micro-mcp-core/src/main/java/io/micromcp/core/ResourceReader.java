package io.micromcp.core;

/**
 * Functional interface for reading an MCP resource.
 */
public interface ResourceReader {

    /**
     * Reads the resource at the given URI.
     *
     * @param uri the resource URI
     * @return    the resource content
     * @throws ResourceReadException if the resource cannot be read
     */
    ResourceContent read(String uri) throws ResourceReadException;
}

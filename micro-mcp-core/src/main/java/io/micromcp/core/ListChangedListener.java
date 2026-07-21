package io.micromcp.core;

/**
 * Listener for registry list changes.
 */
public interface ListChangedListener {

    void onListChanged(String listName);
}

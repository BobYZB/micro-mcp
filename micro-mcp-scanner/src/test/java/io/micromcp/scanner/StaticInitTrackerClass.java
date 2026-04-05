package io.micromcp.scanner;

/**
 * Helper class used to verify that ClassScanner does NOT trigger static initializers.
 * The static block sets `initialized = true`; if ClassScanner uses
 * Class.forName(name, false, loader), the static block will not run.
 */
public class StaticInitTrackerClass {

    public static boolean initialized = false;

    static {
        initialized = true;
    }
}

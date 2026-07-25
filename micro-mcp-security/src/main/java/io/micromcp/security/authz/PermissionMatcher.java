package io.micromcp.security.authz;

/**
 * Matches permission strings of the form {@code resourcePattern:action}.
 */
final class PermissionMatcher {

    private PermissionMatcher() {
    }

    /**
     * Returns true if {@code permission} matches the given resource and action.
     *
     * <p>Permissions use the format {@code resourcePattern:action}. A trailing
     * {@code *} in the resource pattern matches any suffix. The action must match
     * exactly unless the permission action is {@code *}.
     */
    static boolean matches(String permission, String resource, String action) {
        if (permission == null || resource == null || action == null) {
            return false;
        }
        int colon = permission.indexOf(':');
        if (colon < 0) {
            return false;
        }
        String resourcePattern = permission.substring(0, colon);
        String actionPattern = permission.substring(colon + 1);

        if (!matchResource(resourcePattern, resource)) {
            return false;
        }
        return "*".equals(actionPattern) || action.equals(actionPattern);
    }

    private static boolean matchResource(String pattern, String resource) {
        if (pattern.endsWith("*")) {
            String prefix = pattern.substring(0, pattern.length() - 1);
            return resource.startsWith(prefix);
        }
        return pattern.equals(resource);
    }
}

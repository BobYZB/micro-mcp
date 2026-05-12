package io.micromcp.adapter.rest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Intermediate representation of a discovered REST endpoint.
 */
public class RestEndpointDescriptor {

    private final String httpMethod;
    private final String path;
    private final String description;
    private final List<RestParameter> parameters;
    private final RestRequestBody requestBody;

    private RestEndpointDescriptor(Builder builder) {
        this.httpMethod = builder.httpMethod;
        this.path = builder.path;
        this.description = builder.description;
        this.parameters = builder.parameters.isEmpty()
                ? Collections.<RestParameter>emptyList()
                : Collections.unmodifiableList(new ArrayList<RestParameter>(builder.parameters));
        this.requestBody = builder.requestBody;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getHttpMethod() {
        return httpMethod;
    }

    public String getPath() {
        return path;
    }

    public String getDescription() {
        return description;
    }

    public List<RestParameter> getParameters() {
        return parameters;
    }

    public RestRequestBody getRequestBody() {
        return requestBody;
    }

    public static final class Builder {
        private String httpMethod;
        private String path;
        private String description;
        private List<RestParameter> parameters = new ArrayList<RestParameter>();
        private RestRequestBody requestBody;

        private Builder() {
        }

        public Builder httpMethod(String httpMethod) {
            this.httpMethod = httpMethod;
            return this;
        }

        public Builder path(String path) {
            this.path = path;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder parameters(List<RestParameter> parameters) {
            this.parameters = new ArrayList<RestParameter>(parameters);
            return this;
        }

        public Builder requestBody(RestRequestBody requestBody) {
            this.requestBody = requestBody;
            return this;
        }

        public RestEndpointDescriptor build() {
            return new RestEndpointDescriptor(this);
        }
    }
}

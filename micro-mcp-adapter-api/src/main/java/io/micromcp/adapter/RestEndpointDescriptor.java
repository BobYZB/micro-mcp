package io.micromcp.adapter;

import java.util.HashMap;
import java.util.Map;

public class RestEndpointDescriptor {
    private String method;
    private String path;
    private String operationId;
    private String description;
    private Map<String, ParameterDescriptor> parameters = new HashMap<>();
    private RequestBodyDescriptor requestBody;

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getOperationId() {
        return operationId;
    }

    public void setOperationId(String operationId) {
        this.operationId = operationId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Map<String, ParameterDescriptor> getParameters() {
        return parameters;
    }

    public void setParameters(Map<String, ParameterDescriptor> parameters) {
        this.parameters = parameters;
    }

    public RequestBodyDescriptor getRequestBody() {
        return requestBody;
    }

    public void setRequestBody(RequestBodyDescriptor requestBody) {
        this.requestBody = requestBody;
    }
}

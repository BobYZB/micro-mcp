package io.micromcp.adapter.rest;

import io.micromcp.adapter.*;
import com.google.gson.*;
import java.util.*;

public class OpenApiDiscoveryStrategy implements DiscoveryStrategy {

    @Override
    public String getName() { return "openapi"; }

    @Override
    public List<RestEndpointDescriptor> discover(DiscoveryContext context) {
        String baseUrl = context.getConfig() != null ? context.getConfig().getBaseUrl() : "";
        List<RestEndpointDescriptor> result = new ArrayList<>();
        try {
            SimpleHttpClient client = new SimpleHttpClient(baseUrl, 5000, 5000);
            String json = client.execute("GET", "/v3/api-docs", Collections.emptyMap(), null);
            if (json == null || json.isEmpty()) return result;

            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (!root.has("paths")) return result;

            for (Map.Entry<String, JsonElement> pathEntry : root.getAsJsonObject("paths").entrySet()) {
                String path = pathEntry.getKey();
                JsonObject methods = pathEntry.getValue().getAsJsonObject();
                for (Map.Entry<String, JsonElement> methodEntry : methods.entrySet()) {
                    String httpMethod = methodEntry.getKey().toUpperCase();
                    if (!isHttpMethod(httpMethod)) continue;

                    JsonObject op = methodEntry.getValue().getAsJsonObject();
                    RestEndpointDescriptor desc = new RestEndpointDescriptor();
                    desc.setPath(path);
                    desc.setMethod(httpMethod);
                    desc.setOperationId(op.has("operationId")
                            ? op.get("operationId").getAsString()
                            : deriveOperationId(httpMethod, path));
                    if (op.has("summary")) desc.setDescription(op.get("summary").getAsString());

                    Map<String, ParameterDescriptor> params = new LinkedHashMap<>();
                    if (op.has("parameters")) {
                        for (JsonElement pe : op.getAsJsonArray("parameters")) {
                            JsonObject p = pe.getAsJsonObject();
                            ParameterDescriptor pd = new ParameterDescriptor();
                            String name = p.has("name") ? p.get("name").getAsString() : "";
                            pd.setName(name);
                            pd.setIn(p.has("in") ? p.get("in").getAsString() : "query");
                            pd.setRequired(p.has("required") && p.get("required").getAsBoolean());
                            if (p.has("schema")) {
                                JsonObject s = p.getAsJsonObject("schema");
                                pd.setType(s.has("type") ? s.get("type").getAsString() : "string");
                            }
                            params.put(name, pd);
                        }
                    }
                    desc.setParameters(params);

                    if (op.has("requestBody")) {
                        JsonObject rb = op.getAsJsonObject("requestBody");
                        RequestBodyDescriptor rbd = new RequestBodyDescriptor();
                        if (rb.has("content")) {
                            JsonObject schema = extractSchema(rb.getAsJsonObject("content"));
                            if (schema != null && schema.has("properties")) {
                                Map<String, String> props = new LinkedHashMap<>();
                                boolean simple = true;
                                for (Map.Entry<String, JsonElement> prop : schema.getAsJsonObject("properties").entrySet()) {
                                    JsonObject ps = prop.getValue().getAsJsonObject();
                                    String type = ps.has("type") ? ps.get("type").getAsString() : "string";
                                    if ("object".equals(type) || "array".equals(type)) simple = false;
                                    props.put(prop.getKey(), type);
                                }
                                rbd.setProperties(props);
                                rbd.setSimple(simple);
                            }
                        }
                        desc.setRequestBody(rbd);
                    }
                    result.add(desc);
                }
            }
        } catch (Exception ignored) {}
        return result;
    }

    private boolean isHttpMethod(String m) {
        return m.equals("GET") || m.equals("POST") || m.equals("PUT")
                || m.equals("DELETE") || m.equals("PATCH");
    }

    private JsonObject extractSchema(JsonObject content) {
        for (Map.Entry<String, JsonElement> e : content.entrySet()) {
            JsonObject mt = e.getValue().getAsJsonObject();
            if (mt.has("schema")) return mt.getAsJsonObject("schema");
        }
        return null;
    }

    private String deriveOperationId(String method, String path) {
        String resource = path.replaceAll("\\{[^}]+\\}", "").replaceAll("/+", "_")
                .replaceAll("^_|_$", "").replaceAll("_+", "_");
        boolean hasPathParam = path.contains("{");
        switch (method) {
            case "GET":    return hasPathParam ? resource + "_getById" : resource + "_list";
            case "POST":   return resource + "_create";
            case "PUT":    return resource + "_updateById";
            case "DELETE": return resource + "_deleteById";
            case "PATCH":  return resource + "_patchById";
            default:       return resource + "_" + method.toLowerCase();
        }
    }
}

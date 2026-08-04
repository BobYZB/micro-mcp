package io.micromcp.protocol;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for batch JSON-RPC decoding with per-element validation.
 */
public class JsonRpcBatchCodecTest {

    private JsonRpcCodec codec;

    @Before
    public void setUp() {
        codec = new JsonRpcCodec();
    }

    @Test
    public void batchAllValidReturnsRequests() throws JsonRpcException {
        String json = "[{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"},"
                + "{\"jsonrpc\":\"2.0\",\"id\":\"two\",\"method\":\"tools/list\"}]";

        List<JsonRpcBatchEntry> entries = codec.decodeBatch(json);

        assertEquals(2, entries.size());
        assertTrue(entries.get(0).isValid());
        assertEquals(1, ((Number) entries.get(0).getRequest().getId()).intValue());
        assertEquals("ping", entries.get(0).getRequest().getMethod());
        assertTrue(entries.get(1).isValid());
        assertEquals("two", entries.get(1).getRequest().getId());
    }

    @Test
    public void batchWithInvalidItemReturnsErrorEntry() throws JsonRpcException {
        String json = "[{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"},"
                + "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":123}]";

        List<JsonRpcBatchEntry> entries = codec.decodeBatch(json);

        assertEquals(2, entries.size());
        assertTrue(entries.get(0).isValid());
        assertFalse(entries.get(1).isValid());
        assertEquals(JsonRpcError.INVALID_REQUEST, entries.get(1).getError().getCode());
        assertEquals(2, ((Number) entries.get(1).getId()).intValue());
    }

    @Test
    public void batchWithMissingMethodReturnsErrorEntryWithId() throws JsonRpcException {
        String json = "[{\"jsonrpc\":\"2.0\",\"id\":\"req-1\"}]";

        List<JsonRpcBatchEntry> entries = codec.decodeBatch(json);

        assertEquals(1, entries.size());
        assertFalse(entries.get(0).isValid());
        assertEquals("req-1", entries.get(0).getId());
        assertEquals(JsonRpcError.INVALID_REQUEST, entries.get(0).getError().getCode());
    }

    @Test
    public void batchWithInvalidJsonrpcReturnsErrorEntry() throws JsonRpcException {
        String json = "[{\"jsonrpc\":\"1.0\",\"id\":5,\"method\":\"ping\"}]";

        List<JsonRpcBatchEntry> entries = codec.decodeBatch(json);

        assertEquals(1, entries.size());
        assertFalse(entries.get(0).isValid());
        assertEquals(5, ((Number) entries.get(0).getId()).intValue());
        assertEquals(JsonRpcError.INVALID_REQUEST, entries.get(0).getError().getCode());
    }

    @Test
    public void batchWithInvalidParamsReturnsErrorEntry() throws JsonRpcException {
        String json = "[{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"ping\",\"params\":[]}]";

        List<JsonRpcBatchEntry> entries = codec.decodeBatch(json);

        assertEquals(1, entries.size());
        assertFalse(entries.get(0).isValid());
        assertEquals(7, ((Number) entries.get(0).getId()).intValue());
        assertEquals(JsonRpcError.INVALID_REQUEST, entries.get(0).getError().getCode());
    }

    @Test
    public void batchWithInvalidIdReturnsErrorEntryWithNullId() throws JsonRpcException {
        String json = "[{\"jsonrpc\":\"2.0\",\"id\":{\"x\":1},\"method\":\"ping\"}]";

        List<JsonRpcBatchEntry> entries = codec.decodeBatch(json);

        assertEquals(1, entries.size());
        assertFalse(entries.get(0).isValid());
        assertNull(entries.get(0).getId());
        assertEquals(JsonRpcError.INVALID_REQUEST, entries.get(0).getError().getCode());
    }

    @Test
    public void singleInvalidObjectReturnsOneErrorEntry() throws JsonRpcException {
        String json = "{\"jsonrpc\":\"2.0\",\"id\":9,\"method\":\"\"}";

        List<JsonRpcBatchEntry> entries = codec.decodeBatch(json);

        assertEquals(1, entries.size());
        assertFalse(entries.get(0).isValid());
        assertEquals(9, ((Number) entries.get(0).getId()).intValue());
    }

    @Test
    public void batchNotificationIsValidButHasNoId() throws JsonRpcException {
        String json = "[{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}]";

        List<JsonRpcBatchEntry> entries = codec.decodeBatch(json);

        assertEquals(1, entries.size());
        assertTrue(entries.get(0).isValid());
        assertNotNull(entries.get(0).getRequest());
        assertNull(entries.get(0).getRequest().getId());
    }

    @Test
    public void batchMixOfValidAndInvalidProducesCorrespondingEntries() throws JsonRpcException {
        String json = "[{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"},"
                + "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"},"
                + "{\"jsonrpc\":\"2.0\",\"id\":3,\"params\":{}},"
                + "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}]";

        List<JsonRpcBatchEntry> entries = codec.decodeBatch(json);

        assertEquals(4, entries.size());
        assertTrue(entries.get(0).isValid());
        assertTrue(entries.get(1).isValid());
        assertFalse(entries.get(2).isValid());
        assertEquals(3, ((Number) entries.get(2).getId()).intValue());
        assertTrue(entries.get(3).isValid());
        assertNull(entries.get(3).getRequest().getId());
    }

    @Test(expected = JsonRpcException.class)
    public void emptyBatchThrowsInvalidRequest() throws JsonRpcException {
        codec.decodeBatch("[]");
    }

    @Test(expected = JsonRpcException.class)
    public void invalidTopLevelJsonThrowsParseError() throws JsonRpcException {
        codec.decodeBatch("{broken json");
    }
}

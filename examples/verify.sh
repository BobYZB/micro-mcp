#!/bin/bash
set -e

BASE="http://localhost:8080/mcp"
echo "=== micro-mcp verify.sh ==="

# 1. 建立 SSE 连接，获取 sessionId
echo "[1] Connecting SSE..."
SSE_RESPONSE=$(curl -s --max-time 2 -N "$BASE/sse" 2>/dev/null || true)
SESSION_ID=$(echo "$SSE_RESPONSE" | grep -o '"sessionId":"[^"]*"' | cut -d'"' -f4)
if [ -z "$SESSION_ID" ]; then
  echo "WARN: Could not extract sessionId (server may not be running)"
  SESSION_ID="test-session"
fi
echo "  sessionId=$SESSION_ID"

# 2. initialize
echo "[2] Sending initialize..."
INIT=$(curl -s -X POST "$BASE/messages?sessionId=$SESSION_ID" \
  -H "Content-Type: application/json" \
  -d '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{}}')
echo "  response: $INIT"

# 3. tools/list
echo "[3] Sending tools/list..."
TOOLS=$(curl -s -X POST "$BASE/messages?sessionId=$SESSION_ID" \
  -H "Content-Type: application/json" \
  -d '{"jsonrpc":"2.0","id":2,"method":"tools/list","params":{}}')
echo "  response: $TOOLS"

# 4. tools/call users_list
echo "[4] Calling users_list..."
RESULT=$(curl -s -X POST "$BASE/messages?sessionId=$SESSION_ID" \
  -H "Content-Type: application/json" \
  -d '{"jsonrpc":"2.0","id":3,"method":"tools/call","params":{"name":"users_list","arguments":{}}}')
echo "  response: $RESULT"

echo "=== verify.sh complete ==="

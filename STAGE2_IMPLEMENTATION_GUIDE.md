# Stage 2 Implementation Guide

## Files Created (Stage 2 Only)

### New Java Classes: 9 files
1. **AiProviderConfig.java** - Centralized configuration
2. **AiProviderBase.java** - Abstract base class for providers
3. **AiProviderException.java** - Provider-specific exception
4. **StructuredAiResponse.java** - Enforced response format
5. **AiResponseValidator.java** - Response validation
6. **AiController.java** - New diagnostic endpoints
7. **StructuredAiResponseTest.java** - Unit tests for parsing

### Files Modified: 5 files
1. **OllamaAiProvider.java** - Refactored to extend base class
2. **GroqAiProvider.java** - Full HTTP implementation
3. **GeminiAiProvider.java** - Full HTTP implementation
4. **HuggingFaceAiProvider.java** - Full HTTP implementation
5. **AiRouterService.java** - Enhanced with retry logic
6. **AiService.java** - Enhanced for structured responses
7. **AgentService.java** - Enhanced for action execution
8. **application.properties** - Extended configuration
9. **ExternalApiAiProvider.java** - Deprecated marker only

### New Documentation: 2 files
1. **STAGE2_ARCHITECTURE.md** - Complete architecture guide
2. **STAGE2_IMPLEMENTATION_GUIDE.md** - This file

## Total Lines of Code Added

- **New Code**: ~2,500 lines
- **Modified Code**: ~500 lines
- **Test Code**: ~100 lines
- **Documentation**: ~600 lines

## Key Enhancements

### 1. Provider Implementation

**Before (Stage 1):**
```java
@Component
public class GroqAiProvider implements AiProvider {
    public String ask(String prompt) {
        return externalApiAiProvider.ask(type(), prompt); // Stub!
    }
}
```

**After (Stage 2):**
```java
@Component
public class GroqAiProvider extends AiProviderBase {
    protected String callApi(String prompt) {
        // Actual HTTP call to Groq API
        // Proper authentication
        // Error handling
        // Response parsing
    }
}
```

### 2. Error Handling

**Before:**
```java
catch (Exception ex) {
    log.warn("Provider {} failed: {}", type, ex.getMessage());
}
```

**After:**
```java
catch (AiProviderException ex) {
    log.error("[{}] Provider error: {}", name, ex.getMessage());
    throw ex; // Propagate for retry
} catch (RestClientException ex) {
    log.error("[{}] Connection error: {}", name, ex.getMessage());
    throw new AiProviderException(type, "Failed to connect: " + ex.getMessage(), ex);
}
```

### 3. Response Parsing

**Before:**
```java
String aiRaw = aiService.askAI(input, memoryContext);
var command = commandParser.parse(aiRaw); // Magic string parsing
```

**After:**
```java
StructuredAiResponse aiResponse = aiService.askAI(input, memoryContext);
// Strongly typed, validated, parsed
AgentAction action = parseAction(aiResponse.action());
String title = aiResponse.title(); // No null pointer surprises
```

### 4. Configuration Management

**Before:**
```java
@Value("${jarvis.ai.groq.enabled:false}")
private boolean groqEnabled;
// ... repeated 20+ times across classes
```

**After:**
```java
private final AiProviderConfig config; // Injected once
// Access: config.isGroqEnabled(), config.getGroqApiKey(), etc.
```

### 5. Logging

**Before:**
```
Provider OLLAMA failed: null
```

**After:**
```
Attempt 1/2: Trying provider GROQ
[GROQ] Calling endpoint: https://api.groq.com/openai/v1/chat/completions
[GROQ] Response length: 287
Unable to connect to Groq. Fallback to Gemini.
```

## Integration Points

### For Existing Code

**AgentController** → Still works the same:
```java
@PostMapping("/ask")
public ResponseEntity<AgentResultDto> ask(
    @AuthenticationPrincipal JarvisUserPrincipal principal,
    @Valid @RequestBody AgentRequestDto request) {
    AgentResultDto response = agentService.process(request.input(), principal.userId());
    return ResponseEntity.ok(response);
}
```

No changes needed - AgentService handles everything internally.

**TaskController** and **UserController** → Unchanged, fully compatible.

**Memory System** → Enhanced AgentService integration:
```java
memoryService.addUserInput(userId, input);
StructuredAiResponse aiResponse = aiService.askAI(input, memoryContext);
// ... execute action ...
memoryService.addAgentOutput(userId, result.message());
```

### New Endpoints

**GET /api/ai/status** - Check provider health
```bash
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/ai/status
```

Response:
```json
{
  "OLLAMA": {
    "enabled": true,
    "type": "OllamaAiProvider"
  },
  "GROQ": {
    "enabled": false,
    "type": "GroqAiProvider"
  },
  "GEMINI": {
    "enabled": false,
    "type": "GeminiAiProvider"
  },
  "HUGGING_FACE": {
    "enabled": false,
    "type": "HuggingFaceAiProvider"
  }
}
```

**POST /api/ai/test** - Test routing
```bash
curl -X POST \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"prompt":"test"}' \
  http://localhost:8080/api/ai/test
```

## Enabling Providers

### Quick Start - Local Only (Default)

No configuration needed! Ollama runs by default:

```bash
cd D:\Jarvis
.\mvnw.cmd spring-boot:run
```

### Enable Groq

1. Get API key from https://console.groq.com
2. Set environment variable or property:

**Windows (PowerShell):**
```powershell
$env:JARVIS_AI_GROQ_ENABLED="true"
$env:JARVIS_AI_GROQ_API_KEY="your-api-key"
.\mvnw.cmd spring-boot:run
```

**Linux/Mac:**
```bash
export JARVIS_AI_GROQ_ENABLED=true
export JARVIS_AI_GROQ_API_KEY=your-api-key
./mvnw spring-boot:run
```

**Docker:**
```dockerfile
ENV JARVIS_AI_GROQ_ENABLED=true
ENV JARVIS_AI_GROQ_API_KEY=your-api-key
```

### Enable Gemini

1. Get API key from https://ai.google.dev
2. Set environment:

```powershell
$env:JARVIS_AI_GEMINI_ENABLED="true"
$env:JARVIS_AI_GEMINI_API_KEY="your-api-key"
```

### Enable HuggingFace

1. Get API key from https://huggingface.co/settings/tokens
2. Set environment:

```powershell
$env:JARVIS_AI_HUGGING_FACE_ENABLED="true"
$env:JARVIS_AI_HUGGING_FACE_API_KEY="your-api-key"
$env:JARVIS_AI_HUGGING_FACE_MODEL="mistralai/Mistral-7B-Instruct-v0.2"
```

## Testing Providers

### Test Ollama (Local)

```bash
# Make sure Ollama is running
ollama serve

# In another terminal
curl http://localhost:11434/api/generate \
  -d '{
    "model": "llama3.2",
    "prompt": "Say hello",
    "stream": false
  }'
```

### Test Groq

```bash
curl https://api.groq.com/openai/v1/chat/completions \
  -H "Authorization: Bearer $GROQ_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "llama-3.1-8b-instant",
    "messages": [{"role":"user","content":"Say hello"}]
  }'
```

### Test via JARVIS

```bash
# Register and login
curl -X POST http://localhost:8080/api/users/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Test","email":"test@example.com","password":"Test123456"}'

curl -X POST http://localhost:8080/api/users/login \
  -H "Content-Type: application/json" \
  -d '{"email":"test@example.com","password":"Test123456"}' \
  | jq .token -r > token.txt

TOKEN=$(cat token.txt)

# Test AI routing
curl -X POST http://localhost:8080/api/ai/test \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"prompt":"what is 2+2"}'

# Check provider status
curl http://localhost:8080/api/ai/status \
  -H "Authorization: Bearer $TOKEN"
```

## Debugging

### Enable DEBUG Logging

In `application.properties`:
```properties
logging.level.Future.Jarvis.ai=DEBUG
logging.level.Future.Jarvis.services=DEBUG
```

Or via environment:
```powershell
$env:LOGGING_LEVEL_FUTURE_JARVIS_AI="DEBUG"
```

### Examine Logs

```bash
# Watch logs in real-time
Get-Content .\spring-boot.log -Wait -Tail 20

# Filter for AI logs
Get-Content .\spring-boot.log | Select-String "\[OLLAMA\]|\[GROQ\]|\[GEMINI\]"
```

### Common Issues

**"No available AI provider could process the request"**
- Check if Ollama is running: `curl http://localhost:11434/api/tags`
- Verify fallback order: check logs for which providers were tried
- Enable DEBUG logging to see detailed failures

**"API key is not configured"**
- Verify environment variable is set
- Reload application after setting env vars
- Check property names match exactly

**"Failed to connect to Groq"**
- Verify network connectivity
- Check API key format (should start with specific prefix)
- Try with curl directly to isolate issue

**Provider disabled in status but set to enabled**
- Configuration might not have loaded
- Check logs for deprecation warnings
- Restart application

## Performance Tuning

### Timeout Configuration

Default: 30 seconds per provider. Adjust in `application.properties`:

```properties
jarvis.ai.ollama.timeout-seconds=60
jarvis.ai.groq.timeout-seconds=30
jarvis.ai.gemini.timeout-seconds=30
jarvis.ai.hugging-face.timeout-seconds=60
```

### Fallback Order Optimization

For fastest responses, order by typical latency:

```properties
jarvis.ai.fallback-order=GROQ,OLLAMA,GEMINI,HUGGING_FACE
```

For reliability (local preference):

```properties
jarvis.ai.fallback-order=OLLAMA,GROQ,GEMINI,HUGGING_FACE
```

### Memory Usage

Agent interactions stored in memory:
```properties
jarvis.memory.short-term-limit=20  # Last 20 entries per user
```

Reduce for memory-constrained environments, increase for better context.

## Migration from Stage 1

### No Migration Needed!

- All endpoint URLs unchanged
- All request/response formats compatible
- Existing code continues to work
- Only internal implementation changed

### Optional: Update Prompt Format

Old agents using AgentCommandParser:
```java
commandParser.parse(aiRaw); // Still works!
```

New agents using StructuredAiResponse:
```java
StructuredAiResponse response = StructuredAiResponse.fromJson(aiRaw); // Better!
```

Both formats are supported. Migrate at your own pace.

## Monitoring & Diagnostics

### Provider Health Check

```java
Map<String, Object> status = aiRouterService.getProviderStatus();
// Use this in health check endpoints
```

### Request Tracing

With enhanced logging:

```
[1] User asks: "create task buy milk"
[2] Memory stores: user input
[3] AiService builds prompt with context
[4] AiRouterService tries: OLLAMA
[5] OllamaAiProvider calls: http://localhost:11434/api/generate
[6] Ollama responds: {"response":"...json..."}
[7] StructuredAiResponse parses: action=CREATE_TASK, title=buy milk
[8] AgentService executes: TaskService.createTask()
[9] Memory stores: agent output
[10] Return: success response
```

All steps visible in DEBUG logs.

## Production Deployment

### Docker Example

```dockerfile
FROM eclipse-temurin:17-jdk-alpine

COPY target/Jarvis-0.0.1-SNAPSHOT.jar app.jar

ENV JARVIS_JWT_SECRET=change-me-min-32-characters-needed
ENV JARVIS_AI_GROQ_ENABLED=true
ENV JARVIS_AI_GROQ_API_KEY=your-api-key
ENV JARVIS_AI_FALLBACK_ORDER=GROQ,OLLAMA
ENV DB_URL=jdbc:mysql://db:3306/jarvis
ENV DB_USERNAME=root
ENV DB_PASSWORD=your-password

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
```

## Rollback Plan

If Stage 2 has issues:

1. Keep Stage 1 binary available
2. All endpoints work the same
3. Revert to previous JAR file
4. No database changes required

```bash
# Keep backup
cp target/Jarvis-Stage1.jar backup/

# To rollback
java -jar backup/Jarvis-Stage1.jar
```

## Support & Troubleshooting

### Logs
- Main: `D:\Jarvis\spring-boot.log`
- Test: `D:\Jarvis\target\surefire-reports/`

### Tests
Run specific test:
```bash
.\mvnw.cmd test -Dtest=StructuredAiResponseTest
```

### Health Check
```bash
curl http://localhost:8080/actuator/health
```

Should return status: UP


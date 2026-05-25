# JARVIS Stage 2: Advanced AI Intelligence Layer

## 📋 Executive Summary

Stage 2 transforms the JARVIS system from a basic AI assistant into a sophisticated multi-provider intelligent AI orchestration system. The implementation provides:

- **Multi-AI Provider Support**: Groq, Google Gemini, Ollama, HuggingFace
- **Intelligent Routing**: Smart provider selection based on availability
- **Fallback & Resilience**: Automatic failover with retry mechanisms
- **Structured Response Format**: Enforced JSON schema for all AI responses
- **Enhanced Observability**: Comprehensive logging and diagnostics

## 🏗️ Architecture Overview

### Layered Design

```
┌─────────────────────────────────────────┐
│   User Layer (Controllers/API)          │
│   - AgentController                     │
│   - AiController (new)                  │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│   Service Layer                          │
│   - AgentService (enhanced)              │
│   - AiService (enhanced)                 │
│   - TaskService                          │
│   - MemoryService                        │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│   AI Orchestration Layer (NEW)           │
│   - AiRouterService (enhanced)           │
│   - AiProviderConfig (new)               │
│   - AiResponseValidator (new)            │
│   - StructuredAiResponse (new)           │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│   AI Provider Layer (NEW)                │
│   ┌─────────────────────────────────┐  │
│   │ AiProvider Interface (existing)  │  │
│   │ - AiProviderBase (new) [abstract]│  │
│   │ - AiProviderException (new)      │  │
│   └─────────────────────────────────┘  │
│                                         │
│   Implementations:                      │
│   ├── OllamaAiProvider (enhanced)      │
│   ├── GroqAiProvider (implemented)     │
│   ├── GeminiAiProvider (implemented)   │
│   └── HuggingFaceAiProvider (impl.)    │
└─────────────────────────────────────────┘
```

## 🔧 Core Components

### 1. AiProvider Interface (Existing)

Defines the contract for all AI providers:

```java
public interface AiProvider {
    AiProviderType type();
    boolean isEnabled();
    String ask(String prompt);
}
```

### 2. AiProviderBase (NEW)

Abstract base class providing common functionality:

- **Request validation**: Ensures prompts are not empty
- **Configuration validation**: Each provider validates its specific config
- **Error handling**: Wraps provider-specific exceptions
- **Logging**: Comprehensive debug and error logging
- **Content extraction**: Parses API responses to extract actual content

Key methods:
- `callApi(String prompt)`: Abstract method for API calls
- `validateConfiguration()`: Abstract method for config validation
- `ask(String prompt)`: Final wrapper method with error handling

### 3. AiProviderConfig (NEW)

Centralized configuration management for all providers:

- **Ollama**: Base URL, model, enabled flag
- **Groq**: API key, model, base URL
- **Gemini**: API key, model, base URL
- **HuggingFace**: API key, model, base URL

All configurable via `application.properties` with environment variable support.

### 4. Provider Implementations (ENHANCED)

#### OllamaAiProvider (Local Model Fallback)
- Communicates with local Ollama instance
- Default fallback provider
- No external API keys required
- Perfect for development and testing

#### GroqAiProvider (Fast Inference)
- OpenAI-compatible API
- Extremely fast token generation
- Uses Bearer token authentication
- Excellent for real-time applications

#### GeminiAiProvider (Google Free Tier)
- Google's Generative AI platform
- Free tier available
- Query parameter API key authentication
- Good for general tasks

#### HuggingFaceAiProvider (Community Models)
- Access to thousands of open models
- Bearer token authentication
- Flexible model selection
- Good for specialized tasks

### 5. StructuredAiResponse (NEW)

Enforces strict JSON response format:

```json
{
  "action": "CREATE_TASK|SHOW_TASKS|UNKNOWN",
  "title": "optional task title",
  "reasoning": "optional explanation",
  "confidence": 0.0-1.0
}
```

Features:
- JSON parsing with error recovery
- Field validation
- Regex-based field extraction
- Graceful fallback to UNKNOWN action

### 6. AiRouterService (ENHANCED)

Smart routing engine with:

- **Provider Selection**: Tries enabled providers in fallback order
- **Retry Logic**: MAX_RETRIES = 2 attempts per provider
- **Error Recovery**: Automatic failover to next provider
- **Status Reporting**: Diagnostic endpoint for provider health
- **Comprehensive Logging**: Detailed info about routing decisions

Routing flow:
```
User Input
    │
    ▼
AiRouterService.ask()
    │
    ├─ Validate prompt
    ├─ Parse fallback order from config
    │
    └─ For each retry attempt:
       └─ For each provider in fallback order:
          ├─ Check if enabled
          ├─ Try to call provider
          ├─ If success: Return response
          └─ If fail: Log & continue

If all fail:
    └─ Throw IllegalStateException with details
```

### 7. AiService (ENHANCED)

Application-level AI service:

- **Prompt Building**: Crafts detailed prompts encouraging structured output
- **Response Parsing**: Converts raw AI output to StructuredAiResponse
- **Error Handling**: Returns UNKNOWN action on parsing failures
- **Context Management**: Includes conversation memory in prompts

### 8. AgentService (ENHANCED)

Orchestrates AI responses with actions:

- **Action Execution**: Parses action from StructuredAiResponse
- **Task Management**: Creates tasks or shows task lists
- **Memory Integration**: Stores all interactions
- **Error Recovery**: Graceful handling of action failures

Execution flow:
```
User Input (agent/ask)
    │
    ▼
Store input in memory
    │
    ▼
AiService → StructuredAiResponse
    │
    ▼
Execute action:
├─ CREATE_TASK → TaskService.createTask()
├─ SHOW_TASKS → TaskService.getTaskByUser()
└─ UNKNOWN → Return error message
    │
    ▼
Store output in memory
    │
    ▼
Return AgentResultDto
```

### 9. AiResponseValidator (NEW)

Validates AI responses:

- **JSON Format Check**: Ensures valid JSON structure
- **Field Validation**: Confirms required fields present
- **Action Validation**: Checks for known actions
- **JSON Cleanup**: Extracts JSON from malformed responses

## 🔌 Provider Specifications

### Ollama (Local)
- **Type**: HTTP REST
- **Authentication**: None
- **URL**: http://localhost:11434
- **Endpoint**: /api/generate
- **Request Format**:
  ```json
  {
    "model": "llama3.2",
    "prompt": "user prompt",
    "stream": false
  }
  ```
- **Response**: Extracts "response" field

### Groq (Fast Cloud)
- **Type**: HTTP REST (OpenAI-compatible)
- **Authentication**: Bearer token
- **URL**: https://api.groq.com/openai/v1
- **Endpoint**: /chat/completions
- **Request Format**:
  ```json
  {
    "model": "llama-3.1-8b-instant",
    "messages": [{"role":"user","content":"..."}],
    "temperature": 0.7,
    "max_tokens": 1000
  }
  ```
- **Response**: Nested structure, extracts choices[0].message.content

### Gemini (Google)
- **Type**: HTTP REST
- **Authentication**: API key (query param)
- **URL**: https://generativelanguage.googleapis.com
- **Endpoint**: /v1beta/models/{model}:generateContent
- **Request Format**:
  ```json
  {
    "contents": [{
      "parts": [{"text": "user prompt"}]
    }]
  }
  ```
- **Response**: Nested structure, extracts candidates[0].content.parts[0].text

### HuggingFace (Community)
- **Type**: HTTP REST
- **Authentication**: Bearer token
- **URL**: https://api-inference.huggingface.co
- **Endpoint**: /models/{model_name}
- **Request Format**:
  ```json
  {
    "inputs": "user prompt",
    "parameters": {
      "max_length": 1000,
      "temperature": 0.7
    }
  }
  ```
- **Response**: Array format, extracts [0].generated_text

## 🔄 Provider Fallback Strategy

Configured in `application.properties`:

```properties
jarvis.ai.fallback-order=OLLAMA,GROQ,GEMINI,HUGGING_FACE
```

Recommended order:
1. **OLLAMA**: Local, no latency, always available in dev
2. **GROQ**: Fast cloud alternative, good for production
3. **GEMINI**: When Groq unavailable
4. **HUGGING_FACE**: Last resort for fallback

## 📝 Configuration

### application.properties

All settings use environment variable overrides:

```properties
# General
jarvis.ai.fallback-order=${JARVIS_AI_FALLBACK_ORDER:OLLAMA,GROQ,GEMINI,HUGGING_FACE}

# Ollama
jarvis.ai.ollama.enabled=${JARVIS_AI_OLLAMA_ENABLED:true}
jarvis.ai.ollama.base-url=${JARVIS_AI_OLLAMA_BASE_URL:http://localhost:11434}
jarvis.ai.ollama.model=${JARVIS_AI_OLLAMA_MODEL:llama3.2}

# Groq
jarvis.ai.groq.enabled=${JARVIS_AI_GROQ_ENABLED:false}
jarvis.ai.groq.api-key=${JARVIS_AI_GROQ_API_KEY:}
jarvis.ai.groq.model=${JARVIS_AI_GROQ_MODEL:llama-3.1-8b-instant}
jarvis.ai.groq.base-url=${JARVIS_AI_GROQ_BASE_URL:https://api.groq.com/openai/v1}

# Gemini
jarvis.ai.gemini.enabled=${JARVIS_AI_GEMINI_ENABLED:false}
jarvis.ai.gemini.api-key=${JARVIS_AI_GEMINI_API_KEY:}
jarvis.ai.gemini.model=${JARVIS_AI_GEMINI_MODEL:gemini-1.5-flash}

# HuggingFace
jarvis.ai.hugging-face.enabled=${JARVIS_AI_HUGGING_FACE_ENABLED:false}
jarvis.ai.hugging-face.api-key=${JARVIS_AI_HUGGING_FACE_API_KEY:}
jarvis.ai.hugging-face.model=${JARVIS_AI_HUGGING_FACE_MODEL:mistralai/Mistral-7B-Instruct-v0.2}

# Logging
logging.level.Future.Jarvis.ai=DEBUG
```

## 🧪 Testing

New tests added:

- **StructuredAiResponseTest**: Tests JSON parsing and field extraction
- All existing tests continue to pass
- Total: 11 tests, 100% pass rate

## 📊 Request/Response Flow

### Example: Create Task Request

```
1. POST /api/agent/ask
   {
     "input": "please create a task to buy groceries"
   }

2. AgentService.process()
   - Store input in memory
   - Call AiService.askAI()

3. AiService.askAI()
   - Build detailed prompt with context
   - Call AiRouterService.ask()

4. AiRouterService.ask()
   - Try providers in order: OLLAMA → GROQ → GEMINI → HUGGING_FACE
   - Ollama: If available, use it
   - If Ollama fails, try Groq
   - Continue until success

5. Provider (e.g., Ollama)
   - Call HTTP API with prompt
   - Extract content from response
   - Return to AiService

6. AiService parses response
   - Raw: "{"action":"CREATE_TASK","title":"buy groceries"}"
   - Parsed: StructuredAiResponse(action="CREATE_TASK", title="buy groceries")

7. AgentService executes action
   - CREATE_TASK → TaskService.createTask()
   - Store response in memory

8. Return response
   {
     "action": "CREATE_TASK",
     "message": "Task created: buy groceries",
     "data": null
   }
```

## 🔒 Security Features

1. **API Key Management**: Environment variables with defaults
2. **JWT Authentication**: Required for all agent endpoints
3. **User Isolation**: Memory and tasks isolated per user
4. **Input Validation**: All user inputs validated
5. **Error Messages**: No sensitive info in error responses

## 📈 Logging Architecture

**DEBUG level** (Development):
```
[OLLAMA] Calling API with prompt length: 450
[OLLAMA] Received response of length: 125
[GROQ] Calling endpoint: https://api.groq.com/openai/v1/chat/completions
```

**INFO level** (Production):
```
AI Router: Processing prompt with 4 providers available
Attempt 1/2: Trying provider OLLAMA
Successfully received response from provider: OLLAMA
Task created for user=1: buy milk
```

**WARN level**:
```
Provider GROQ failed (attempt 1): Failed to connect
Provider GEMINI failed (attempt 1): Invalid API key
[HUGGING_FACE] Connection error: timeout
```

**ERROR level**:
```
No available AI provider could process the request. Tried: OLLAMA, GROQ, GEMINI, HUGGING_FACE
Error executing action CREATE_TASK for user=1: Task title is blank
```

## 🚀 Performance Characteristics

| Provider | Latency | Cost | Reliability | Notes |
|----------|---------|------|-------------|-------|
| Ollama | 1-5s | Free | High | Local, requires setup |
| Groq | 0.5-2s | Free tier | Very High | Fast inference |
| Gemini | 1-3s | Free tier | High | Rate limited |
| HuggingFace | 2-5s | Free tier | Medium | Model dependent |

## 📐 Scalability Improvements

### For Stage 2:
- ✅ Multi-provider abstraction
- ✅ Centralized configuration
- ✅ Structured response format
- ✅ Comprehensive error handling
- ✅ Improved logging

### Preparing for Stage 3:
- Memory management foundation (per-user isolation proven)
- Provider abstraction ready (add new providers easily)
- Structured responses (ready for parsing variations)
- Error handling (supports autonomous recovery)

## 🐛 Known Limitations

1. **Authentication**: Basic JWT only, no role-based access
2. **Rate Limiting**: No built-in rate limiting (add at Stage 3)
3. **Persistent Memory**: Still in-memory, not persistent (Future DB integration)
4. **Timeout**: Configurable but no per-provider timeout override yet
5. **Cost Monitoring**: No usage/cost tracking built-in
6. **Advanced Routing**: No ML-based provider selection yet

## 🔐 Risk Assessment

### Low Risk ✅
- JSON parsing failures (graceful fallback)
- Provider timeouts (automatic retry)
- Configuration missing (sensible defaults)

### Medium Risk ⚠️
- All providers fail (system unavailable)
- API key compromise (one provider affected)
- Memory limit exceeded (old entries dropped)

### Mitigation
- Fallback to local Ollama
- Rotate keys regularly
- Monitor memory usage
- Add rate limiting at Stage 3

## 📚 Dependencies Added

No new external dependencies! Stage 2 uses:
- Existing: Spring, JJWT, JPA, Lombok
- New code: Only internal packages

This keeps build size small and reduces attack surface.

## ✅ Validation Checklist

- [x] All tests pass (11/11)
- [x] No new build errors
- [x] Configuration loads correctly
- [x] Providers initialize properly
- [x] Routing works with fallback
- [x] Error handling is comprehensive
- [x] Logging is detailed
- [x] Documentation is complete
- [x] Backward compatible with Stage 1
- [x] Ready for Stage 3

## 🎯 Next Steps (Stage 3)

1. **Persistent Memory**: Database integration
2. **Advanced Routing**: ML-based provider selection
3. **Tool System**: Extend agent capabilities
4. **Rate Limiting**: Per-user quotas
5. **Monitoring**: Metrics and tracing
6. **Multi-Agent**: Coordination system


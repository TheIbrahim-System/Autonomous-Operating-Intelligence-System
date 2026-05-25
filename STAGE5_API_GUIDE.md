# JARVIS Stage 5: Integration & API Guide

**Date**: May 9, 2026  
**Version**: 1.0  
**Status**: Ready for Integration  

---

## Quick Start Guide

### 1. Authentication

All endpoints require JWT authentication in the `Authorization` header:

```bash
curl -H "Authorization: Bearer <YOUR_JWT_TOKEN>" \
  http://localhost:8080/api/perception/<endpoint>
```

The JWT token should be obtained from the authentication endpoint (Stage 1 or existing system).

---

## ️ Voice Interaction Endpoints

### Start Voice Session
**Endpoint**: `POST /api/perception/voice/session/start`  
**Auth**: Required

**Request**:
```bash
curl -X POST \
  -H "Authorization: Bearer <JWT>" \
  http://localhost:8080/api/perception/voice/session/start
```

**Response**:
```json
{
  "sessionId": "550e8400-e29b-41d4-a716-446655440000",
  "message": "Voice session started"
}
```

---

### Transcribe Audio
**Endpoint**: `POST /api/perception/voice/transcribe`  
**Auth**: Required  
**Content-Type**: multipart/form-data

**Request**:
```bash
curl -X POST \
  -H "Authorization: Bearer <JWT>" \
  -F "audio=@audio_file.wav" \
  -F "language=en" \
  http://localhost:8080/api/perception/voice/transcribe
```

**Response**:
```json
{
  "transcription": "Can you help me with this code?",
  "confidence": 0.95,
  "language": "en",
  "wordCount": 6
}
```

---

### Synthesize Speech
**Endpoint**: `POST /api/perception/voice/synthesize`  
**Auth**: Required  
**Content-Type**: application/json

**Request**:
```bash
curl -X POST \
  -H "Authorization: Bearer <JWT>" \
  -H "Content-Type: application/json" \
  -d '{
    "text": "I will help you with that.",
    "voice": "en-female-default"
  }' \
  http://localhost:8080/api/perception/voice/synthesize
```

**Response**: Binary audio data (WAV format)

---

## ️ Vision & OCR Endpoints

### Analyze Image
**Endpoint**: `POST /api/perception/vision/analyze`  
**Auth**: Required  
**Content-Type**: multipart/form-data

**Request**:
```bash
curl -X POST \
  -H "Authorization: Bearer <JWT>" \
  -F "image=@image_file.jpg" \
  http://localhost:8080/api/perception/vision/analyze
```

**Response**:
```json
{
  "description": "A laptop screen showing code",
  "objects": ["laptop", "code", "keyboard", "monitor"],
  "confidence": 0.87,
  "sceneType": "office_workspace"
}
```

---

### Perform OCR
**Endpoint**: `POST /api/perception/vision/ocr`  
**Auth**: Required  
**Content-Type**: multipart/form-data

**Request**:
```bash
curl -X POST \
  -H "Authorization: Bearer <JWT>" \
  -F "document=@document.pdf" \
  -F "fileType=pdf" \
  http://localhost:8080/api/perception/vision/ocr
```

**Response**:
```json
{
  "text": "Extracted text from document...",
  "confidence": 0.92,
  "language": "en",
  "lineCount": 45
}
```

---

### Analyze Screenshot
**Endpoint**: `POST /api/perception/vision/screenshot`  
**Auth**: Required  
**Content-Type**: multipart/form-data

**Request**:
```bash
curl -X POST \
  -H "Authorization: Bearer <JWT>" \
  -F "screenshot=@screenshot.png" \
  http://localhost:8080/api/perception/vision/screenshot
```

**Response**:
```json
{
  "screenContent": "Text content from screen...",
  "activeApp": "Visual Studio Code",
  "workflow": "code_editing",
  "suggestions": [
    "Use autocomplete",
    "Check syntax highlighting"
  ]
}
```

---

##  Multimodal Endpoints

### Fuse Multimodal Perceptions
**Endpoint**: `POST /api/perception/multimodal/fuse`  
**Auth**: Required  
**Content-Type**: application/json

**Request**:
```bash
curl -X POST \
  -H "Authorization: Bearer <JWT>" \
  -H "Content-Type: application/json" \
  -d '{
    "voice": {
      "transcription": "I cannot understand this error message",
      "confidence": 0.92,
      "language": "en"
    },
    "image": {
      "description": "Error message on screen",
      "objects": ["error_dialog", "button", "code"],
      "confidence": 0.88
    },
    "screen": {
      "content": "ERROR: NullPointerException at line 42",
      "app": "IDE",
      "state": "debugging"
    }
  }' \
  http://localhost:8080/api/perception/multimodal/fuse
```

**Response**:
```json
{
  "contextId": "ctx_550e8400e29b41d4",
  "understanding": "User is debugging code and encountered a NullPointerException that they do not understand",
  "confidence": 0.90,
  "modalities": ["voice", "image", "screen"]
}
```

---

### Get Current Multimodal Context
**Endpoint**: `GET /api/perception/multimodal/current`  
**Auth**: Required

**Request**:
```bash
curl -H "Authorization: Bearer <JWT>" \
  http://localhost:8080/api/perception/multimodal/current
```

**Response**:
```json
{
  "contextId": "ctx_550e8400e29b41d4",
  "understanding": "User is working on code debugging",
  "confidence": 0.89,
  "modalities": ["voice", "image", "screen"],
  "timestamp": "2026-05-09T16:12:42.620+05:00"
}
```

---

##  Environmental Event Endpoints

### Emit Event
**Endpoint**: `POST /api/perception/events/emit`  
**Auth**: Required  
**Content-Type**: application/json

**Request**:
```bash
curl -X POST \
  -H "Authorization: Bearer <JWT>" \
  -H "Content-Type: application/json" \
  -d '{
    "eventType": "APP_SWITCH",
    "eventData": "Switched from IDE to Browser",
    "intensity": 0.7
  }' \
  http://localhost:8080/api/perception/events/emit
```

**Response**:
```json
{
  "eventId": "evt_550e8400e29b41d4",
  "eventType": "APP_SWITCH",
  "timestamp": "2026-05-09T16:12:42.620+05:00"
}
```

---

### Get Pending Events
**Endpoint**: `GET /api/perception/events/pending`  
**Auth**: Required

**Request**:
```bash
curl -H "Authorization: Bearer <JWT>" \
  http://localhost:8080/api/perception/events/pending
```

**Response**:
```json
[
  {
    "eventId": "evt_550e8400e29b41d4",
    "eventType": "APP_SWITCH",
    "intensity": 0.7,
    "timestamp": "2026-05-09T16:12:42.620+05:00"
  },
  {
    "eventId": "evt_550e8400e29b41d5",
    "eventType": "VOICE_ACTIVITY",
    "intensity": 0.9,
    "timestamp": "2026-05-09T16:12:45.620+05:00"
  }
]
```

---

##  Perceptual Memory Endpoints

### Store Perception
**Endpoint**: `POST /api/perception/memory/store`  
**Auth**: Required  
**Content-Type**: multipart/form-data

**Request (Text)**:
```bash
curl -X POST \
  -H "Authorization: Bearer <JWT>" \
  -F "modality=TEXT" \
  -F "text=User is having trouble with async/await syntax" \
  http://localhost:8080/api/perception/memory/store
```

**Request (Content)**:
```bash
curl -X POST \
  -H "Authorization: Bearer <JWT>" \
  -F "modality=IMAGE" \
  -F "content=@screenshot.png" \
  http://localhost:8080/api/perception/memory/store
```

**Response**:
```json
{
  "memoryId": "mem_550e8400e29b41d4",
  "modality": "TEXT",
  "timestamp": "2026-05-09T16:12:42.620+05:00"
}
```

---

### Get Perception Statistics
**Endpoint**: `GET /api/perception/memory/statistics`  
**Auth**: Required

**Request**:
```bash
curl -H "Authorization: Bearer <JWT>" \
  http://localhost:8080/api/perception/memory/statistics
```

**Response**:
```json
{
  "totalPerceptions": 42,
  "byModality": {
    "TEXT": 15,
    "IMAGE": 10,
    "VOICE": 12,
    "SCREENSHOT": 5
  },
  "averageConfidence": 0.87,
  "oldestPerception": "2026-05-01T10:00:00",
  "newestPerception": "2026-05-09T16:12:42"
}
```

---

##  Multimodal Reasoning Endpoints

### Generate Multimodal Response
**Endpoint**: `POST /api/perception/reasoning/response`  
**Auth**: Required  
**Content-Type**: application/json

**Request**:
```bash
curl -X POST \
  -H "Authorization: Bearer <JWT>" \
  -H "Content-Type: application/json" \
  -d '{
    "query": "What am I doing right now?"
  }' \
  http://localhost:8080/api/perception/reasoning/response
```

**Response**:
```json
{
  "response": "Based on the screen content, voice command, and current context, you appear to be debugging a JavaScript application. You mentioned difficulty with async/await syntax, and the IDE shows an active debugging session."
}
```

---

### Answer Question with Multimodal Awareness
**Endpoint**: `POST /api/perception/reasoning/answer`  
**Auth**: Required  
**Content-Type**: application/json

**Request**:
```bash
curl -X POST \
  -H "Authorization: Bearer <JWT>" \
  -H "Content-Type: application/json" \
  -d '{
    "question": "How do I fix this error?"
  }' \
  http://localhost:8080/api/perception/reasoning/answer
```

**Response**:
```json
{
  "answer": "The NullPointerException at line 42 suggests you're accessing a property on an undefined object. Based on your code, you should add a null check before accessing the object properties."
}
```

---

### Generate Insights
**Endpoint**: `GET /api/perception/reasoning/insights`  
**Auth**: Required

**Request**:
```bash
curl -H "Authorization: Bearer <JWT>" \
  http://localhost:8080/api/perception/reasoning/insights
```

**Response**:
```json
{
  "insights": "Over the past hour, you've focused on debugging and testing. Your code activity shows frequent switching between files and debugging tools. You appear most productive when using the IDE with dual monitors. Consider taking a short break - you've been coding for 3 hours straight."
}
```

---

##  Health Check

### Perception System Health
**Endpoint**: `GET /api/perception/health`  
**Auth**: Not required

**Request**:
```bash
curl http://localhost:8080/api/perception/health
```

**Response**:
```json
{
  "status": "Perception system active"
}
```

---

##  Integration Patterns

### Pattern 1: Full Perception Flow
```
1. User speaks → /voice/transcribe
2. Simultaneously capture screen → /vision/screenshot
3. Capture image from camera → /vision/analyze
4. Combine all → /multimodal/fuse
5. Store individual perceptions → /memory/store
6. Emit event → /events/emit
7. Get reasoning → /reasoning/response
```

### Pattern 2: Memory-Based Conversation
```
1. User makes request
2. Query /memory/statistics to understand user context
3. Get recent context → /multimodal/current
4. Get pending events → /events/pending
5. Generate context-aware response → /reasoning/response
6. Store interaction → /memory/store
```

### Pattern 3: Real-Time Monitoring
```
1. Continuously emit environmental events → /events/emit
2. Process pending events → /events/pending
3. Update multimodal context → /multimodal/fuse
4. Generate ongoing insights → /reasoning/insights
```

---

##  Error Handling

### Common Error Responses

**401 Unauthorized**
```json
{
  "error": "Missing or invalid JWT token"
}
```

**400 Bad Request**
```json
{
  "error": "Missing required parameter: modality"
}
```

**500 Internal Server Error**
```json
{
  "error": "Processing failed",
  "details": "Error message details"
}
```

---

##  Testing with cURL

### Test Script
```bash
#!/bin/bash

# Set your JWT token
JWT_TOKEN="your_jwt_token_here"
BASE_URL="http://localhost:8080/api/perception"

echo "Testing Stage 5 Perception Endpoints..."

# Test 1: Health check
echo -e "\n1. Health Check:"
curl $BASE_URL/health

# Test 2: Voice session
echo -e "\n2. Start Voice Session:"
curl -X POST \
  -H "Authorization: Bearer $JWT_TOKEN" \
  $BASE_URL/voice/session/start

# Test 3: Store perception
echo -e "\n3. Store Perception:"
curl -X POST \
  -H "Authorization: Bearer $JWT_TOKEN" \
  -F "modality=TEXT" \
  -F "text=Integration test perception" \
  $BASE_URL/memory/store

# Test 4: Get statistics
echo -e "\n4. Get Memory Statistics:"
curl -H "Authorization: Bearer $JWT_TOKEN" \
  $BASE_URL/memory/statistics

echo -e "\nTests complete!"
```

---

##  Additional Resources

- **Architecture Guide**: See `STAGE5_ARCHITECTURE.md`
- **Completion Report**: See `STAGE5_COMPLETION_REPORT.md`
- **Testing Guide**: See `STAGE5_TESTING_REPORT.md`
- **Deployment Guide**: See `STAGE5_DEPLOYMENT_CHECKLIST.md`

---

##  Support

For issues or questions:
1. Check the error logs: `tail -f logs/spring.log`
2. Review the architecture documentation
3. Verify JWT token validity
4. Ensure database is running
5. Contact development team

---

**Generated**: May 9, 2026  
**Version**: 1.0  
**Status**: ✅ READY FOR USE

# A.O.I.S

**Autonomous Operating Intelligence System**

An enterprise-grade cognitive operating platform with measurable intelligence quality, real-time orchestration, and safety-governed autonomy. Built for production with security, scalability, and extensibility at its core.

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![Java Version](https://img.shields.io/badge/Java-17+-blue.svg)](https://java.com)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-green.svg)](https://spring.io/projects/spring-boot)
[![Node Version](https://img.shields.io/badge/Node-18+-brightgreen.svg)](https://nodejs.org)
[![Tests Passing](https://img.shields.io/badge/Tests-11%2F11%20Passing-brightgreen.svg)]()

---

## 🎯 Overview

A.O.I.S is a sophisticated autonomous intelligence platform that combines:

- **🧠 Multi-Provider AI**: Seamless integration with Ollama, Groq, Gemini, and Hugging Face
- **🔄 Real-Time Orchestration**: WebSocket-based event-driven architecture
- **📚 Advanced Memory**: Conversation history, task management, and knowledge storage
- **🤖 Agent Framework**: Autonomous agents with safety governance
- **🌍 World Modeling**: Enterprise-scale world state management
- **🔍 Meta-Cognition**: Self-optimizing intelligence systems
- **🛡️ Safety Governance**: Hallucination detection and safety constraints

---

## 🚀 Quick Start

### Prerequisites

- **Java 17+** (for backend)
- **Node.js 18+** (for frontend)
- **MySQL 8.0+** or Docker
- **Ollama** (for local LLM, optional for cloud providers)

### 60-Second Setup

```bash
# 1. Clone repository
git clone https://github.com/aois-project/aois.git
cd aois

# 2. Set up environment
cp .env.example .env
# Edit .env with your configuration

# 3. Start database (Docker)
docker run -d -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=yourpassword \
  -e MYSQL_DATABASE=aois \
  mysql:8.0

# 4. Terminal 1: Backend (Spring Boot)
./mvnw clean package
./mvnw spring-boot:run

# 5. Terminal 2: Frontend (Next.js)
cd frontend
npm install
npm run dev

# 6. Open browser
# Backend API: http://localhost:8080
# Frontend: http://localhost:3000
```

---

## 📊 Tech Stack

| Layer | Technology | Version |
|-------|-----------|---------|
| **Backend Framework** | Spring Boot | 3.3.5 |
| **Backend Language** | Java | 17+ LTS |
| **Database** | MySQL | 8.0+ |
| **Frontend Framework** | Next.js | 13.5+ |
| **Frontend Language** | TypeScript | 5.3+ |
| **UI Library** | React | 18.2+ |
| **Styling** | Tailwind CSS | 3.4+ |
| **State Management** | Zustand | 4.4+ |
| **Real-Time** | WebSocket | Native |
| **Authentication** | JWT | JJWT 0.12.6 |

---

## 🏗️ Architecture

### System Components

```
┌─────────────────────────────────────────────────────────┐
│                    Frontend (Next.js/React)             │
│  ┌────────────────────────────────────────────────────┐ │
│  │ Pages | Components | Hooks | Services | Stores    │ │
│  └────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────┘
                         ↕ (HTTP/WebSocket)
┌─────────────────────────────────────────────────────────┐
│              Backend (Spring Boot / Java)               │
│  ┌────────────────────────────────────────────────────┐ │
│  │ Controllers | Services | Repositories | Entities  │ │
│  ├────────────────────────────────────────────────────┤ │
│  │ AI System | Agent Framework | Memory System      │ │
│  ├────────────────────────────────────────────────────┤ │
│  │ WebSocket | Security | World Model | Meta-Cog   │ │
│  └────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────┘
                         ↕ (JDBC)
┌─────────────────────────────────────────────────────────┐
│                  MySQL Database                         │
│  ┌────────────────────────────────────────────────────┐ │
│  │ Users | Tasks | Conversations | State | Logs     │ │
│  └────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────┘
```

### Key Modules

#### Backend Modules
- **ai/** - Multi-provider AI integration and orchestration
- **agents/** - Autonomous agent framework
- **security/** - JWT authentication and authorization
- **memory/** - Conversation and knowledge storage
- **world/** - Enterprise world modeling
- **metacognition/** - Self-optimization systems
- **eval/** - AI quality evaluation framework
- **websocket/** - Real-time event distribution

#### Frontend Modules
- **pages/** - Next.js route handlers
- **components/** - Reusable React components
- **services/** - API integration layer
- **stores/** - Zustand state management
- **hooks/** - Custom React hooks
- **types/** - TypeScript type definitions

---

## 🔐 Security Features

- ✅ **JWT Authentication**: Secure token-based auth
- ✅ **Password Hashing**: BCrypt password security
- ✅ **Environment-Based Secrets**: No hardcoded credentials
- ✅ **Input Validation**: All inputs validated server-side
- ✅ **CORS Protection**: Configurable cross-origin policies
- ✅ **SQL Injection Prevention**: Parameterized queries
- ✅ **XSS Protection**: Content security policies
- ✅ **CSRF Protection**: State validation
- ✅ **Rate Limiting**: API rate limiting (configurable)
- ✅ **Audit Logging**: Complete logging for compliance

See [SECURITY.md](SECURITY.md) for detailed security information.

---

## 📖 API Documentation

### Authentication Endpoints

```bash
# Register user
POST /api/users/register
Content-Type: application/json

{
  "name": "John Doe",
  "email": "john@example.com",
  "password": "SecurePassword123"
}

# Login
POST /api/users/login
{
  "email": "john@example.com",
  "password": "SecurePassword123"
}
# Returns: { "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ..." }
```

### AI Endpoints

```bash
# Get AI provider status
GET /api/ai/status
Authorization: Bearer {token}

# Ask AI question
POST /api/agent/ask
Authorization: Bearer {token}
Content-Type: application/json

{
  "input": "What is the weather today?",
  "context": "optional"
}
```

### Task Endpoints

```bash
# Create task
POST /api/tasks
Authorization: Bearer {token}
{
  "title": "Task Title",
  "description": "Task description"
}

# Get tasks
GET /api/tasks
Authorization: Bearer {token}
```

For complete API documentation, see [docs/API.md](docs/API.md).

---

## 🛠️ Configuration

### Environment Variables

Copy `.env.example` to `.env` and configure:

```bash
# Database
SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3306/aois
SPRING_DATASOURCE_USERNAME=root
SPRING_DATASOURCE_PASSWORD=yourpassword

# JWT
AOIS_JWT_SECRET=your-random-256bit-secret-key
AOIS_JWT_EXPIRATION_MINUTES=1440

# AI Providers
AOIS_AI_ACTIVE_PROVIDER=OLLAMA
AOIS_AI_GROQ_API_KEY=your-key
AOIS_AI_GEMINI_API_KEY=your-key
AOIS_AI_HUGGING_FACE_API_KEY=your-key

# Server
SERVER_PORT=8080
```

See `.env.example` for all available options.

---

## 🧪 Testing

### Run Backend Tests

```bash
# Run all tests
./mvnw test

# Run specific test class
./mvnw test -Dtest=UserServiceTest

# Run with coverage
./mvnw test jacoco:report
```

### Run Frontend Tests

```bash
# Navigate to frontend
cd frontend

# Run all tests
npm test

# Run with coverage
npm test -- --coverage

# Watch mode
npm test -- --watch
```

### Running Integration Tests

```bash
# Full stack test (requires running services)
./mvnw integration-test

# With coverage
./mvnw verify
```

---

## 🐳 Docker Deployment

### Using Docker Compose

```bash
# Start all services
docker-compose up

# View logs
docker-compose logs -f

# Stop services
docker-compose down
```

### Building Docker Image

```bash
# Build backend image
docker build -f Dockerfile -t aois-backend .

# Build frontend image
cd frontend
docker build -f Dockerfile -t aois-frontend .

# Run
docker run -p 8080:8080 aois-backend
docker run -p 3000:3000 aois-frontend
```

---

## 📦 Project Structure

```
aois/
├── src/
│   ├── main/
│   │   ├── java/com/aois/          # Backend source code
│   │   │   ├── ai/                 # AI provider integration
│   │   │   ├── agents/             # Agent framework
│   │   │   ├── security/           # Auth & security
│   │   │   ├── services/           # Business logic
│   │   │   └── ...
│   │   └── resources/              # Configuration files
│   └── test/                       # Test files
├── frontend/                       # Next.js frontend
│   ├── app/                        # App directory
│   ├── components/                 # React components
│   ├── pages/                      # Pages
│   ├── services/                   # API services
│   └── ...
├── docs/                           # Documentation
├── docker/                         # Docker files
├── .github/                        # GitHub workflows
├── pom.xml                         # Maven configuration
├── package.json                    # Frontend dependencies
└── README.md                       # This file
```

---

## 📚 Documentation

- [Architecture Guide](docs/ARCHITECTURE.md) - System design and components
- [Backend Development](docs/BACKEND.md) - Java/Spring development guide
- [Frontend Development](docs/FRONTEND.md) - React/Next.js guide
- [API Reference](docs/API.md) - Complete API documentation
- [Deployment Guide](docs/DEPLOYMENT.md) - Production deployment
- [Security Policy](SECURITY.md) - Security practices
- [Contributing Guide](CONTRIBUTING.md) - Contribution guidelines

---

## 🚢 Deployment

### Production Checklist

- [ ] Environment variables configured
- [ ] Database migrated and validated
- [ ] HTTPS/TLS certificate installed
- [ ] Firewall rules configured
- [ ] Backups configured
- [ ] Monitoring enabled
- [ ] Logging configured
- [ ] API keys rotated
- [ ] Security scan passed

See [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md) for complete deployment guide.

---

## 🤝 Contributing

We welcome contributions! Please read [CONTRIBUTING.md](CONTRIBUTING.md) for details on our code of conduct and the process for submitting pull requests.

### Quick Contributing Steps

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

---

## 🗺️ Roadmap

### Current (Phase C)
- ✅ Multi-provider AI system
- ✅ Safety governance and evaluation
- ✅ Intelligence quality assessment

### Upcoming (Phase D)
- 🔲 Advanced vision processing
- 🔲 Voice interaction
- 🔲 Extended world modeling

### Future (Phase E+)
- 🔲 Multi-tenant support
- 🔲 Enterprise integrations
- 🔲 Advanced analytics

---

## 📊 Project Status

| Component | Status | Notes |
|-----------|--------|-------|
| Backend API | ✅ Production Ready | All tests passing |
| Frontend UI | ✅ Production Ready | Responsive design |
| AI Integration | ✅ Complete | 4 providers |
| Authentication | ✅ Secure | JWT + BCrypt |
| WebSocket | ✅ Working | Real-time events |
| Tests | ✅ 11/11 Passing | Good coverage |
| Documentation | ✅ Comprehensive | Developer guides |
| Security | ✅ Audited | No critical issues |

---

## 📝 License

This project is licensed under the MIT License - see [LICENSE](LICENSE) file for details.

---

## 🙏 Acknowledgments

- Spring Boot framework for robust backend
- Next.js and React for modern frontend
- Community contributors and testers
- Open source community

---

## 📞 Support & Contact

- **Documentation**: [docs/](docs/)
- **Security Issues**: See [SECURITY.md](SECURITY.md)
- **Bug Reports**: [GitHub Issues](https://github.com/aois-project/aois/issues)
- **Feature Requests**: [GitHub Discussions](https://github.com/aois-project/aois/discussions)

---

## ⭐ If You Like This Project

Please consider giving it a star! It helps others discover the project.

---

**Last Updated**: June 4, 2026
**Maintained By**: A.O.I.S Team
**Status**: 🟢 Active Development

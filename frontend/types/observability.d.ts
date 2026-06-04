// frontend/types/observability.d.ts

export type LogLevel = 'DEBUG' | 'INFO' | 'WARN' | 'ERROR' | 'CRITICAL';

export interface LogEntry {
  id: string;
  timestamp: string; // ISO 8601
  level: LogLevel;
  service: string; // e.g., "cognition-engine", "memory-service"
  message: string;
  metadata?: { [key: string]: any };
  traceId?: string; // Link to a trace
  spanId?: string; // Link to a specific span within a trace
}

export interface Metric {
  name: string;
  value: number;
  unit: string;
  timestamp: string; // ISO 8601
  tags?: { [key: string]: string }; // e.g., { "service": "cognition-engine", "ai_provider": "openai" }
}

export interface TraceSpan {
  id: string;
  traceId: string;
  parentId?: string;
  name: string; // Operation name
  service: string;
  startTime: string; // ISO 8601
  endTime: string; // ISO 8601
  durationMs: number;
  tags?: { [key: string]: string };
  logs?: LogEntry[]; // Logs associated with this span
}

export interface SystemHealth {
  service: string;
  status: 'UP' | 'DOWN' | 'DEGRADED';
  lastCheck: string; // ISO 8601
  details?: string;
  metrics?: Metric[]; // Key metrics for the service
}

// AI Provider Status
export interface AIProviderStatus {
  providerName: string;
  status: 'OPERATIONAL' | 'DEGRADED' | 'OUTAGE';
  lastCheck: string; // ISO 8601
  latencyMs?: number;
  errorRate?: number; // percentage
  details?: string;
}

// Event Pipeline Health
export interface EventPipelineHealth {
  pipelineName: string;
  status: 'OPERATIONAL' | 'DEGRADED' | 'FAILED';
  lastCheck: string; // ISO 8601
  messagesInPerSec?: number;
  messagesOutPerSec?: number;
  errorCount?: number;
  details?: string;
}

export type { AppEvent } from './events';

// frontend/types/events.d.ts

import { AgentData, TaskData, WorkflowData, OrchestrationEvent } from './orchestration';
import { Memory, MemoryRetrievalQuery, MemorySearchResponse } from './memory';
import { WorldEntity, WorldRelationship, WorldModelEvent } from './world_model';

// Generic Base Event Structure
export interface BaseEvent {
  id: string;
  timestamp: string; // ISO 8601
  source: string; // e.g., "cognition-engine", "memory-service", "orchestrator"
  correlationId?: string; // For tracing related events across systems
  userId: string;
}

// Specific Event Payloads
export interface CognitionEventPayload {
  agentId: string;
  step: string; // e.g., "OBSERVE", "RETRIEVE_MEMORY", "THINK", "PLAN", "EXECUTE"
  details: any; // Specific details for the cognition step
  traceId: string; // Link to a full cognition trace
}

export interface PlanningEventPayload {
  planId: string;
  status: 'STARTED' | 'UPDATED' | 'COMPLETED' | 'FAILED';
  description: string;
  steps: Array<{ stepId: string; description: string; status: string }>;
}

export interface MemoryEventPayload {
  action: 'CREATED' | 'RETRIEVED' | 'UPDATED' | 'DELETED';
  memory: Memory;
  query?: MemoryRetrievalQuery; // If it was a retrieval event
}

export interface RoboticsTelemetryPayload {
  robotId: string;
  sensorData: { [key: string]: any };
  actuatorStatus: { [key: string]: any };
  location: { x: number; y: number; z: number };
  status: 'OPERATIONAL' | 'WARNING' | 'ERROR';
}

export interface ObservabilityTelemetryPayload {
  metricName: string;
  value: number;
  unit: string;
  tags: { [key: string]: string };
  severity?: 'INFO' | 'WARNING' | 'ERROR' | 'CRITICAL';
}

export interface SafetyAlertPayload {
  alertId: string;
  level: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  category: string; // e.g., "UNSAFE_ACTION", "RESOURCE_EXHAUSTION", "ETHICAL_VIOLATION"
  description: string;
  recommendedAction?: string;
  triggeredBy: { type: 'AGENT' | 'SYSTEM' | 'USER'; id: string };
}

// Union Type for all specific event types
export type AppEvent =
  | (BaseEvent & { type: 'COGNITION_EVENT'; payload: CognitionEventPayload })
  | (BaseEvent & { type: 'PLANNING_EVENT'; payload: PlanningEventPayload })
  | (BaseEvent & { type: 'MEMORY_EVENT'; payload: MemoryEventPayload })
  | (BaseEvent & { type: 'ROBOTICS_TELEMETRY'; payload: RoboticsTelemetryPayload })
  | (BaseEvent & { type: 'OBSERVABILITY_TELEMETRY'; payload: ObservabilityTelemetryPayload })
  | (BaseEvent & { type: 'SAFETY_ALERT'; payload: SafetyAlertPayload })
  | (BaseEvent & { type: 'ORCHESTRATION_EVENT'; payload: OrchestrationEvent }) // Re-using existing orchestration event
  | (BaseEvent & { type: 'WORLD_MODEL_EVENT'; payload: WorldModelEvent }); // Re-using existing world model event

// WebSocket message format (backend should send this)
export interface WebSocketMessage {
  event: AppEvent;
}

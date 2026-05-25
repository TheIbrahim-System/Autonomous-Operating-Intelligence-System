// frontend/types/orchestration.d.ts

import { Node, Edge } from 'reactflow';

export type AgentStatus = 'idle' | 'executing' | 'thinking' | 'waiting' | 'error';
export type TaskStatus = 'pending' | 'in_progress' | 'completed' | 'failed' | 'cancelled';
export type WorkflowStatus = 'running' | 'paused' | 'completed' | 'failed';

export interface AgentData {
  id: string;
  name: string;
  type: string; // e.g., "Cognitive", "Robotics", "Planning"
  status: AgentStatus;
  currentTask?: string; // ID of the current task
  lastActivity?: string; // Timestamp or description
  capabilities: string[];
  telemetry?: Record<string, any>; // Live metrics
}

export interface TaskData {
  id: string;
  name: string;
  description: string;
  status: TaskStatus;
  assignedAgentId?: string;
  workflowId: string;
  startTime: string;
  endTime?: string;
  result?: string;
  dependencies: string[]; // IDs of tasks this task depends on
  cognitionTraceId?: string; // Link to cognition events
}

export interface WorkflowData {
  id: string;
  name: string;
  status: WorkflowStatus;
  description: string;
  initiator: string; // User ID or Agent ID
  tasks: TaskData[]; // Or just task IDs
  startTime: string;
  endTime?: string;
}

// WebSocket event types for orchestration
export type OrchestrationEventType =
  | 'AGENT_STATUS_UPDATE'
  | 'TASK_CREATED'
  | 'TASK_UPDATED'
  | 'TASK_COMPLETED'
  | 'TASK_FAILED'
  | 'WORKFLOW_STARTED'
  | 'WORKFLOW_UPDATED'
  | 'WORKFLOW_COMPLETED'
  | 'WORKFLOW_FAILED'
  | 'AGENT_COMMUNICATION';

export interface OrchestrationEvent {
  type: OrchestrationEventType;
  timestamp: string;
  payload: AgentData | TaskData | WorkflowData | AgentCommunicationEvent;
}

export interface AgentCommunicationEvent {
  senderAgentId: string;
  receiverAgentId: string;
  message: string;
  context: Record<string, any>;
}

// React Flow specific types
export type CustomAgentNode = Node<AgentData>;
export type CustomTaskNode = Node<TaskData>;
export type CustomWorkflowEdge = Edge;

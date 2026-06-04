// frontend/types/safety.d.ts

export type SafetyLevel = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type ApprovalStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'EXPIRED';
export type ActionType = 'EXECUTE_TASK' | 'MODIFY_MEMORY' | 'DEPLOY_AGENT' | 'SHUTDOWN_SYSTEM' | 'OVERRIDE_POLICY';

export interface SafetyAlert {
  id: string;
  timestamp: string; // ISO 8601
  level: SafetyLevel;
  category: string; // e.g., "UNSAFE_ACTION", "RESOURCE_EXHAUSTION", "ETHICAL_VIOLATION"
  description: string;
  source: string; // e.g., "cognition-engine", "safety-monitor"
  triggeredBy: { type: 'AGENT' | 'SYSTEM' | 'USER'; id: string };
  relatedTraceId?: string;
  status: 'ACTIVE' | 'RESOLVED' | 'MITIGATED';
  recommendedAction?: string;
}

export interface ApprovalRequest {
  id: string;
  timestamp: string; // ISO 8601
  requesterId: string; // User or Agent ID
  actionType: ActionType;
  description: string;
  payload: { [key: string]: any }; // Details of the action being requested
  status: ApprovalStatus;
  approverId?: string; // User ID who approved/rejected
  approvalTimestamp?: string; // ISO 8601
  reason?: string; // Reason for approval/rejection
  expiresAt?: string; // ISO 8601
}

export interface Permission {
  id: string;
  role: string; // e.g., "ADMIN", "OPERATOR", "USER"
  resource: string; // e.g., "orchestration:task:execute", "memory:semantic:read"
  action: string; // e.g., "read", "write", "execute"
  grantedBy: string; // User ID
  grantedAt: string; // ISO 8601
}

export interface SafetyPolicy {
  id: string;
  name: string;
  description: string;
  rules: string[]; // e.g., "IF action_type='SHUTDOWN_SYSTEM' THEN require_approval('CRITICAL')"
  isActive: boolean;
  createdAt: string; // ISO 8601
  lastUpdated: string; // ISO 8601
}

export interface OverrideAction {
  id: string;
  timestamp: string; // ISO 8601
  operatorId: string; // User ID
  action: ActionType;
  targetId: string; // ID of the entity being overridden (e.g., agent, task)
  reason: string;
  details?: { [key: string]: any };
}

export type { AppEvent } from './events';

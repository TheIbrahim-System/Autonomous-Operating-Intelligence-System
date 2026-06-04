// frontend/services/observability.ts

import { API_BASE_URL } from '../lib/constants';
import { LogEntry, Metric, TraceSpan, SystemHealth, AIProviderStatus, EventPipelineHealth } from '../types/observability';
import { LogLevel } from '../types/observability';

export const fetchLogs = async (
  userId: string,
  level?: LogLevel,
  service?: string,
  search?: string,
  limit: number = 100,
  offset: number = 0,
  accessToken?: string
): Promise<LogEntry[]> => {
  const params = new URLSearchParams();
  params.append('userId', userId);
  if (level) params.append('level', level);
  if (service) params.append('service', service);
  if (search) params.append('search', search);
  params.append('limit', limit.toString());
  params.append('offset', offset.toString());

  const response = await fetch(`${API_BASE_URL}/observability/logs?${params.toString()}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to fetch logs');
  }

  return response.json();
};

export const fetchMetrics = async (
  userId: string,
  metricName?: string,
  service?: string,
  timeRange?: string, // e.g., "1h", "24h", "7d"
  accessToken?: string
): Promise<Metric[]> => {
  const params = new URLSearchParams();
  params.append('userId', userId);
  if (metricName) params.append('metricName', metricName);
  if (service) params.append('service', service);
  if (timeRange) params.append('timeRange', timeRange);

  const response = await fetch(`${API_BASE_URL}/observability/metrics?${params.toString()}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to fetch metrics');
  }

  return response.json();
};

export const fetchTraces = async (
  userId: string,
  traceId?: string,
  service?: string,
  operationName?: string,
  limit: number = 100,
  offset: number = 0,
  accessToken?: string
): Promise<TraceSpan[]> => {
  const params = new URLSearchParams();
  params.append('userId', userId);
  if (traceId) params.append('traceId', traceId);
  if (service) params.append('service', service);
  if (operationName) params.append('operationName', operationName);
  params.append('limit', limit.toString());
  params.append('offset', offset.toString());

  const response = await fetch(`${API_BASE_URL}/observability/traces?${params.toString()}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to fetch traces');
  }

  return response.json();
};

export const fetchSystemHealth = async (
  userId: string,
  accessToken?: string
): Promise<SystemHealth[]> => {
  const params = new URLSearchParams();
  params.append('userId', userId);

  const response = await fetch(`${API_BASE_URL}/observability/health?${params.toString()}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to fetch system health');
  }

  return response.json();
};

export const fetchAIProviderStatus = async (
  userId: string,
  accessToken?: string
): Promise<AIProviderStatus[]> => {
  const params = new URLSearchParams();
  params.append('userId', userId);

  const response = await fetch(`${API_BASE_URL}/observability/ai-providers?${params.toString()}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to fetch AI provider status');
  }

  return response.json();
};

export const fetchEventPipelineHealth = async (
  userId: string,
  accessToken?: string
): Promise<EventPipelineHealth[]> => {
  const params = new URLSearchParams();
  params.append('userId', userId);

  const response = await fetch(`${API_BASE_URL}/observability/event-pipelines?${params.toString()}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to fetch event pipeline health');
  }

  return response.json();
};

// frontend/services/safety.ts

import { API_BASE_URL } from '../lib/constants';
import { SafetyAlert, ApprovalRequest, Permission, SafetyPolicy, OverrideAction } from '../types/safety';

export const fetchSafetyAlerts = async (
  userId: string,
  status?: string,
  level?: string,
  accessToken?: string
): Promise<SafetyAlert[]> => {
  const params = new URLSearchParams();
  params.append('userId', userId);
  if (status) params.append('status', status);
  if (level) params.append('level', level);

  const response = await fetch(`${API_BASE_URL}/safety/alerts?${params.toString()}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to fetch safety alerts');
  }

  return response.json();
};

export const fetchApprovalRequests = async (
  userId: string,
  status?: string,
  accessToken?: string
): Promise<ApprovalRequest[]> => {
  const params = new URLSearchParams();
  params.append('userId', userId);
  if (status) params.append('status', status);

  const response = await fetch(`${API_BASE_URL}/safety/approvals?${params.toString()}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to fetch approval requests');
  }

  return response.json();
};

export const approveRequest = async (
  requestId: string,
  approverId: string,
  accessToken?: string
): Promise<ApprovalRequest> => {
  const response = await fetch(`${API_BASE_URL}/safety/approvals/${requestId}/approve`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
    body: JSON.stringify({ approverId }),
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to approve request');
  }

  return response.json();
};

export const rejectRequest = async (
  requestId: string,
  approverId: string,
  reason: string,
  accessToken?: string
): Promise<ApprovalRequest> => {
  const response = await fetch(`${API_BASE_URL}/safety/approvals/${requestId}/reject`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
    body: JSON.stringify({ approverId, reason }),
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to reject request');
  }

  return response.json();
};

export const fetchSafetyPolicies = async (
  userId: string,
  accessToken?: string
): Promise<SafetyPolicy[]> => {
  const params = new URLSearchParams();
  params.append('userId', userId);

  const response = await fetch(`${API_BASE_URL}/safety/policies?${params.toString()}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to fetch safety policies');
  }

  return response.json();
};

export const updateSafetyPolicy = async (
  policy: SafetyPolicy,
  accessToken?: string
): Promise<SafetyPolicy> => {
  const response = await fetch(`${API_BASE_URL}/safety/policies/${policy.id}`, {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
    body: JSON.stringify(policy),
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to update safety policy');
  }

  return response.json();
};

export const triggerEmergencyShutdown = async (
  userId: string,
  reason: string,
  accessToken?: string
): Promise<void> => {
  const response = await fetch(`${API_BASE_URL}/safety/emergency-shutdown`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
    body: JSON.stringify({ userId, reason }),
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to trigger emergency shutdown');
  }
};

export const performOverrideAction = async (
  overrideAction: Omit<OverrideAction, 'id' | 'timestamp'>,
  accessToken?: string
): Promise<OverrideAction> => {
  const response = await fetch(`${API_BASE_URL}/safety/override`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
    body: JSON.stringify(overrideAction),
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to perform override action');
  }

  return response.json();
};

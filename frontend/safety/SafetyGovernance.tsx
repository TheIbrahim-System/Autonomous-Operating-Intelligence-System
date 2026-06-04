// frontend/safety/SafetyGovernance.tsx
import React, { useState, useEffect } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import {
  fetchSafetyAlerts,
  fetchApprovalRequests,
  fetchSafetyPolicies,
  approveRequest,
  rejectRequest,
  triggerEmergencyShutdown,
  updateSafetyPolicy,
} from '../services/safety';
import { useAuth } from '../hooks/useAuth';
import { useEventBus } from '../websocket/EventBusContext';
import { AppEvent, SafetyAlert, ApprovalRequest, SafetyPolicy, SafetyLevel, ApprovalStatus } from '../types/safety';

const SafetyGovernance: React.FC = () => {
  const { user, accessToken, isAuthenticated } = useAuth();
  const { subscribe } = useEventBus();
  const queryClient = useQueryClient();

  const [alertFilterStatus, setAlertFilterStatus] = useState<string>('');
  const [alertFilterLevel, setAlertFilterLevel] = useState<string>('');
  const [approvalFilterStatus, setApprovalFilterStatus] = useState<string>('');

  // Fetch Safety Alerts
  const { data: safetyAlerts, isLoading: isLoadingAlerts, error: alertsError } = useQuery<SafetyAlert[], Error>(
    ['safetyAlerts', user?.id, alertFilterStatus, alertFilterLevel],
    async () => {
      if (!isAuthenticated || !user?.id || !accessToken) return [];
      return fetchSafetyAlerts(user.id, alertFilterStatus || undefined, alertFilterLevel || undefined, accessToken);
    },
    { enabled: isAuthenticated && !!user?.id && !!accessToken, refetchInterval: 10000 }
  );

  // Fetch Approval Requests
  const { data: approvalRequests, isLoading: isLoadingApprovals, error: approvalsError } = useQuery<ApprovalRequest[], Error>(
    ['approvalRequests', user?.id, approvalFilterStatus],
    async () => {
      if (!isAuthenticated || !user?.id || !accessToken) return [];
      return fetchApprovalRequests(user.id, approvalFilterStatus || undefined, accessToken);
    },
    { enabled: isAuthenticated && !!user?.id && !!accessToken, refetchInterval: 10000 }
  );

  // Fetch Safety Policies
  const { data: safetyPolicies, isLoading: isLoadingPolicies, error: policiesError } = useQuery<SafetyPolicy[], Error>(
    ['safetyPolicies', user?.id],
    async () => {
      if (!isAuthenticated || !user?.id || !accessToken) return [];
      return fetchSafetyPolicies(user.id, accessToken);
    },
    { enabled: isAuthenticated && !!user?.id && !!accessToken, refetchInterval: 60000 }
  );

  // Mutations for Approval Requests
  const approveMutation = useMutation({
    mutationFn: ({ requestId, approverId }: { requestId: string; approverId: string }) =>
      approveRequest(requestId, approverId, accessToken || undefined),
    onSuccess: () => {
      queryClient.invalidateQueries(['approvalRequests']);
      alert('Approval request approved!');
    },
    onError: (err: Error) => alert(`Failed to approve: ${err.message}`),
  });

  const rejectMutation = useMutation({
    mutationFn: ({ requestId, approverId, reason }: { requestId: string; approverId: string; reason: string }) =>
      rejectRequest(requestId, approverId, reason, accessToken || undefined),
    onSuccess: () => {
      queryClient.invalidateQueries(['approvalRequests']);
      alert('Approval request rejected!');
    },
    onError: (err: Error) => alert(`Failed to reject: ${err.message}`),
  });

  // Mutation for Emergency Shutdown
  const emergencyShutdownMutation = useMutation({
    mutationFn: (reason: string) =>
      triggerEmergencyShutdown(user?.id || 'unknown', reason, accessToken || undefined),
    onSuccess: () => {
      alert('Emergency shutdown initiated!');
      // Potentially redirect or show a system-wide alert
    },
    onError: (err: Error) => alert(`Emergency shutdown failed: ${err.message}`),
  });

  // Mutation for updating Safety Policy
  const updatePolicyMutation = useMutation({
    mutationFn: (policy: SafetyPolicy) =>
      updateSafetyPolicy(policy, accessToken || undefined),
    onSuccess: () => {
      queryClient.invalidateQueries(['safetyPolicies']);
      alert('Safety policy updated!');
    },
    onError: (err: Error) => alert(`Failed to update policy: ${err.message}`),
  });

  // Real-time Safety Alerts from EventBus
  useEffect(() => {
    const unsubscribe = subscribe('SAFETY_ALERT', (event: AppEvent) => {
      const newAlert = event.payload as unknown as SafetyAlert;
      alert(`New Safety Alert: ${newAlert.description} (Level: ${newAlert.level})`);
      queryClient.invalidateQueries(['safetyAlerts']); // Refetch alerts to show the new one
    });
    return () => unsubscribe();
  }, [subscribe, queryClient]);

  const handleEmergencyShutdown = () => {
    if (window.confirm('WARNING: Are you sure you want to initiate an emergency shutdown of the A.O.I.S platform? This action is irreversible.')) {
      const reason = prompt('Please provide a reason for the emergency shutdown:');
      if (reason) {
        emergencyShutdownMutation.mutate(reason);
      }
    }
  };

  if (isLoadingAlerts || isLoadingApprovals || isLoadingPolicies) {
    return <div className="text-center text-blue-400">Loading safety data...</div>;
  }

  if (alertsError || approvalsError || policiesError) {
    return (
      <div className="text-center text-red-500">
        Error loading data: {alertsError?.message || approvalsError?.message || policiesError?.message}
      </div>
    );
  }

  return (
    <div className="flex flex-col space-y-6">
      {/* Emergency Controls */}
      <div className="bg-red-900 p-6 rounded-lg shadow-lg border border-red-700">
        <h3 className="text-2xl font-bold text-red-400 mb-4">Emergency Controls</h3>
        <p className="text-red-200 mb-4">Critical actions to ensure system safety and operator control.</p>
        <button
          onClick={handleEmergencyShutdown}
          className="px-6 py-3 bg-red-600 text-white rounded-lg hover:bg-red-700 focus:outline-none focus:ring-2 focus:ring-red-500 disabled:opacity-50"
          disabled={emergencyShutdownMutation.isLoading}
        >
          {emergencyShutdownMutation.isLoading ? 'Initiating...' : 'Initiate Emergency Shutdown'}
        </button>
        {emergencyShutdownMutation.isError && <p className="text-red-300 mt-2">Error: {emergencyShutdownMutation.error?.message}</p>}
      </div>

      {/* Safety Alerts */}
      <div className="bg-gray-800 p-6 rounded-lg shadow-lg">
        <h3 className="text-2xl font-bold text-blue-400 mb-4">Safety Alerts</h3>
        <div className="flex gap-4 mb-4">
          <select
            className="p-2 rounded-md bg-gray-700 border border-gray-600 text-white focus:outline-none focus:ring-2 focus:ring-blue-500"
            value={alertFilterStatus}
            onChange={(e) => setAlertFilterStatus(e.target.value)}
          >
            <option value="">All Statuses</option>
            <option value="ACTIVE">ACTIVE</option>
            <option value="RESOLVED">RESOLVED</option>
            <option value="MITIGATED">MITIGATED</option>
          </select>
          <select
            className="p-2 rounded-md bg-gray-700 border border-gray-600 text-white focus:outline-none focus:ring-2 focus:ring-blue-500"
            value={alertFilterLevel}
            onChange={(e) => setAlertFilterLevel(e.target.value)}
          >
            <option value="">All Levels</option>
            <option value="LOW">LOW</option>
            <option value="MEDIUM">MEDIUM</option>
            <option value="HIGH">HIGH</option>
            <option value="CRITICAL">CRITICAL</option>
          </select>
        </div>
        <div className="bg-gray-700 rounded-md overflow-hidden">
          <ul className="divide-y divide-gray-600">
            {safetyAlerts?.map((alert) => (
              <li key={alert.id} className="p-3 hover:bg-gray-600 transition-colors duration-150">
                <p className="text-sm font-bold text-blue-300">{alert.category} - <span className={`font-semibold ${
                  alert.level === 'CRITICAL' ? 'text-red-400' :
                  alert.level === 'HIGH' ? 'text-orange-400' :
                  alert.level === 'MEDIUM' ? 'text-yellow-400' : 'text-green-400'
                }`}>{alert.level}</span></p>
                <p className="text-gray-300">{alert.description}</p>
                <p className="text-xs text-gray-400">Source: {alert.source} | Triggered By: {alert.triggeredBy.type}:{alert.triggeredBy.id} | Status: {alert.status}</p>
                <p className="text-xs text-gray-500">Time: {new Date(alert.timestamp).toLocaleString()}</p>
              </li>
            ))}
          </ul>
        </div>
      </div>

      {/* Approval Requests */}
      <div className="bg-gray-800 p-6 rounded-lg shadow-lg">
        <h3 className="text-2xl font-bold text-blue-400 mb-4">Approval Requests</h3>
        <select
          className="p-2 rounded-md bg-gray-700 border border-gray-600 text-white focus:outline-none focus:ring-2 focus:ring-blue-500 mb-4"
          value={approvalFilterStatus}
          onChange={(e) => setApprovalFilterStatus(e.target.value)}
        >
          <option value="">All Statuses</option>
          <option value="PENDING">PENDING</option>
          <option value="APPROVED">APPROVED</option>
          <option value="REJECTED">REJECTED</option>
          <option value="EXPIRED">EXPIRED</option>
        </select>
        <div className="bg-gray-700 rounded-md overflow-hidden">
          <ul className="divide-y divide-gray-600">
            {approvalRequests?.map((request) => (
              <li key={request.id} className="p-3 hover:bg-gray-600 transition-colors duration-150">
                <p className="text-sm font-bold text-blue-300">Action: {request.actionType}</p>
                <p className="text-gray-300">{request.description}</p>
                <p className="text-xs text-gray-400">Requester: {request.requesterId} | Status: <span className={`font-semibold ${
                  request.status === 'PENDING' ? 'text-yellow-400' :
                  request.status === 'APPROVED' ? 'text-green-400' : 'text-red-400'
                }`}>{request.status}</span></p>
                <p className="text-xs text-gray-500">Time: {new Date(request.timestamp).toLocaleString()}</p>
                {request.status === 'PENDING' && user?.id && (
                  <div className="mt-2 space-x-2">
                    <button
                      onClick={() => approveMutation.mutate({ requestId: request.id, approverId: user.id })}
                      className="px-4 py-2 bg-green-600 text-white rounded-md hover:bg-green-700 disabled:opacity-50"
                      disabled={approveMutation.isLoading}
                    >
                      Approve
                    </button>
                    <button
                      onClick={() => {
                        const reason = prompt('Reason for rejection:');
                        if (reason) rejectMutation.mutate({ requestId: request.id, approverId: user.id, reason });
                      }}
                      className="px-4 py-2 bg-red-600 text-white rounded-md hover:bg-red-700 disabled:opacity-50"
                      disabled={rejectMutation.isLoading}
                    >
                      Reject
                    </button>
                  </div>
                )}
              </li>
            ))}
          </ul>
        </div>
      </div>

      {/* Safety Policies */}
      <div className="bg-gray-800 p-6 rounded-lg shadow-lg">
        <h3 className="text-2xl font-bold text-blue-400 mb-4">Safety Policies</h3>
        <div className="bg-gray-700 rounded-md overflow-hidden">
          <ul className="divide-y divide-gray-600">
            {safetyPolicies?.map((policy) => (
              <li key={policy.id} className="p-3 hover:bg-gray-600 transition-colors duration-150">
                <p className="text-sm font-bold text-blue-300">{policy.name} ({policy.isActive ? 'Active' : 'Inactive'})</p>
                <p className="text-gray-300">{policy.description}</p>
                <ul className="list-disc list-inside text-xs text-gray-400">
                  {policy.rules.map((rule, index) => <li key={index}>{rule}</li>)}
                </ul>
                <div className="mt-2">
                  <button
                    onClick={() => updatePolicyMutation.mutate({ ...policy, isActive: !policy.isActive })}
                    className="px-3 py-1 text-xs bg-purple-600 text-white rounded-md hover:bg-purple-700 disabled:opacity-50"
                    disabled={updatePolicyMutation.isLoading}
                  >
                    {policy.isActive ? 'Deactivate' : 'Activate'}
                  </button>
                </div>
              </li>
            ))}
          </ul>
        </div>
      </div>
    </div>
  );
};

export default SafetyGovernance;

// frontend/observability/ObservabilityDashboard.tsx
import React, { useState, useEffect, useMemo } from 'react';
import { useQuery } from '@tanstack/react-query';
import {
  fetchLogs,
  fetchMetrics,
  fetchSystemHealth,
  fetchAIProviderStatus,
  fetchEventPipelineHealth,
} from '../services/observability';
import { useAuth } from '../hooks/useAuth';
import { useEventBus } from '../websocket/EventBusContext';
import { LogEntry, Metric, SystemHealth, AIProviderStatus, EventPipelineHealth } from '../types/observability';
import { AppEvent } from '../types/events';
import {
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
  ResponsiveContainer,
} from 'recharts';

const ObservabilityDashboard: React.FC = () => {
  const { user, accessToken, isAuthenticated } = useAuth();
  const { subscribe } = useEventBus();

  // State for filters
  const [logFilterLevel, setLogFilterLevel] = useState<string>('');
  const [logFilterService, setLogFilterService] = useState<string>('');
  const [logSearchQuery, setLogSearchQuery] = useState<string>('');

  // Fetching data using react-query
  const { data: logs, isLoading: isLoadingLogs, error: logsError } = useQuery<LogEntry[], Error>(
    ['observabilityLogs', user?.id, logFilterLevel, logFilterService, logSearchQuery],
    async () => {
      if (!isAuthenticated || !user?.id || !accessToken) return [];
      return fetchLogs(user.id, logFilterLevel as any, logFilterService || undefined, logSearchQuery || undefined, 50, 0, accessToken);
    },
    { enabled: isAuthenticated && !!user?.id && !!accessToken, refetchInterval: 10000 } // Refetch every 10 seconds
  );

  const { data: metrics, isLoading: isLoadingMetrics, error: metricsError } = useQuery<Metric[], Error>(
    ['observabilityMetrics', user?.id],
    async () => {
      if (!isAuthenticated || !user?.id || !accessToken) return [];
      return fetchMetrics(user.id, undefined, undefined, '1h', accessToken); // Fetch last 1 hour metrics
    },
    { enabled: isAuthenticated && !!user?.id && !!accessToken, refetchInterval: 5000 } // Refetch every 5 seconds
  );

  const { data: systemHealth, isLoading: isLoadingSystemHealth, error: systemHealthError } = useQuery<SystemHealth[], Error>(
    ['observabilitySystemHealth', user?.id],
    async () => {
      if (!isAuthenticated || !user?.id || !accessToken) return [];
      return fetchSystemHealth(user.id, accessToken);
    },
    { enabled: isAuthenticated && !!user?.id && !!accessToken, refetchInterval: 15000 } // Refetch every 15 seconds
  );

  const { data: aiProviderStatus, isLoading: isLoadingAIProviderStatus, error: aiProviderStatusError } = useQuery<AIProviderStatus[], Error>(
    ['observabilityAIProviderStatus', user?.id],
    async () => {
      if (!isAuthenticated || !user?.id || !accessToken) return [];
      return fetchAIProviderStatus(user.id, accessToken);
    },
    { enabled: isAuthenticated && !!user?.id && !!accessToken, refetchInterval: 30000 } // Refetch every 30 seconds
  );

  const { data: eventPipelineHealth, isLoading: isLoadingEventPipelineHealth, error: eventPipelineHealthError } = useQuery<EventPipelineHealth[], Error>(
    ['observabilityEventPipelineHealth', user?.id],
    async () => {
      if (!isAuthenticated || !user?.id || !accessToken) return [];
      return fetchEventPipelineHealth(user.id, accessToken);
    },
    { enabled: isAuthenticated && !!user?.id && !!accessToken, refetchInterval: 30000 } // Refetch every 30 seconds
  );

  // Real-time updates from EventBus
  useEffect(() => {
    const unsubscribe = subscribe('OBSERVABILITY_TELEMETRY', (event: AppEvent) => {
      // Handle real-time metric updates, e.g., append to a chart data state
      console.log('Real-time Observability Telemetry:', event.payload);
      // This would typically update a local state that feeds into charts
    });
    return () => unsubscribe();
  }, [subscribe]);

  if (isLoadingLogs || isLoadingMetrics || isLoadingSystemHealth || isLoadingAIProviderStatus || isLoadingEventPipelineHealth) {
    return <div className="text-center text-blue-400">Loading observability data...</div>;
  }

  if (logsError || metricsError || systemHealthError || aiProviderStatusError || eventPipelineHealthError) {
    return (
      <div className="text-center text-red-500">
        Error loading data: {logsError?.message || metricsError?.message || systemHealthError?.message || aiProviderStatusError?.message || eventPipelineHealthError?.message}
      </div>
    );
  }

  // Example: Process metrics for a chart
  const processedMetrics = useMemo(() => {
    // Group metrics by name and prepare for charting
    const chartData: { [key: string]: { name: string; [key: string]: any }[] } = {};
    metrics?.forEach(metric => {
      if (!chartData[metric.name]) {
        chartData[metric.name] = [];
      }
      chartData[metric.name].push({
        name: new Date(metric.timestamp).toLocaleTimeString(),
        value: metric.value,
      });
    });
    return chartData;
  }, [metrics]);

  return (
    <div className="flex flex-col space-y-6">
      {/* System Health Overview */}
      <div className="bg-gray-800 p-6 rounded-lg shadow-lg">
        <h3 className="text-2xl font-bold text-blue-400 mb-4">System Health</h3>
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {systemHealth?.map((health) => (
            <div key={health.service} className={`p-4 rounded-md ${
              health.status === 'UP' ? 'bg-green-900 border-green-500' :
              health.status === 'DEGRADED' ? 'bg-yellow-900 border-yellow-500' :
              'bg-red-900 border-red-500'
            } border`}>
              <p className="font-semibold text-lg">{health.service}</p>
              <p className="text-sm">Status: <span className="font-bold">{health.status}</span></p>
              {health.details && <p className="text-xs text-gray-300">{health.details}</p>}
              <p className="text-xs text-gray-400">Last Check: {new Date(health.lastCheck).toLocaleTimeString()}</p>
            </div>
          ))}
        </div>
      </div>

      {/* AI Provider Status */}
      <div className="bg-gray-800 p-6 rounded-lg shadow-lg">
        <h3 className="text-2xl font-bold text-blue-400 mb-4">AI Provider Status</h3>
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {aiProviderStatus?.map((provider) => (
            <div key={provider.providerName} className={`p-4 rounded-md ${
              provider.status === 'OPERATIONAL' ? 'bg-green-900 border-green-500' :
              provider.status === 'DEGRADED' ? 'bg-yellow-900 border-yellow-500' :
              'bg-red-900 border-red-500'
            } border`}>
              <p className="font-semibold text-lg">{provider.providerName}</p>
              <p className="text-sm">Status: <span className="font-bold">{provider.status}</span></p>
              {provider.latencyMs && <p className="text-xs text-gray-300">Latency: {provider.latencyMs}ms</p>}
              {provider.errorRate && <p className="text-xs text-gray-300">Error Rate: {provider.errorRate}%</p>}
              <p className="text-xs text-gray-400">Last Check: {new Date(provider.lastCheck).toLocaleTimeString()}</p>
            </div>
          ))}
        </div>
      </div>

      {/* Event Pipeline Health */}
      <div className="bg-gray-800 p-6 rounded-lg shadow-lg">
        <h3 className="text-2xl font-bold text-blue-400 mb-4">Event Pipeline Health</h3>
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {eventPipelineHealth?.map((pipeline) => (
            <div key={pipeline.pipelineName} className={`p-4 rounded-md ${
              pipeline.status === 'OPERATIONAL' ? 'bg-green-900 border-green-500' :
              pipeline.status === 'DEGRADED' ? 'bg-yellow-900 border-yellow-500' :
              'bg-red-900 border-red-500'
            } border`}>
              <p className="font-semibold text-lg">{pipeline.pipelineName}</p>
              <p className="text-sm">Status: <span className="font-bold">{pipeline.status}</span></p>
              {pipeline.messagesInPerSec && <p className="text-xs text-gray-300">In/s: {pipeline.messagesInPerSec}</p>}
              {pipeline.messagesOutPerSec && <p className="text-xs text-gray-300">Out/s: {pipeline.messagesOutPerSec}</p>}
              {pipeline.errorCount && <p className="text-xs text-gray-300">Errors: {pipeline.errorCount}</p>}
              <p className="text-xs text-gray-400">Last Check: {new Date(pipeline.lastCheck).toLocaleTimeString()}</p>
            </div>
          ))}
        </div>
      </div>

      {/* Metrics Charts */}
      <div className="bg-gray-800 p-6 rounded-lg shadow-lg">
        <h3 className="text-2xl font-bold text-blue-400 mb-4">Key Metrics (Last 1 Hour)</h3>
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          {Object.entries(processedMetrics).map(([metricName, data]) => (
            <div key={metricName} className="bg-gray-700 p-4 rounded-md">
              <h4 className="text-lg font-semibold text-blue-300 mb-2">{metricName}</h4>
              <ResponsiveContainer width="100%" height={300}>
                <LineChart data={data} margin={{ top: 5, right: 20, left: 10, bottom: 5 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#4a5568" />
                  <XAxis dataKey="name" stroke="#cbd5e0" />
                  <YAxis stroke="#cbd5e0" />
                  <Tooltip
                    contentStyle={{ backgroundColor: '#2d3748', border: 'none', borderRadius: '5px' }}
                    labelStyle={{ color: '#a0aec0' }}
                    itemStyle={{ color: '#e2e8f0' }}
                  />
                  <Legend />
                  <Line type="monotone" dataKey="value" stroke="#8884d8" activeDot={{ r: 8 }} />
                </LineChart>
              </ResponsiveContainer>
            </div>
          ))}
        </div>
      </div>

      {/* Logs Viewer */}
      <div className="bg-gray-800 p-6 rounded-lg shadow-lg">
        <h3 className="text-2xl font-bold text-blue-400 mb-4">Recent Logs</h3>
        <div className="flex gap-4 mb-4">
          <select
            className="p-2 rounded-md bg-gray-700 border border-gray-600 text-white focus:outline-none focus:ring-2 focus:ring-blue-500"
            value={logFilterLevel}
            onChange={(e) => setLogFilterLevel(e.target.value)}
          >
            <option value="">All Levels</option>
            <option value="DEBUG">DEBUG</option>
            <option value="INFO">INFO</option>
            <option value="WARN">WARN</option>
            <option value="ERROR">ERROR</option>
            <option value="CRITICAL">CRITICAL</option>
          </select>
          <input
            type="text"
            placeholder="Filter by service..."
            className="p-2 rounded-md bg-gray-700 border border-gray-600 text-white focus:outline-none focus:ring-2 focus:ring-blue-500"
            value={logFilterService}
            onChange={(e) => setLogFilterService(e.target.value)}
          />
          <input
            type="text"
            placeholder="Search log messages..."
            className="flex-1 p-2 rounded-md bg-gray-700 border border-gray-600 text-white focus:outline-none focus:ring-2 focus:ring-blue-500"
            value={logSearchQuery}
            onChange={(e) => setLogSearchQuery(e.target.value)}
          />
        </div>
        <div className="bg-gray-700 rounded-md overflow-hidden">
          <ul className="divide-y divide-gray-600">
            {logs?.map((log) => (
              <li key={log.id} className="p-3 text-sm hover:bg-gray-600 transition-colors duration-150">
                <span className={`font-bold mr-2 ${
                  log.level === 'ERROR' || log.level === 'CRITICAL' ? 'text-red-400' :
                  log.level === 'WARN' ? 'text-yellow-400' :
                  'text-blue-400'
                }`}>[{log.level}]</span>
                <span className="text-gray-400 mr-2">{new Date(log.timestamp).toLocaleTimeString()}</span>
                <span className="text-gray-300 mr-2">({log.service})</span>
                <span className="text-white">{log.message}</span>
                {log.traceId && <span className="text-xs text-gray-500 ml-2">Trace: {log.traceId}</span>}
              </li>
            ))}
          </ul>
        </div>
      </div>

      {/* Traces Viewer - Placeholder for future */}
      <div className="bg-gray-800 p-6 rounded-lg shadow-lg">
        <h3 className="text-2xl font-bold text-blue-400 mb-4">Execution Traces (Coming Soon)</h3>
        <p className="text-gray-400">Detailed execution traces and cognition replay will be available here.</p>
      </div>
    </div>
  );
};

export default ObservabilityDashboard;

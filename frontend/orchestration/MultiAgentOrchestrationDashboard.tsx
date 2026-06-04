// frontend/orchestration/MultiAgentOrchestrationDashboard.tsx
import React, { useState, useEffect, useCallback } from 'react';
import ReactFlow, {
  MiniMap,
  Controls,
  Background,
  BackgroundVariant,
  useNodesState,
  useEdgesState,
  addEdge,
  Connection,
  Edge,
  Node,
} from 'reactflow';
import 'reactflow/dist/style.css';
import { useWebSocket } from '../websocket/useWebSocket';
import { useAuth } from '../hooks/useAuth';
import {
  AgentData,
  TaskData,
  WorkflowData,
  OrchestrationEvent,
  OrchestrationEventType,
  AgentStatus,
  TaskStatus,
} from '../types/orchestration';

// Custom Node Types (optional, for richer visualization)
const AgentNode = ({ data }: { data: AgentData }) => (
  <div className={`p-2 rounded-md border ${data.status === 'executing' ? 'border-blue-500 bg-blue-900' : 'border-gray-600 bg-gray-700'}`}>
    <div className="font-bold text-blue-300">{data.name}</div>
    <div className="text-xs text-gray-400">{data.type}</div>
    <div className={`text-sm ${data.status === 'executing' ? 'text-green-400' : 'text-yellow-400'}`}>{data.status}</div>
    {data.currentTask && <div className="text-xs text-gray-500">Task: {data.currentTask}</div>}
  </div>
);

const TaskNode = ({ data }: { data: TaskData }) => (
  <div className={`p-2 rounded-md border ${data.status === 'in_progress' ? 'border-yellow-500 bg-yellow-900' : 'border-gray-600 bg-gray-700'}`}>
    <div className="font-bold text-yellow-300">{data.name}</div>
    <div className="text-xs text-gray-400">{data.status}</div>
    {data.assignedAgentId && <div className="text-xs text-gray-500">Agent: {data.assignedAgentId}</div>}
  </div>
);

const nodeTypes = {
  agent: AgentNode,
  task: TaskNode,
};

const initialNodes: Node[] = [];
const initialEdges: Edge[] = [];

const MultiAgentOrchestrationDashboard: React.FC = () => {
  const { accessToken, user } = useAuth();
  const [nodes, setNodes, onNodesChange] = useNodesState(initialNodes);
  const [edges, setEdges, onEdgesChange] = useEdgesState(initialEdges);

  const onConnect = useCallback((params: Connection | Edge) => setEdges((eds) => addEdge(params, eds)), [setEdges]);

  // WebSocket for orchestration events
  const { lastMessage, isConnected } = useWebSocket(`/orchestration?token=${accessToken}`, {
    onOpen: () => console.log('Orchestration WebSocket Connected'),
    onClose: () => console.log('Orchestration WebSocket Disconnected'),
    onError: (event) => console.error('Orchestration WebSocket Error:', event),
  });

  useEffect(() => {
    if (lastMessage) {
      try {
        const event: OrchestrationEvent = JSON.parse(lastMessage.data);
        console.log('Orchestration Event Received:', event);

        switch (event.type) {
          case 'AGENT_STATUS_UPDATE': {
            const agent = event.payload as AgentData;
            setNodes((nds) => {
              const existingNode = nds.find((n) => n.id === agent.id && n.type === 'agent');
              if (existingNode) {
                return nds.map((n) =>
                  n.id === agent.id ? { ...n, data: { ...n.data, ...agent } } : n
                );
              } else {
                // Add new agent node
                return [...nds, {
                  id: agent.id,
                  type: 'agent',
                  position: { x: Math.random() * 500, y: Math.random() * 300 }, // Random position for new agents
                  data: agent,
                }];
              }
            });
            break;
          }
          case 'TASK_CREATED': {
            const task = event.payload as TaskData;
            setNodes((nds) => {
              const existingNode = nds.find((n) => n.id === task.id && n.type === 'task');
              if (!existingNode) {
                return [...nds, {
                  id: task.id,
                  type: 'task',
                  position: { x: Math.random() * 500, y: Math.random() * 300 },
                  data: task,
                }];
              }
              return nds;
            });
            break;
          }
          case 'TASK_UPDATED':
          case 'TASK_COMPLETED':
          case 'TASK_FAILED': {
            const task = event.payload as TaskData;
            setNodes((nds) =>
              nds.map((n) =>
                n.id === task.id && n.type === 'task' ? { ...n, data: { ...n.data, ...task } } : n
              )
            );
            // If task is assigned to an agent, create an edge
            const assignedAgentId = task.assignedAgentId;
            if (assignedAgentId) {
              setEdges((eds) => {
                const existingEdge = eds.find(e => e.id === `agent-${assignedAgentId}-task-${task.id}`);
                if (!existingEdge) {
                  return addEdge({
                    id: `agent-${assignedAgentId}-task-${task.id}`,
                    source: assignedAgentId,
                    target: task.id,
                    animated: task.status === 'in_progress',
                    label: 'executes',
                    type: 'smoothstep',
                  }, eds);
                }
                return eds.map(e => e.id === `agent-${assignedAgentId}-task-${task.id}` ? { ...e, animated: task.status === 'in_progress' } : e);
              });
            }
            break;
          }
          case 'WORKFLOW_STARTED':
          case 'WORKFLOW_UPDATED':
          case 'WORKFLOW_COMPLETED':
          case 'WORKFLOW_FAILED': {
            const workflow = event.payload as WorkflowData;
            // For workflows, we might add a meta-node or just update statuses of contained tasks/agents
            console.log('Workflow event:', workflow);
            break;
          }
          case 'AGENT_COMMUNICATION': {
            // Visualize communication between agents, e.g., temporary animated edge
            const communication = event.payload as any; // Cast to any for now
            const commId = `comm-${communication.senderAgentId}-${communication.receiverAgentId}-${Date.now()}`;
            setEdges((eds) => addEdge({
              id: commId,
              source: communication.senderAgentId,
              target: communication.receiverAgentId,
              animated: true,
              label: 'communicating',
              type: 'straight',
              style: { stroke: '#a78bfa', strokeWidth: 2 },
            }, eds));
            // Remove communication edge after a short delay
            setTimeout(() => {
              setEdges((eds) => eds.filter(e => e.id !== commId));
            }, 2000);
            break;
          }
          default:
            console.warn('Unknown orchestration event type:', event.type);
        }
      } catch (error) {
        console.error('Failed to parse orchestration event:', error);
      }
    }
  }, [lastMessage, setNodes, setEdges]);

  return (
    <div className="h-[calc(100vh-200px)] w-full bg-gray-900 rounded-lg shadow-lg">
      {!isConnected && (
        <div className="absolute inset-0 bg-gray-900 bg-opacity-75 flex items-center justify-center z-10 text-red-400 text-xl">
          Disconnected from Orchestration Stream. Attempting to reconnect...
        </div>
      )}
      <ReactFlow
        nodes={nodes}
        edges={edges}
        onNodesChange={onNodesChange}
        onEdgesChange={onEdgesChange}
        onConnect={onConnect}
        nodeTypes={nodeTypes}
        fitView
        className="react-flow-container"
      >
        <MiniMap nodeColor={(n) => {
          if (n.type === 'agent') return '#60a5fa'; // blue
          if (n.type === 'task') return '#facc15'; // yellow
          return '#fff';
        }} />
        <Controls />
        <Background variant={BackgroundVariant.Dots} gap={12} size={1} />
      </ReactFlow>
    </div>
  );
};

export default MultiAgentOrchestrationDashboard;

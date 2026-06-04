// frontend/world_model/WorldModelVisualization.tsx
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
  WorldEntity,
  WorldRelationship,
  WorldModelEvent,
  WorldModelEventType,
  EntityType,
} from '../types/world_model';
import { fetchWorldEntities, fetchWorldRelationships } from '../services/worldModel';
import { useQuery } from '@tanstack/react-query';

// Custom Node for World Entities
const EntityNode = ({ data }: { data: WorldEntity }) => (
  <div className={`p-2 rounded-md border ${data.type === 'AGENT' ? 'border-purple-500 bg-purple-900' : 'border-green-600 bg-green-700'}`}>
    <div className="font-bold text-green-300">{data.name}</div>
    <div className="text-xs text-gray-400">{data.type}</div>
    {data.description && <div className="text-sm text-gray-500 truncate">{data.description}</div>}
    {data.properties && Object.keys(data.properties).length > 0 && (
      <div className="text-xs text-gray-500 mt-1">
        {Object.entries(data.properties).map(([key, value]) => (
          <span key={key} className="block">{key}: {String(value).substring(0, 20)}...</span>
        ))}
      </div>
    )}
  </div>
);

const nodeTypes = {
  entity: EntityNode,
};

const WorldModelVisualization: React.FC = () => {
  const { accessToken, user, isAuthenticated } = useAuth();
  const [nodes, setNodes, onNodesChange] = useNodesState([]);
  const [edges, setEdges, onEdgesChange] = useEdgesState([]);

  const onConnect = useCallback((params: Connection | Edge) => setEdges((eds) => addEdge(params, eds)), [setEdges]);

  // Fetch initial world model state using react-query
  const { data: initialEntities, isLoading: isLoadingEntities, error: entitiesError } = useQuery<WorldEntity[], Error>(
    ['worldEntities', user?.id],
    async () => {
      if (!isAuthenticated || !user?.id || !accessToken) return [];
      return fetchWorldEntities(user.id, undefined, undefined, accessToken);
    },
    {
      enabled: isAuthenticated && !!user?.id && !!accessToken,
      staleTime: 5 * 60 * 1000,
    }
  );

  const { data: initialRelationships, isLoading: isLoadingRelationships, error: relationshipsError } = useQuery<WorldRelationship[], Error>(
    ['worldRelationships', user?.id],
    async () => {
      if (!isAuthenticated || !user?.id || !accessToken) return [];
      return fetchWorldRelationships(user.id, undefined, undefined, undefined, accessToken);
    },
    {
      enabled: isAuthenticated && !!user?.id && !!accessToken,
      staleTime: 5 * 60 * 1000,
    }
  );

  // Initialize React Flow nodes and edges from fetched data
  useEffect(() => {
    if (initialEntities && initialRelationships) {
      const newNodes: Node<WorldEntity>[] = initialEntities.map(entity => ({
        id: entity.id,
        type: 'entity',
        position: entity.position || { x: Math.random() * 800, y: Math.random() * 500 },
        data: entity,
      }));
      setNodes(newNodes);

      const newEdges: Edge<WorldRelationship>[] = initialRelationships.map(rel => ({
        id: rel.id,
        source: rel.sourceId,
        target: rel.targetId,
        label: rel.type.replace('_', ' '),
        type: 'smoothstep',
        data: rel,
      }));
      setEdges(newEdges);
    }
  }, [initialEntities, initialRelationships, setNodes, setEdges]);

  // WebSocket for real-time world model updates
  const { lastMessage, isConnected } = useWebSocket(`/world-model?token=${accessToken}`, {
    onOpen: () => console.log('World Model WebSocket Connected'),
    onClose: () => console.log('World Model WebSocket Disconnected'),
    onError: (event) => console.error('World Model WebSocket Error:', event),
  });

  useEffect(() => {
    if (lastMessage) {
      try {
        const event: WorldModelEvent = JSON.parse(lastMessage.data);
        console.log('World Model Event Received:', event);

        switch (event.type) {
          case 'ENTITY_CREATED':
          case 'ENTITY_UPDATED': {
            const entity = event.payload as WorldEntity;
            setNodes((nds) => {
              const existingNode = nds.find((n) => n.id === entity.id);
              if (existingNode) {
                return nds.map((n) =>
                  n.id === entity.id ? { ...n, data: entity } : n
                );
              } else {
                return [...nds, {
                  id: entity.id,
                  type: 'entity',
                  position: entity.position || { x: Math.random() * 800, y: Math.random() * 500 },
                  data: entity,
                }];
              }
            });
            break;
          }
          case 'ENTITY_DELETED': {
            const { entityId } = event.payload as { entityId: string };
            setNodes((nds) => nds.filter((n) => n.id !== entityId));
            setEdges((eds) => eds.filter((e) => e.source !== entityId && e.target !== entityId));
            break;
          }
          case 'RELATIONSHIP_CREATED':
          case 'RELATIONSHIP_UPDATED': {
            const relationship = event.payload as WorldRelationship;
            setEdges((eds) => {
              const existingEdge = eds.find((e) => e.id === relationship.id);
              if (existingEdge) {
                return eds.map((e) =>
                  e.id === relationship.id ? { ...e, data: relationship, label: relationship.type.replace('_', ' ') } : e
                );
              } else {
                return [...eds, {
                  id: relationship.id,
                  source: relationship.sourceId,
                  target: relationship.targetId,
                  label: relationship.type.replace('_', ' '),
                  type: 'smoothstep',
                  data: relationship,
                }];
              }
            });
            break;
          }
          case 'RELATIONSHIP_DELETED': {
            const { relationshipId } = event.payload as { relationshipId: string };
            setEdges((eds) => eds.filter((e) => e.id !== relationshipId));
            break;
          }
          case 'WORLD_STATE_UPDATE': {
            // This could be a full state snapshot or a summary
            // For now, we'll just log it. More complex handling would involve
            // reconciling the current graph with the new state.
            console.log('Full World State Update:', event.payload);
            break;
          }
          default:
            console.warn('Unknown world model event type:', event.type);
        }
      } catch (error) {
        console.error('Failed to parse world model event:', error);
      }
    }
  }, [lastMessage, setNodes, setEdges]);

  if (isLoadingEntities || isLoadingRelationships) return <div className="text-center text-blue-400">Loading world model...</div>;
  if (entitiesError) return <div className="text-center text-red-500">Error loading entities: {entitiesError.message}</div>;
  if (relationshipsError) return <div className="text-center text-red-500">Error loading relationships: {relationshipsError.message}</div>;

  return (
    <div className="flex flex-col h-[calc(100vh-200px)] bg-gray-800 rounded-lg shadow-lg">
      {!isConnected && (
        <div className="absolute inset-0 bg-gray-900 bg-opacity-75 flex items-center justify-center z-10 text-red-400 text-xl">
          Disconnected from World Model Stream. Attempting to reconnect...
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
          if (n.type === 'entity' && n.data.type === 'AGENT') return '#a78bfa'; // purple for agents
          if (n.type === 'entity') return '#34d399'; // green for other entities
          return '#fff';
        }} />
        <Controls />
        <Background variant={BackgroundVariant.Dots} gap={12} size={1} />
      </ReactFlow>
    </div>
  );
};

export default WorldModelVisualization;

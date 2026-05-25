// frontend/types/world_model.d.ts

import { Node, Edge } from 'reactflow';

export type EntityType = 'PERSON' | 'OBJECT' | 'LOCATION' | 'CONCEPT' | 'EVENT' | 'AGENT';
export type RelationshipType = 'HAS_PROPERTY' | 'LOCATED_AT' | 'PART_OF' | 'CAUSES' | 'KNOWS' | 'INTERACTS_WITH' | 'IS_A';

export interface WorldEntity {
  id: string;
  name: string;
  type: EntityType;
  description?: string;
  properties?: { [key: string]: any };
  position?: { x: number; y: number; z?: number }; // For spatial visualization
  lastUpdated: string; // ISO 8601
}

export interface WorldRelationship {
  id: string;
  sourceId: string;
  targetId: string;
  type: RelationshipType;
  strength?: number;
  metadata?: { [key: string]: any };
  lastUpdated: string; // ISO 8601
}

export interface WorldState {
  timestamp: string; // ISO 8601
  entities: WorldEntity[];
  relationships: WorldRelationship[];
  environmentalData?: { [key: string]: any };
}

// WebSocket event types for World Model
export type WorldModelEventType =
  | 'ENTITY_CREATED'
  | 'ENTITY_UPDATED'
  | 'ENTITY_DELETED'
  | 'RELATIONSHIP_CREATED'
  | 'RELATIONSHIP_UPDATED'
  | 'RELATIONSHIP_DELETED'
  | 'WORLD_STATE_UPDATE';

export interface WorldModelEvent {
  type: WorldModelEventType;
  timestamp: string;
  payload: WorldEntity | WorldRelationship | WorldState | { entityId: string } | { relationshipId: string };
}

// React Flow specific types for visualization
export type WorldModelNode = Node<WorldEntity>;
export type WorldModelEdge = Edge<WorldRelationship>;

// frontend/types/world-model.d.ts

export type EntityType = 'PERSON' | 'OBJECT' | 'LOCATION' | 'CONCEPT' | 'EVENT' | 'AGENT';
export type RelationshipType = 'HAS_PROPERTY' | 'LOCATED_AT' | 'PART_OF' | 'CAUSES' | 'KNOWS' | 'INTERACTS_WITH';

export interface Entity {
  id: string;
  name: string;
  type: EntityType;
  description?: string;
  properties?: { [key: string]: any };
  location?: { x: number; y: number; z: number; }; // For spatial visualization
  lastUpdated: string; // ISO 8601 string
}

export interface Relationship {
  id: string;
  sourceId: string;
  targetId: string;
  type: RelationshipType;
  strength?: number;
  metadata?: { [key: string]: any };
}

export interface WorldState {
  timestamp: string; // ISO 8601 string
  entities: Entity[];
  relationships: Relationship[];
  environmentalData?: { [key: string]: any }; // e.g., temperature, light, sound
}

export interface Prediction {
  id: string;
  entityId?: string; // Entity related to the prediction
  description: string;
  probability: number; // 0.0 to 1.0
  predictedTime?: string; // ISO 8601 string
  factors?: string[]; // Key factors influencing the prediction
  confidence?: number; // Confidence in the prediction itself
}

// WebSocket event types for world model updates
export type WorldModelEventType =
  | 'ENTITY_CREATED'
  | 'ENTITY_UPDATED'
  | 'ENTITY_DELETED'
  | 'RELATIONSHIP_CREATED'
  | 'RELATIONSHIP_UPDATED'
  | 'RELATIONSHIP_DELETED'
  | 'WORLD_STATE_UPDATE'
  | 'PREDICTION_MADE';

export interface WorldModelEvent {
  type: WorldModelEventType;
  timestamp: string;
  payload: Entity | Relationship | WorldState | Prediction;
}

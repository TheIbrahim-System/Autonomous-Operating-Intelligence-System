// frontend/services/worldModel.ts

import { API_BASE_URL } from '../lib/constants';
import { WorldEntity, WorldRelationship, EntityType, RelationshipType } from '../types/world_model';

export const fetchWorldEntities = async (
  userId: string,
  type?: EntityType,
  query?: string,
  accessToken?: string
): Promise<WorldEntity[]> => {
  const params = new URLSearchParams();
  params.append('userId', userId);
  if (type) params.append('type', type);
  if (query) params.append('query', query);

  const response = await fetch(`${API_BASE_URL}/world-model/entities?${params.toString()}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to fetch world entities');
  }

  return response.json();
};

export const fetchWorldRelationships = async (
  userId: string,
  type?: RelationshipType,
  sourceId?: string,
  targetId?: string,
  accessToken?: string
): Promise<WorldRelationship[]> => {
  const params = new URLSearchParams();
  params.append('userId', userId);
  if (type) params.append('type', type);
  if (sourceId) params.append('sourceId', sourceId);
  if (targetId) params.append('targetId', targetId);

  const response = await fetch(`${API_BASE_URL}/world-model/relationships?${params.toString()}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to fetch world relationships');
  }

  return response.json();
};

export const getWorldEntityById = async (
  entityId: string,
  accessToken?: string
): Promise<WorldEntity> => {
  const response = await fetch(`${API_BASE_URL}/world-model/entities/${entityId}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to fetch world entity by ID');
  }

  return response.json();
};

// Add functions for creating, updating, deleting entities/relationships if needed for UI interaction

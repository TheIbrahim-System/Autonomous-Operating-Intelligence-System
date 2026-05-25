// frontend/services/robotics.ts

import { API_BASE_URL } from '../lib/constants';
import { Robot, RobotCommand, SpatialMap } from '../types/robotics';

export const fetchRobots = async (
  userId: string,
  accessToken?: string
): Promise<Robot[]> => {
  const params = new URLSearchParams();
  params.append('userId', userId);

  const response = await fetch(`${API_BASE_URL}/robotics/robots?${params.toString()}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to fetch robots');
  }

  return response.json();
};

export const getRobotById = async (
  robotId: string,
  accessToken?: string
): Promise<Robot> => {
  const response = await fetch(`${API_BASE_URL}/robotics/robots/${robotId}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to fetch robot by ID');
  }

  return response.json();
};

export const sendRobotCommand = async (
  robotId: string,
  commandType: string,
  payload: { [key: string]: any },
  accessToken?: string
): Promise<RobotCommand> => {
  const response = await fetch(`${API_BASE_URL}/robotics/robots/${robotId}/command`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
    body: JSON.stringify({ commandType, payload }),
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to send robot command');
  }

  return response.json();
};

export const fetchSpatialMaps = async (
  robotId: string,
  accessToken?: string
): Promise<SpatialMap[]> => {
  const response = await fetch(`${API_BASE_URL}/robotics/robots/${robotId}/maps`, {
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { 'Authorization': `Bearer ${accessToken}` }),
    },
  });

  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || 'Failed to fetch spatial maps');
  }

  return response.json();
};

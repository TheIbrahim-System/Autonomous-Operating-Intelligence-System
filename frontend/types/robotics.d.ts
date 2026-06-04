// frontend/types/robotics.d.ts

export type RobotStatus = 'IDLE' | 'OPERATING' | 'CHARGING' | 'ERROR' | 'OFFLINE';
export type ActuatorType = 'MOTOR' | 'GRIPPER' | 'ARM' | 'WHEEL';
export type SensorType = 'LIDAR' | 'CAMERA' | 'IMU' | 'ULTRASONIC' | 'TEMPERATURE';

export interface Robot {
  id: string;
  name: string;
  model: string;
  status: RobotStatus;
  location: { x: number; y: number; z: number; orientation?: { qx: number; qy: number; qz: number; qw: number } };
  batteryLevel: number; // Percentage
  lastTelemetryAt: string; // ISO 8601
  capabilities: string[]; // e.g., "MOVE", "GRASP", "PERCEIVE"
}

export interface SensorData {
  robotId: string;
  sensorId: string;
  type: SensorType;
  timestamp: string; // ISO 8601
  value: any; // Can be complex, e.g., image data, point cloud, numeric
  unit?: string;
}

export interface ActuatorStatus {
  robotId: string;
  actuatorId: string;
  type: ActuatorType;
  status: 'ACTIVE' | 'INACTIVE' | 'ERROR';
  currentValue?: number; // e.g., motor speed, gripper force
  targetValue?: number;
}

export interface RobotCommand {
  id: string;
  robotId: string;
  commandType: 'MOVE_TO' | 'GRASP' | 'RELEASE' | 'STOP' | 'CUSTOM';
  payload: { [key: string]: any };
  issuedAt: string; // ISO 8601
  status: 'PENDING' | 'IN_PROGRESS' | 'COMPLETED' | 'FAILED';
  executedByAgentId?: string;
}

export interface SpatialMap {
  id: string;
  robotId: string;
  name: string;
  type: '2D_OCCUPANCY' | '3D_POINT_CLOUD';
  dataUrl: string; // URL to map data (e.g., image, JSON)
  lastUpdated: string; // ISO 8601
}

// WebSocket event types for Robotics
export type RoboticsEventType =
  | 'ROBOT_STATUS_UPDATE'
  | 'SENSOR_DATA_STREAM'
  | 'ACTUATOR_STATUS_UPDATE'
  | 'ROBOT_COMMAND_STATUS'
  | 'SPATIAL_MAP_UPDATE';

export interface RoboticsEvent {
  type: RoboticsEventType;
  timestamp: string;
  payload: Robot | SensorData | ActuatorStatus | RobotCommand | SpatialMap;
}

export type { AppEvent } from './events';

// frontend/robotics/RoboticsControlPanel.tsx
import React, { useState, useEffect } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { fetchRobots, sendRobotCommand, fetchSpatialMaps } from '../services/robotics';
import { useAuth } from '../hooks/useAuth';
import { useEventBus } from '../websocket/EventBusContext';
import { AppEvent, Robot, SensorData, ActuatorStatus, RobotCommand, SpatialMap, RobotStatus } from '../types/robotics';

const RoboticsControlPanel: React.FC = () => {
  const { user, accessToken, isAuthenticated } = useAuth();
  const { subscribe } = useEventBus();
  const queryClient = useQueryClient();

  const [selectedRobotId, setSelectedRobotId] = useState<string | null>(null);
  const [commandPayload, setCommandPayload] = useState<string>(''); // For custom command JSON

  // Fetch Robots
  const { data: robots, isLoading: isLoadingRobots, error: robotsError } = useQuery<Robot[], Error>(
    ['robots', user?.id],
    async () => {
      if (!isAuthenticated || !user?.id || !accessToken) return [];
      return fetchRobots(user.id, accessToken);
    },
    { enabled: isAuthenticated && !!user?.id && !!accessToken, refetchInterval: 5000 }
  );

  // Fetch Spatial Maps for selected robot
  const { data: spatialMaps, isLoading: isLoadingMaps, error: mapsError } = useQuery<SpatialMap[], Error>(
    ['spatialMaps', selectedRobotId],
    async () => {
      if (!isAuthenticated || !selectedRobotId || !accessToken) return [];
      return fetchSpatialMaps(selectedRobotId, accessToken);
    },
    { enabled: isAuthenticated && !!selectedRobotId && !!accessToken }
  );

  // Mutation for sending robot commands
  const sendCommandMutation = useMutation({
    mutationFn: ({ robotId, commandType, payload }: { robotId: string; commandType: string; payload: any }) =>
      sendRobotCommand(robotId, commandType, payload, accessToken || undefined),
    onSuccess: () => {
      alert('Command sent successfully!');
      setCommandPayload('');
      // Invalidate robots query to refetch updated status
      queryClient.invalidateQueries(['robots']);
    },
    onError: (err: Error) => alert(`Failed to send command: ${err.message}`),
  });

  // Real-time updates from EventBus
  useEffect(() => {
    const unsubscribeRobotStatus = subscribe('ROBOTICS_TELEMETRY', (event: AppEvent) => {
      const telemetry = event.payload as unknown as SensorData | ActuatorStatus | Robot; // Telemetry can be various types
      if ('status' in telemetry && 'id' in telemetry) { // Assuming it's a Robot status update
        queryClient.setQueryData(['robots', user?.id], (oldRobots: Robot[] | undefined) => {
          if (!oldRobots) return [];
          return oldRobots.map(robot => robot.id === telemetry.id ? { ...robot, status: telemetry.status as RobotStatus, batteryLevel: (telemetry as Robot).batteryLevel, lastTelemetryAt: new Date().toISOString() } : robot);
        });
      }
      // Handle other telemetry types (sensor data, actuator status) here
      console.log('Real-time Robotics Telemetry:', telemetry);
    });

    const unsubscribeRobotCommandStatus = subscribe('ROBOT_COMMAND_STATUS', (event: AppEvent) => {
      const commandStatus = event.payload as unknown as RobotCommand;
      console.log('Robot Command Status Update:', commandStatus);
      // Potentially update UI to show command execution progress
    });

    return () => {
      unsubscribeRobotStatus();
      unsubscribeRobotCommandStatus();
    };
  }, [subscribe, queryClient, user?.id]);

  if (isLoadingRobots) return <div className="text-center text-blue-400">Loading robots...</div>;
  if (robotsError) return <div className="text-center text-red-500">Error: {robotsError.message}</div>;

  const selectedRobot = robots?.find(robot => robot.id === selectedRobotId);

  return (
    <div className="flex flex-col h-[calc(100vh-200px)] bg-gray-800 rounded-lg shadow-lg p-4">
      <div className="flex mb-4 space-x-4">
        {/* Robot List */}
        <div className="w-1/4 bg-gray-700 p-3 rounded-lg overflow-y-auto">
          <h3 className="text-xl font-semibold text-blue-300 mb-3">Robots ({robots?.length || 0})</h3>
          <ul className="space-y-2">
            {robots?.map((robot) => (
              <li
                key={robot.id}
                className={`p-3 rounded-md cursor-pointer transition-colors duration-200
                  ${selectedRobotId === robot.id ? 'bg-blue-600' : 'bg-gray-600 hover:bg-gray-500'}`}
                onClick={() => setSelectedRobotId(robot.id)}
              >
                <p className="text-sm font-medium truncate">{robot.name}</p>
                <p className="text-xs text-gray-300">Status: <span className={`font-bold ${
                  robot.status === 'OPERATING' ? 'text-green-400' :
                  robot.status === 'ERROR' ? 'text-red-400' : 'text-yellow-400'
                }`}>{robot.status}</span></p>
                <p className="text-xs text-gray-400">Battery: {robot.batteryLevel}%</p>
              </li>
            ))}
          </ul>
        </div>

        {/* Robot Details and Controls */}
        <div className="flex-1 bg-gray-700 p-3 rounded-lg overflow-y-auto">
          {selectedRobot ? (
            <>
              <h3 className="text-xl font-semibold text-blue-300 mb-3">Robot: {selectedRobot.name}</h3>
              <div className="grid grid-cols-2 gap-2 text-sm mb-4">
                <p><span className="font-bold">ID:</span> {selectedRobot.id}</p>
                <p><span className="font-bold">Model:</span> {selectedRobot.model}</p>
                <p><span className="font-bold">Status:</span> {selectedRobot.status}</p>
                <p><span className="font-bold">Battery:</span> {selectedRobot.batteryLevel}%</p>
                <p><span className="font-bold">Location:</span> X:{selectedRobot.location.x.toFixed(2)}, Y:{selectedRobot.location.y.toFixed(2)}, Z:{selectedRobot.location.z.toFixed(2)}</p>
                <p><span className="font-bold">Last Telemetry:</span> {new Date(selectedRobot.lastTelemetryAt).toLocaleTimeString()}</p>
              </div>

              {/* Command Interface */}
              <div className="mb-4">
                <h4 className="text-lg font-semibold text-blue-300 mb-2">Send Command</h4>
                <div className="flex flex-col space-y-2">
                  <select
                    className="p-2 rounded-md bg-gray-600 border border-gray-500 text-white focus:outline-none focus:ring-2 focus:ring-blue-500"
                    onChange={(e) => {
                      // Pre-fill payload based on command type if needed
                      // For now, just set the command type
                    }}
                  >
                    <option value="">Select Command Type</option>
                    <option value="MOVE_TO">MOVE_TO</option>
                    <option value="GRASP">GRASP</option>
                    <option value="RELEASE">RELEASE</option>
                    <option value="STOP">STOP</option>
                    <option value="CUSTOM">CUSTOM</option>
                  </select>
                  <textarea
                    className="p-2 rounded-md bg-gray-600 border border-gray-500 text-white focus:outline-none focus:ring-2 focus:ring-blue-500 h-24"
                    placeholder="Enter command payload (JSON format for CUSTOM commands)"
                    value={commandPayload}
                    onChange={(e) => setCommandPayload(e.target.value)}
                  ></textarea>
                  <button
                    onClick={() => {
                      try {
                        const commandType = (document.querySelector('select') as HTMLSelectElement).value;
                        let payload = {};
                        if (commandType === 'CUSTOM') {
                          payload = JSON.parse(commandPayload);
                        } else if (commandType === 'MOVE_TO') {
                          // Example: parse from a simple string "x,y,z"
                          const [x, y, z] = commandPayload.split(',').map(Number);
                          payload = { x, y, z };
                        }
                        sendCommandMutation.mutate({ robotId: selectedRobot.id, commandType, payload });
                      } catch (e: any) {
                        alert('Invalid command payload JSON: ' + e.message);
                      }
                    }}
                    className="px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700 disabled:opacity-50"
                    disabled={sendCommandMutation.isLoading || !selectedRobotId}
                  >
                    {sendCommandMutation.isLoading ? 'Sending...' : 'Send Command'}
                  </button>
                </div>
              </div>

              {/* Spatial Maps */}
              <div className="mb-4">
                <h4 className="text-lg font-semibold text-blue-300 mb-2">Spatial Maps</h4>
                {isLoadingMaps ? (
                  <p>Loading maps...</p>
                ) : mapsError ? (
                  <p className="text-red-400">Error loading maps: {mapsError.message}</p>
                ) : spatialMaps && spatialMaps.length > 0 ? (
                  <div className="grid grid-cols-2 gap-2">
                    {spatialMaps.map(map => (
                      <div key={map.id} className="bg-gray-600 p-2 rounded-md">
                        <p className="font-medium">{map.name}</p>
                        <p className="text-xs text-gray-400">{map.type}</p>
                        {/* Placeholder for map visualization */}
                        <img src={map.dataUrl} alt={map.name} className="w-full h-24 object-cover mt-1 rounded-sm" />
                      </div>
                    ))}
                  </div>
                ) : (
                  <p className="text-gray-400">No spatial maps available.</p>
                )}
              </div>

              {/* Sensor Telemetry & Actuator Status - Placeholder for future */}
              <div className="mb-4">
                <h4 className="text-lg font-semibold text-blue-300 mb-2">Live Sensor Data & Actuator Status (Coming Soon)</h4>
                <p className="text-gray-400">Real-time sensor readings and actuator feedback will be displayed here.</p>
              </div>
            </>
          ) : (
            <div className="flex items-center justify-center h-full text-gray-400 text-lg">
              Select a robot to view details and controls.
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default RoboticsControlPanel;

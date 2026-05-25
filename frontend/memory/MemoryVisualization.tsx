// frontend/memory/MemoryVisualization.tsx
import React, { useState, useMemo } from 'react';
import { useQuery } from '@tanstack/react-query';
import { fetchMemories } from '../services/memory';
import { useAuth } from '../hooks/useAuth';
import { Memory, MemoryType } from '../types/memory';

const MemoryVisualization: React.FC = () => {
  const { user, accessToken, isAuthenticated } = useAuth();
  const [selectedType, setSelectedType] = useState<MemoryType | ''>('');
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedMemory, setSelectedMemory] = useState<Memory | null>(null);

  const { data, isLoading, error } = useQuery<Memory[], Error>(
    ['memories', user?.id, selectedType, searchQuery],
    async () => {
      if (!isAuthenticated || !user?.id || !accessToken) return [];
      const response = await fetchMemories(user.id, selectedType || undefined, searchQuery || undefined, 100, 0, accessToken);
      return response.memories;
    },
    {
      enabled: isAuthenticated && !!user?.id && !!accessToken,
      staleTime: 5 * 60 * 1000, // 5 minutes
      cacheTime: 10 * 60 * 1000, // 10 minutes
    }
  );

  const memoryTypes: MemoryType[] = ['SHORT_TERM', 'LONG_TERM', 'SEMANTIC', 'EPISODIC', 'PROCEDURAL'];

  if (isLoading) return <div className="text-center text-blue-400">Loading memories...</div>;
  if (error) return <div className="text-center text-red-500">Error: {error.message}</div>;

  return (
    <div className="flex flex-col h-[calc(100vh-200px)] bg-gray-800 rounded-lg shadow-lg p-4">
      <div className="flex flex-col md:flex-row gap-4 mb-4">
        <select
          className="p-2 rounded-md bg-gray-700 border border-gray-600 text-white focus:outline-none focus:ring-2 focus:ring-blue-500"
          value={selectedType}
          onChange={(e) => setSelectedType(e.target.value as MemoryType | '')}
        >
          <option value="">All Types</option>
          {memoryTypes.map((type) => (
            <option key={type} value={type}>
              {type.replace('_', ' ')}
            </option>
          ))}
        </select>
        <input
          type="text"
          placeholder="Search memories..."
          className="flex-1 p-2 rounded-md bg-gray-700 border border-gray-600 text-white focus:outline-none focus:ring-2 focus:ring-blue-500"
          value={searchQuery}
          onChange={(e) => setSearchQuery(e.target.value)}
        />
      </div>

      <div className="flex-1 grid grid-cols-1 lg:grid-cols-3 gap-4 overflow-hidden">
        {/* Memory List */}
        <div className="lg:col-span-1 bg-gray-700 rounded-lg p-3 overflow-y-auto">
          <h3 className="text-xl font-semibold text-blue-300 mb-3">Memories ({data?.length || 0})</h3>
          {data?.length === 0 ? (
            <p className="text-gray-400">No memories found for the current filters.</p>
          ) : (
            <ul className="space-y-2">
              {data?.map((memory) => (
                <li
                  key={memory.id}
                  className={`p-3 rounded-md cursor-pointer transition-colors duration-200
                    ${selectedMemory?.id === memory.id ? 'bg-blue-600' : 'bg-gray-600 hover:bg-gray-500'}`}
                  onClick={() => setSelectedMemory(memory)}
                >
                  <p className="text-sm font-medium truncate">{memory.content}</p>
                  <p className="text-xs text-gray-300">{memory.type} - {new Date(memory.createdAt).toLocaleString()}</p>
                </li>
              ))}
            </ul>
          )}
        </div>

        {/* Memory Detail / Graph Visualization Placeholder */}
        <div className="lg:col-span-2 bg-gray-700 rounded-lg p-4 flex flex-col">
          {selectedMemory ? (
            <>
              <h3 className="text-xl font-semibold text-blue-300 mb-3">Memory Details</h3>
              <div className="bg-gray-600 p-3 rounded-md overflow-y-auto flex-1">
                <p className="text-sm mb-1"><span className="font-bold">ID:</span> {selectedMemory.id}</p>
                <p className="text-sm mb-1"><span className="font-bold">User ID:</span> {selectedMemory.userId}</p>
                <p className="text-sm mb-1"><span className="font-bold">Type:</span> {selectedMemory.type}</p>
                <p className="text-sm mb-1"><span className="font-bold">Created At:</span> {new Date(selectedMemory.createdAt).toLocaleString()}</p>
                <p className="text-sm mb-1"><span className="font-bold">Content:</span> <pre className="whitespace-pre-wrap text-wrap">{selectedMemory.content}</pre></p>
                {selectedMemory.metadata && Object.keys(selectedMemory.metadata).length > 0 && (
                  <div className="mt-2">
                    <p className="text-sm font-bold">Metadata:</p>
                    <pre className="bg-gray-700 p-2 rounded-md text-xs whitespace-pre-wrap">{JSON.stringify(selectedMemory.metadata, null, 2)}</pre>
                  </div>
                )}
                {selectedMemory.relevanceScore !== undefined && (
                  <p className="text-sm mt-2"><span className="font-bold">Relevance Score:</span> {selectedMemory.relevanceScore.toFixed(4)}</p>
                )}
              </div>
            </>
          ) : (
            <div className="flex-1 flex items-center justify-center text-gray-400 text-lg">
              Select a memory to view details or a graph visualization will appear here.
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default MemoryVisualization;

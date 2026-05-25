// frontend/types/memory.d.ts

export type MemoryType = 'SHORT_TERM' | 'LONG_TERM' | 'SEMANTIC' | 'EPISODIC' | 'PROCEDURAL';

export interface Memory {
  id: string;
  userId: string;
  type: MemoryType;
  content: string;
  createdAt: string; // ISO 8601 string
  metadata?: { [key: string]: any };
  embedding?: number[]; // Vector embedding for semantic search
  relevanceScore?: number; // Score from retrieval
}

export interface MemoryRelationship {
  id: string;
  sourceMemoryId: string;
  targetMemoryId: string;
  type: string; // e.g., "related_to", "precedes", "causes"
  strength?: number;
  metadata?: { [key: string]: any };
}

export interface MemoryRetrievalQuery {
  query: string;
  userId: string;
  types?: MemoryType[];
  limit?: number;
  minRelevance?: number;
  // Add other filtering/sorting options
}

export interface MemorySearchResponse {
  memories: Memory[];
  totalCount: number;
}

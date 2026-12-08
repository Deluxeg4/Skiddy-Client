package dev.skiddy.util.world;

public class PathNode {
   public ChunkKey position;
   public PathNode parent;
   public int cost;
   public int heuristic;
   public int total;

   public PathNode(ChunkKey position, PathNode parent, int cost, int heuristic) {
      this.position = position;
      this.parent = parent;
      this.cost = cost;
      this.heuristic = heuristic;
      this.total = cost + heuristic;
   }
}

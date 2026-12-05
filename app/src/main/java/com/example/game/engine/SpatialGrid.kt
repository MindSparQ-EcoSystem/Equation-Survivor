package com.example.game.engine

import kotlin.math.floor

/**
 * Zero-allocation Spatial Hash Grid using intrusive integer linked lists.
 * Maps active enemy pool indices into 96px spatial cells for fast O(1) neighbor queries.
 */
class SpatialGrid(
    private val cellSize: Float = 96f,
    private val bucketCount: Int = 1024,
    maxEntities: Int = 1024
) {
    @PublishedApi internal val invCellSize = 1f / cellSize
    private val bucketMask = bucketCount - 1
    @PublishedApi internal val head = IntArray(bucketCount) { -1 }
    @PublishedApi internal val next = IntArray(maxEntities) { -1 }

    fun clear() {
        head.fill(-1)
    }

    fun insert(entityIndex: Int, x: Float, y: Float) {
        val cx = floor(x * invCellSize).toInt()
        val cy = floor(y * invCellSize).toInt()
        val bucket = hash(cx, cy)
        next[entityIndex] = head[bucket]
        head[bucket] = entityIndex
    }

    inline fun queryCircle(
        x: Float,
        y: Float,
        radius: Float,
        onCandidate: (Int) -> Unit
    ) {
        val minCx = floor((x - radius) * invCellSize).toInt()
        val maxCx = floor((x + radius) * invCellSize).toInt()
        val minCy = floor((y - radius) * invCellSize).toInt()
        val maxCy = floor((y + radius) * invCellSize).toInt()
        for (cy in minCy..maxCy) {
            for (cx in minCx..maxCx) {
                var idx = head[hash(cx, cy)]
                while (idx != -1) {
                    onCandidate(idx)
                    idx = next[idx]
                }
            }
        }
    }

    fun hash(cx: Int, cy: Int): Int {
        val h = (cx * 73856093) xor (cy * 19349663)
        return h and bucketMask
    }
}

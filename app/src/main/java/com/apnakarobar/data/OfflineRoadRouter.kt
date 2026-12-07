package com.apnakarobar.data

import android.content.Context
import org.json.JSONObject
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.PriorityQueue
import kotlin.math.*

/**
 * Small-area offline road graph. The graph is downloaded while online and used
 * locally for route calculation later; it never fabricates a straight-line route.
 */
object OfflineRoadRouter {
    private const val FILE_NAME = "offline-road-graph.json"
    private const val OVERPASS = "https://overpass-api.de/api/interpreter"

    fun download(context: Context, bounds: LatLngBounds, onProgress: (String) -> Unit, onFinished: (String) -> Unit) {
        Thread {
            try {
                onProgress("Offline road data download ho raha hai...")
                val south = bounds.southWest.latitude
                val west = bounds.southWest.longitude
                val north = bounds.northEast.latitude
                val east = bounds.northEast.longitude
                val query = "[out:json][timeout:45];(way[highway~\"^(motorway|trunk|primary|secondary|tertiary|unclassified|residential|service|living_street|motorway_link|trunk_link|primary_link|secondary_link|tertiary_link)$\"]($south,$west,$north,$east););out body;>;out skel qt;"
                val connection = (URL(OVERPASS).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15000
                    readTimeout = 60000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                    setRequestProperty("User-Agent", "ApnaKarobar-OfflineMaps/1.0")
                }
                val payload = "data=" + URLEncoder.encode(query, "UTF-8")
                connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()
                val root = JSONObject(response)
                val elements = root.getJSONArray("elements")
                require(elements.length() > 0) { "Is ilaqay ka road data nahi mila" }
                val file = File(context.filesDir, FILE_NAME)
                file.writeText(
                    JSONObject()
                        .put("south", south).put("west", west).put("north", north).put("east", east)
                        .put("elements", elements).toString()
                )
                onFinished("Offline map aur road data save ho gaya. Ab is downloaded ilaqay mein internet ke baghair direction mil sakti hai.")
            } catch (error: Exception) {
                onFinished("Offline road data download nahi hua: ${error.message ?: "Network error"}. Internet ke sath dobara download karein.")
            }
        }.start()
    }

    fun route(context: Context, origin: LatLng, destination: LatLng): List<LatLng>? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return null
        return runCatching {
            val root = JSONObject(file.readText())
            require(origin.latitude in root.getDouble("south")..root.getDouble("north") &&
                origin.longitude in root.getDouble("west")..root.getDouble("east") &&
                destination.latitude in root.getDouble("south")..root.getDouble("north") &&
                destination.longitude in root.getDouble("west")..root.getDouble("east")) {
                "Current location aur dukandar downloaded road area ke andar hone chahiye"
            }
            data class Node(val id: Long, val lat: Double, val lon: Double)
            data class Edge(val to: Long, val cost: Double)
            data class QueueItem(val id: Long, val cost: Double, val estimate: Double)
            val nodes = HashMap<Long, Node>()
            val adjacency = HashMap<Long, MutableList<Edge>>()
            val elements = root.getJSONArray("elements")
            for (i in 0 until elements.length()) {
                val item = elements.getJSONObject(i)
                if (item.optString("type") == "node") {
                    val id = item.getLong("id")
                    nodes[id] = Node(id, item.getDouble("lat"), item.getDouble("lon"))
                }
            }
            fun distance(a: Node, b: Node): Double {
                val lat1 = Math.toRadians(a.lat); val lat2 = Math.toRadians(b.lat)
                val dLat = lat2 - lat1; val dLon = Math.toRadians(b.lon - a.lon)
                val h = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
                return 6371000.0 * 2 * asin(sqrt(h.coerceIn(0.0, 1.0)))
            }
            fun nearest(point: LatLng): Node = nodes.values.minByOrNull {
                val dy = (it.lat - point.latitude) * 111320.0
                val dx = (it.lon - point.longitude) * 111320.0 * cos(Math.toRadians(point.latitude))
                dx * dx + dy * dy
            } ?: error("Downloaded road nodes missing")
            for (i in 0 until elements.length()) {
                val item = elements.getJSONObject(i)
                if (item.optString("type") != "way") continue
                val refs = item.optJSONArray("nodes") ?: continue
                val tags = item.optJSONObject("tags")
                val onewayValue = tags?.optString("oneway") ?: "no"
                val isRoundabout = tags?.optString("junction") == "roundabout"
                val reverseOnly = onewayValue == "-1"
                val oneWay = onewayValue == "yes" || onewayValue == "1" || isRoundabout || reverseOnly
                val orderedRefs = if (reverseOnly) {
                    (refs.length() - 1 downTo 0).map { refs.getLong(it) }
                } else {
                    (0 until refs.length()).map { refs.getLong(it) }
                }
                for (j in 0 until orderedRefs.size - 1) {
                    val from = nodes[orderedRefs[j]] ?: continue
                    val to = nodes[orderedRefs[j + 1]] ?: continue
                    val cost = distance(from, to)
                    adjacency.getOrPut(from.id) { mutableListOf() }.add(Edge(to.id, cost))
                    if (!oneWay) adjacency.getOrPut(to.id) { mutableListOf() }.add(Edge(from.id, cost))
                }
            }
            val start = nearest(origin)
            val goal = nearest(destination)
            val costs = HashMap<Long, Double>()
            val previous = HashMap<Long, Long>()
            // A* uses straight-line distance as an admissible heuristic, so
            // long offline routes explore far fewer irrelevant road nodes than Dijkstra.
            val queue = PriorityQueue<QueueItem>(compareBy { it.estimate })
            costs[start.id] = 0.0
            queue.add(QueueItem(start.id, 0.0, distance(start, goal)))
            while (queue.isNotEmpty()) {
                val current = queue.poll()
                if (current.cost != costs[current.id]) continue
                if (current.id == goal.id) break
                for (edge in adjacency[current.id].orEmpty()) {
                    val nextCost = current.cost + edge.cost
                    if (nextCost < (costs[edge.to] ?: Double.POSITIVE_INFINITY)) {
                        costs[edge.to] = nextCost
                        previous[edge.to] = current.id
                        val nextNode = nodes[edge.to] ?: continue
                        queue.add(QueueItem(edge.to, nextCost, nextCost + distance(nextNode, goal)))
                    }
                }
            }
            require(costs.containsKey(goal.id)) { "Downloaded road data mein connected route nahi mila" }
            val ids = mutableListOf<Long>()
            var cursor = goal.id
            ids.add(cursor)
            while (cursor != start.id) {
                cursor = previous[cursor] ?: error("Route trace incomplete")
                ids.add(cursor)
            }
            ids.reverse()
            buildList {
                add(origin)
                ids.forEach { id -> nodes[id]?.let { add(LatLng(it.lat, it.lon)) } }
                add(destination)
            }
        }.getOrNull()
    }
}

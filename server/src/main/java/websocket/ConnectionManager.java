package websocket;

import io.javalin.websocket.WsContext;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionManager {
    private final Map<Integer, Set<Connection>> connections = new ConcurrentHashMap<>();

    public void addConnection(Connection connection) {
        connections.computeIfAbsent(connection.gameID(), k -> new HashSet<>()).add(connection);
    }

    public void removeConnection(Connection connection) {
        Set<Connection> playersConnected = connections.get(connection.gameID());

        if (playersConnected != null) {
            playersConnected.remove(connection);
            if (playersConnected.isEmpty()) {
                connections.remove(connection.gameID());
            }
        }
    }

    public Set<Connection> getConnections(Integer gameID) {
            return connections.getOrDefault(gameID, Collections.emptySet());
        }

    public Connection searchAllConnections (WsContext wsContext) {
        for (Set<Connection> setConnections : connections.values()) {
            for (Connection connection : setConnections) {
                if (connection.wsContext().equals(wsContext)) {
                    return connection;
                }
            }
        }
        return null;
    }


}

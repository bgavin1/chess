package websocket;
import io.javalin.websocket.WsContext;

public record Connection(WsContext wsContext, String username, Integer gameID) {
}

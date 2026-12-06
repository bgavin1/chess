package ui;

import jakarta.websocket.ContainerProvider;
import jakarta.websocket.Session;
import jakarta.websocket.WebSocketContainer;
import jakarta.websocket.DeploymentException;
import java.io.IOException;
import java.net.URI;
import org.glassfish.tyrus.client.ClientManager;

public class WebSocketFacade {
    private Session session;
    private final String serverUrl;
    private final ServerMessageHandler messageHandler;
    private ClientManager client;


    public WebSocketFacade(String serverUrl, ServerMessageHandler messageHandler) {
        this.serverUrl = serverUrl;
        this.messageHandler = messageHandler;
    }

    public void connect() throws DeploymentException, IOException {
        WebSocketClientEndpoint wsClientEndpoint = new WebSocketClientEndpoint(messageHandler);
        client = ClientManager.createClient();
        session = client.connectToServer(
                wsClientEndpoint,
                URI.create(serverUrl)
        );
    }

    public void sendCommand(String message) throws IOException {
        session.getBasicRemote().sendText(message);
    }

    public void disconnect() throws IOException {
        if (session != null && session.isOpen()) {
            session.close();
        }
    }

}
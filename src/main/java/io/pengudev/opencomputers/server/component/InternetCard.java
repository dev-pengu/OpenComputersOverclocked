package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.AbstractValue;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.FileSystemConfig;
import io.pengudev.opencomputers.config.module.InternetConfig;
import io.pengudev.opencomputers.server.internet.InternetFilter;
import io.pengudev.opencomputers.server.internet.InternetHttp;
import io.pengudev.opencomputers.server.internet.InternetThreads;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Flow;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class InternetCard extends ManagedEnvironment implements DeviceInfo {

    private static final Map<String, String> DEVICE_INFO = Map.of(
            DeviceAttribute.Class, DeviceClass.Communication,
            DeviceAttribute.Description, "Internet modem",
            DeviceAttribute.Vendor, io.pengudev.opencomputers.Constants.DeviceInfo.DEFAULT_VENDOR,
            DeviceAttribute.Product, "SuperLink X-D4NK");

    private @Nullable Context owner;
    private final Set<Connection> connections = new HashSet<>();

    public InternetCard() {
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("internet", Visibility.Neighbors)
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return DEVICE_INFO;
    }

    private static InternetConfig config() {
        return ConfigModules.get(InternetConfig.class);
    }

    private interface Connection {

        void close();
    }

    // ----------------------------------------------------------------------- //

    @Callback(direct = true, doc = "function():boolean -- Returns whether HTTP requests can be made (config setting).")
    public Object[] isHttpEnabled(Context context, Arguments args) {
        return new Object[] { config().enableHttp };
    }

    @Callback(doc = "function(url:string[, postData:string[, headers:table[, method:string]]]):userdata -- Starts an HTTP request. If this returns true, further results will be pushed using `http_response` signals.")
    public synchronized Object[] request(Context context, Arguments args) throws IOException {
        checkOwner(context);
        String address = args.checkString(0);
        if (!InternetFilter.isAccessAllowed()) {
            return new Object[] { null, ErrorMessage.INTERNET_UNAVAILABLE };
        }
        if (!config().enableHttp) {
            return new Object[] { null, ErrorMessage.HTTP_UNAVAILABLE };
        }
        if (connections.size() >= config().maxTcpConnections) {
            throw new IOException(ErrorMessage.TOO_MANY_OPEN_CONNECTIONS);
        }
        String post = args.isString(1) ? args.checkString(1) : null;
        Map<String, String> headers = new HashMap<>();
        if (args.isTable(2)) {
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) args.checkTable(2)).entrySet()) {
                if (entry.getKey() instanceof String key && entry.getValue() != null) {
                    headers.put(key, entry.getValue() instanceof byte[] bytes ?
                            new String(bytes, StandardCharsets.UTF_8) : entry.getValue().toString());
                }
            }
        }
        if (!config().enableHttpHeaders && !headers.isEmpty()) {
            return new Object[] { null, "http request headers are unavailable" };
        }
        String method = args.isString(3) ? args.checkString(3) : null;
        HttpRequest request = new HttpRequest(this, InternetHttp.request(checkAddress(address), post, headers, method));
        connections.add(request);
        return new Object[] { request };
    }

    @Callback(direct = true,
              doc = "function():boolean -- Returns whether TCP connections can be made (config setting).")
    public Object[] isTcpEnabled(Context context, Arguments args) {
        return new Object[] { config().enableTcp };
    }

    @Callback(doc = "function(address:string[, port:number]):userdata -- Opens a new TCP connection. Returns the handle of the connection.")
    public synchronized Object[] connect(Context context, Arguments args) throws IOException {
        checkOwner(context);
        String address = args.checkString(0);
        int port = args.optInteger(1, -1);
        if (!InternetFilter.isAccessAllowed()) {
            return new Object[] { null, ErrorMessage.INTERNET_UNAVAILABLE };
        }
        if (!config().enableTcp) {
            return new Object[] { null, ErrorMessage.TCP_UNAVAILABLE };
        }
        if (connections.size() >= config().maxTcpConnections) {
            throw new IOException(ErrorMessage.TOO_MANY_OPEN_CONNECTIONS);
        }
        TcpSocket socket = new TcpSocket(this, checkUri(address, port), port);
        connections.add(socket);
        return new Object[] { socket };
    }

    private void checkOwner(Context context) {
        if (owner == null || context.node() != owner.node()) {
            throw new IllegalArgumentException("can only be used by the owning computer");
        }
    }

    private synchronized void closeAll() {
        for (Connection connection : List.copyOf(connections)) {
            connection.close();
        }
        connections.clear();
    }

    private synchronized void remove(Connection connection) {
        connections.remove(connection);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public synchronized void onConnect(Node node) {
        super.onConnect(node);
        if (owner == null && node.host() instanceof Context context && node.isNeighborOf(node())) {
            owner = context;
        }
    }

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        boolean lostOwner;
        synchronized (this) {
            lostOwner = owner != null && (node == node() || node.host() == owner);
            if (lostOwner) {
                owner = null;
            }
        }
        if (lostOwner) {
            closeAll();
        }
    }

    @Override
    public void onMessage(Message message) {
        super.onMessage(message);
        Context owner = this.owner;
        if ((message.name().equals("computer.stopped") || message.name().equals("computer.started")) &&
                owner != null && owner.node() != null && message.source() == owner.node()) {
            closeAll();
        }
    }

    private void signal(String name, Object... args) {
        Node node = node();
        if (node != null) {
            Object[] values = new Object[args.length + 1];
            values[0] = name;
            System.arraycopy(args, 0, values, 1, args.length);
            node.sendToVisible("computer.signal", values);
        }
    }

    // ----------------------------------------------------------------------- //
    // Addresses

    /** A TCP address: {@code host:port}, or a URI with a host; the port may be given separately. */
    static URI checkUri(String address, int port) {
        try {
            URI parsed = new URI(address);
            if (parsed.getHost() != null && (parsed.getPort() > 0 || port > 0)) {
                return parsed;
            }
        } catch (URISyntaxException ignored) {
            // Try as host:port.
        }
        try {
            URI simple = new URI("oc://" + address);
            if (simple.getHost() != null) {
                if (simple.getPort() > 0) {
                    return simple;
                }
                if (port > 0) {
                    return new URI(simple + ":" + port);
                }
            }
        } catch (URISyntaxException ignored) {
            // Invalid either way.
        }
        throw new IllegalArgumentException("address could not be parsed or no valid port given");
    }

    static URI checkAddress(String address) throws FileNotFoundException {
        return InternetHttp.parse(address);
    }

    private static int maxReadBuffer() {
        return ConfigModules.get(FileSystemConfig.class).maxReadBuffer;
    }

    private static IOException unwrap(ExecutionException e) {
        return e.getCause() instanceof IOException io ? io :
                new IOException(e.getCause() == null ? e.toString() : String.valueOf(e.getCause().getMessage()));
    }

    // ----------------------------------------------------------------------- //

    public static class TcpSocket extends AbstractValue implements Connection {

        private @Nullable InternetCard owner;
        private @Nullable SocketChannel channel;
        private @Nullable Future<InetAddress> address;
        private boolean isAddressResolved;
        private final String id = UUID.randomUUID().toString();

        public TcpSocket() {}

        TcpSocket(InternetCard owner, URI uri, int port) throws IOException {
            this.owner = owner;
            this.channel = SocketChannel.open();
            this.channel.configureBlocking(false);
            SocketChannel channel = this.channel;
            this.address = InternetThreads.pool().submit(() -> {
                InetAddress resolved = InetAddress.getByName(uri.getHost());
                InternetFilter.check(resolved, uri.getHost());
                channel.connect(new InetSocketAddress(resolved, uri.getPort() != -1 ? uri.getPort() : port));
                return resolved;
            });
        }

        private void notifyWhenReadable() {
            InternetCard card = owner;
            SocketChannel channel = this.channel;
            if (card != null && channel != null) {
                InternetThreads.notifyWhenReadable(channel, () -> card.signal("internet_ready", id));
            }
        }

        @Callback(doc = "function():boolean -- Ensures a socket is connected. Errors if the connection failed.")
        public Object[] finishConnect(Context context, Arguments args) throws IOException {
            boolean connected;
            synchronized (this) {
                connected = checkConnected();
            }
            notifyWhenReadable();
            return new Object[] { connected };
        }

        @Callback(doc = "function([n:number]):string -- Tries to read data from the socket stream. Returns the read byte array.")
        public synchronized Object[] read(Context context, Arguments args) throws IOException {
            int n = Math.min(maxReadBuffer(), Math.max(0, args.optInteger(0, Integer.MAX_VALUE)));
            if (!checkConnected()) {
                return new Object[] { new byte[0] };
            }
            ByteBuffer buffer = ByteBuffer.allocate(n);
            int read = channel.read(buffer);
            if (read == -1) {
                return new Object[] { null };
            }
            notifyWhenReadable();
            byte[] result = new byte[read];
            buffer.flip();
            buffer.get(result);
            return new Object[] { result };
        }

        @Callback(doc = "function(data:string):number -- Tries to write data to the socket stream. Returns the number of bytes written.")
        public synchronized Object[] write(Context context, Arguments args) throws IOException {
            if (!checkConnected()) {
                return new Object[] { 0 };
            }
            return new Object[] { channel.write(ByteBuffer.wrap(args.checkByteArray(0))) };
        }

        @Callback(direct = true, doc = "function() -- Closes an open socket stream.")
        public Object[] close(Context context, Arguments args) {
            close();
            return null;
        }

        @Callback(direct = true, doc = "function():string -- Returns connection ID.")
        public Object[] id(Context context, Arguments args) {
            return new Object[] { id };
        }

        @Override
        public void dispose(Context context) {
            super.dispose(context);
            close();
        }

        @Override
        public void close() {
            InternetCard card;
            synchronized (this) {
                card = owner;
                if (card == null) {
                    return;
                }
                owner = null;
                if (address != null) {
                    address.cancel(true);
                }
                try {
                    if (channel != null) {
                        channel.close();
                    }
                } catch (IOException ignored) {
                    // Closed anyway.
                }
                address = null;
                channel = null;
            }
            card.remove(this);
        }

        private boolean checkConnected() throws IOException {
            if (owner == null || channel == null || address == null) {
                throw new IOException(ErrorMessage.CONNECTION_LOST);
            }
            try {
                if (isAddressResolved) {
                    return channel.finishConnect();
                }
                if (address.isDone()) {
                    try {
                        address.get();
                    } catch (ExecutionException e) {
                        throw unwrap(e);
                    }
                    isAddressResolved = true;
                }
                return false;
            } catch (IOException | InterruptedException | RuntimeException e) {
                close();
                return false;
            }
        }
    }

    // ----------------------------------------------------------------------- //

    public static class HttpRequest extends AbstractValue implements Connection {

        private @Nullable InternetCard owner;
        private @Nullable CompletableFuture<Void> connected;
        private @Nullable Flow.Subscription subscription;
        private @Nullable Object[] response;
        private final ArrayDeque<byte[]> received = new ArrayDeque<>();
        private int headOffset;
        /** Whether more of the body was asked for and hasn't come yet. */
        private boolean pending;
        /** Counts the asks for more of the body, so a read timeout knows whether its ask was answered. */
        private int asks;
        private boolean eof;
        private @Nullable IOException failure;

        public HttpRequest() {}

        HttpRequest(InternetCard owner, java.net.http.HttpRequest request) {
            this.owner = owner;
            this.connected = send(request, 0);
        }

        /** Sends the request, following redirects, and completes when the final response's headers are in. */
        private CompletableFuture<Void> send(java.net.http.HttpRequest request, int redirects) {
            URI uri = request.uri();
            return CompletableFuture.runAsync(() -> checkAllowed(uri), InternetThreads.pool())
                    .thenCompose(ignored -> client().sendAsync(request, info -> subscriber(request, info)))
                    .thenCompose(reply -> {
                        Optional<java.net.http.HttpRequest> next = InternetHttp.redirect(request, reply.statusCode(),
                                reply.headers());
                        if (next.isPresent()) {
                            if (redirects >= InternetHttp.MAX_REDIRECTS) {
                                throw new CompletionException(new IOException("too many redirects"));
                            }
                            return send(next.get(), redirects + 1);
                        }
                        if (reply.statusCode() >= 400) {
                            throw new CompletionException(InternetHttp.statusError(uri, reply.statusCode()));
                        }
                        return CompletableFuture.completedFuture(null);
                    });
        }

        private static void checkAllowed(URI uri) {
            try {
                InternetFilter.check(InetAddress.getByName(uri.getHost()), uri.getHost());
            } catch (UnknownHostException e) {
                throw new CompletionException(new IOException("unknown host: " +
                        (e.getMessage() != null ? e.getMessage() : e.toString())));
            } catch (IOException e) {
                throw new CompletionException(e);
            }
        }

        private static HttpClient client() {
            try {
                return InternetHttp.client();
            } catch (IOException e) {
                throw new CompletionException(e);
            }
        }

        private HttpResponse.BodySubscriber<Void> subscriber(java.net.http.HttpRequest request,
                                                             HttpResponse.ResponseInfo info) {
            if (InternetHttp.redirect(request, info.statusCode(), info.headers()).isPresent() ||
                    info.statusCode() >= 400) {
                if (info.statusCode() >= 400) {
                    setResponse(info);
                }
                return HttpResponse.BodySubscribers.discarding();
            }
            setResponse(info);
            return new Body();
        }

        private synchronized void setResponse(HttpResponse.ResponseInfo info) {
            Map<String, String[]> headers = new HashMap<>();
            info.headers().map()
                    .forEach((key, values) -> headers.put(InternetHttp.headerName(key), values.toArray(new String[0])));
            response = new Object[] { info.statusCode(), InternetHttp.reasonPhrase(info.statusCode()), headers };
        }

        /** Takes the body as it arrives, a piece at a time, when the computer has read what came before. */
        private final class Body implements HttpResponse.BodySubscriber<Void> {

            @Override
            public CompletionStage<Void> getBody() {
                return CompletableFuture.completedStage(null);
            }

            @Override
            public void onSubscribe(Flow.Subscription subscription) {
                synchronized (HttpRequest.this) {
                    if (owner == null) {
                        subscription.cancel();
                        return;
                    }
                    HttpRequest.this.subscription = subscription;
                    askForMore();
                }
            }

            @Override
            public void onNext(List<ByteBuffer> items) {
                synchronized (HttpRequest.this) {
                    pending = false;
                    for (ByteBuffer item : items) {
                        byte[] bytes = new byte[item.remaining()];
                        item.get(bytes);
                        if (bytes.length > 0) {
                            received.add(bytes);
                        }
                    }
                }
            }

            @Override
            public void onError(Throwable error) {
                synchronized (HttpRequest.this) {
                    pending = false;
                    eof = true;
                    if (failure == null) {
                        failure = asIOException(error);
                    }
                }
            }

            @Override
            public void onComplete() {
                synchronized (HttpRequest.this) {
                    pending = false;
                    eof = true;
                }
            }
        }

        private synchronized void askForMore() {
            if (pending || eof || subscription == null || owner == null) {
                return;
            }
            pending = true;
            int ask = ++asks;
            Flow.Subscription current = subscription;
            int timeout = ConfigModules.get(InternetConfig.class).requestTimeout;
            if (timeout > 0) {
                CompletableFuture.delayedExecutor(timeout, TimeUnit.SECONDS, InternetThreads.pool()).execute(() -> {
                    synchronized (this) {
                        if (pending && asks == ask) {
                            pending = false;
                            eof = true;
                            failure = new IOException("read timed out");
                            current.cancel();
                        }
                    }
                });
            }
            current.request(1);
        }

        @Callback(doc = "function():boolean -- Ensures a response is available. Errors if the connection failed.")
        public synchronized Object[] finishConnect(Context context, Arguments args) throws IOException {
            return new Object[] { checkResponse() };
        }

        @Callback(direct = true, doc = "function():number, string, table -- Get response code, message and headers.")
        public synchronized Object[] response(Context context, Arguments args) {
            return response != null ? response.clone() : new Object[] { null };
        }

        @Callback(doc = "function([n:number]):string -- Tries to read data from the response. Returns the read byte array.")
        public synchronized Object[] read(Context context, Arguments args) throws IOException {
            int n = Math.min(maxReadBuffer(), Math.max(0, args.optInteger(0, Integer.MAX_VALUE)));
            if (!checkResponse()) {
                return new Object[] { new byte[0] };
            }
            ByteArrayOutputStream result = new ByteArrayOutputStream();
            while (result.size() < n && !received.isEmpty()) {
                byte[] head = received.peek();
                int count = Math.min(n - result.size(), head.length - headOffset);
                result.write(head, headOffset, count);
                headOffset += count;
                if (headOffset == head.length) {
                    received.poll();
                    headOffset = 0;
                }
            }
            if (received.isEmpty()) {
                askForMore();
            }
            if (result.size() == 0 && eof) {
                if (failure != null) {
                    throw failure;
                }
                return new Object[] { null };
            }
            return new Object[] { result.toByteArray() };
        }

        @Callback(direct = true, doc = "function() -- Closes an open socket stream.")
        public Object[] close(Context context, Arguments args) {
            close();
            return null;
        }

        @Override
        public void dispose(Context context) {
            super.dispose(context);
            close();
        }

        @Override
        public void close() {
            InternetCard card;
            synchronized (this) {
                card = owner;
                if (card == null) {
                    return;
                }
                owner = null;
                if (connected != null) {
                    connected.cancel(true);
                }
                if (subscription != null) {
                    subscription.cancel();
                }
                connected = null;
                subscription = null;
                received.clear();
            }
            card.remove(this);
        }

        private boolean checkResponse() throws IOException {
            if (owner == null || connected == null) {
                throw new IOException(ErrorMessage.CONNECTION_LOST);
            }
            if (!connected.isDone()) {
                return false;
            }
            try {
                connected.join();
            } catch (CompletionException | CancellationException e) {
                throw asIOException(e);
            }
            return true;
        }

        private static IOException asIOException(Throwable error) {
            Throwable cause = error;
            while ((cause instanceof CompletionException || cause instanceof ExecutionException) &&
                    cause.getCause() != null) {
                cause = cause.getCause();
            }
            if (cause instanceof FileNotFoundException notFound) {
                return notFound;
            }
            String message = cause.getMessage();
            if (cause instanceof ConnectException && message == null) {
                message = "connection refused";
            }
            return new IOException(message != null ? message : cause.toString(), cause);
        }
    }
}

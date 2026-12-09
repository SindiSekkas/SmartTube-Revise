package com.liskovsoft.smartyoutubetv2.tv.you.system;

import android.os.Handler;
import android.os.Looper;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;

/**
 * FileFromPhone.dc.html: a page on the home network where a phone sends one file to the TV. The
 * address has a random part, so only the phone that scanned the code finds it. GET gives the page
 * and its fonts, POST with the file as its body saves the file and hands it over on the main thread.
 */
final class UploadServer {
    /** Subscription exports are text of a few hundred kilobytes; anything far bigger isn't one. */
    private static final int MAX_BYTES = 20 * 1024 * 1024;

    interface Listener {
        void onFile(File file);
    }

    private final String mPage;
    private final Map<String, byte[]> mFiles;
    private final File mTarget;
    private final Listener mListener;
    private final Handler mMain = new Handler(Looper.getMainLooper());
    private final String mToken = token();
    private ServerSocket mSocket;

    /** @param files what the page loads besides itself, by name: its fonts */
    UploadServer(String page, Map<String, byte[]> files, File target, Listener listener) {
        mPage = page;
        mFiles = files;
        mTarget = target;
        mListener = listener;
    }

    /** @return the address of the page, or null when the TV has no network address */
    String start() {
        String ip = lanAddress();

        if (ip == null) {
            return null;
        }

        try {
            mSocket = new ServerSocket(0);
        } catch (IOException e) {
            return null;
        }

        ServerSocket socket = mSocket;
        new Thread(() -> {
            while (!socket.isClosed()) {
                try (Socket client = socket.accept()) {
                    client.setSoTimeout(30_000);
                    serve(client);
                } catch (IOException e) {
                    // A broken request or the server closing: wait for the next one.
                }
            }
        }, "UploadServer").start();

        return String.format(Locale.ROOT, "http://%s:%d/%s/", ip, socket.getLocalPort(), mToken);
    }

    void stop() {
        if (mSocket != null) {
            try {
                mSocket.close();
            } catch (IOException e) {
                // Closed already.
            }
            mSocket = null;
        }
    }

    private void serve(Socket client) throws IOException {
        InputStream in = new BufferedInputStream(client.getInputStream());
        OutputStream out = client.getOutputStream();
        String[] request = readLine(in).split(" ");
        long length = -1;

        for (String header = readLine(in); !header.isEmpty(); header = readLine(in)) {
            if (header.toLowerCase(Locale.ROOT).startsWith("content-length:")) {
                length = Long.parseLong(header.substring(15).trim());
            }
        }

        String prefix = "/" + mToken + "/";
        String name = request.length < 2 || !request[1].startsWith(prefix) ? null : request[1].substring(prefix.length());

        if (name == null || !name.isEmpty() && !mFiles.containsKey(name)) {
            respond(out, "404 Not Found", "text/plain", text("Not found"));
        } else if (request[0].equals("GET")) {
            respond(out, "200 OK", name.isEmpty() ? "text/html; charset=utf-8" : "font/ttf", name.isEmpty() ? text(mPage) : mFiles.get(name));
        } else if (request[0].equals("POST") && name.isEmpty() && length > 0 && length <= MAX_BYTES) {
            save(in, length);
            respond(out, "200 OK", "text/plain", text("ok"));
            mMain.post(() -> mListener.onFile(mTarget));
        } else {
            respond(out, "400 Bad Request", "text/plain", text("Bad request"));
        }
    }

    private void save(InputStream in, long length) throws IOException {
        try (OutputStream file = new FileOutputStream(mTarget)) {
            byte[] buffer = new byte[8192];

            for (long left = length; left > 0; ) {
                int read = in.read(buffer, 0, (int) Math.min(buffer.length, left));

                if (read < 0) {
                    throw new IOException("The file ended early");
                }

                file.write(buffer, 0, read);
                left -= read;
            }
        }
    }

    private static byte[] text(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static void respond(OutputStream out, String status, String type, byte[] bytes) throws IOException {
        String head = "HTTP/1.1 " + status + "\r\nContent-Type: " + type + "\r\nContent-Length: " + bytes.length +
                "\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n";
        out.write(head.getBytes(StandardCharsets.US_ASCII));
        out.write(bytes);
        out.flush();
    }

    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream();

        for (int b = in.read(); b != '\n'; b = in.read()) {
            if (b < 0) {
                throw new IOException("The request ended early");
            }
            if (b != '\r' && line.size() < 8192) {
                line.write(b);
            }
        }

        return line.toString("US-ASCII");
    }

    private static String token() {
        byte[] bytes = new byte[9];
        new SecureRandom().nextBytes(bytes);
        StringBuilder token = new StringBuilder();

        for (byte b : bytes) {
            token.append(String.format(Locale.ROOT, "%02x", b));
        }

        return token.toString();
    }

    /** The TV's address on the home network: the first private IPv4 address of a working interface. */
    private static String lanAddress() {
        try {
            for (NetworkInterface face : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!face.isUp() || face.isLoopback()) {
                    continue;
                }

                for (InetAddress address : Collections.list(face.getInetAddresses())) {
                    if (address instanceof Inet4Address && address.isSiteLocalAddress()) {
                        return address.getHostAddress();
                    }
                }
            }
        } catch (IOException | NullPointerException e) {
            // No interfaces to look at.
        }

        return null;
    }
}

package com.college.docverify.documents.infrastructure;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.documents.domain.MalwareScanner;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Talks to a ClamAV daemon (clamd) with the INSTREAM command. If the scanner is down, uploads are refused (fail closed). */
@Component
@ConditionalOnProperty(prefix = "docverify.malware.clamav", name = "enabled", havingValue = "true")
class ClamAvScanner implements MalwareScanner {

    private static final Logger log = LoggerFactory.getLogger(ClamAvScanner.class);
    private static final int CHUNK = 8192;

    private final String host;
    private final int port;
    private final int timeoutMillis;

    ClamAvScanner(@Value("${docverify.malware.clamav.host:localhost}") String host,
            @Value("${docverify.malware.clamav.port:3310}") int port,
            @Value("${docverify.malware.clamav.timeout-millis:15000}") int timeoutMillis) {
        this.host = host;
        this.port = port;
        this.timeoutMillis = timeoutMillis;
    }

    @Override
    public ScanResult scan(byte[] content) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMillis);
            socket.setSoTimeout(timeoutMillis);
            OutputStream out = socket.getOutputStream();
            out.write("zINSTREAM\0".getBytes(StandardCharsets.US_ASCII));
            for (int offset = 0; offset < content.length; offset += CHUNK) {
                int length = Math.min(CHUNK, content.length - offset);
                out.write(ByteBuffer.allocate(4).putInt(length).array());
                out.write(content, offset, length);
            }
            out.write(new byte[] {0, 0, 0, 0});
            out.flush();

            String reply = new String(socket.getInputStream().readAllBytes(), StandardCharsets.US_ASCII)
                    .replace("\0", "").trim();
            if (reply.endsWith("OK")) {
                return ScanResult.ok();
            }
            if (reply.endsWith("FOUND")) {
                return ScanResult.infected(reply);
            }
            log.error("Unexpected ClamAV reply: {}", reply);
        } catch (IOException e) {
            log.error("ClamAV is not reachable at {}:{}", host, port, e);
        }
        throw DocVerifyException.serviceUnavailable("scanner-unavailable", "Security scan unavailable",
                "The file could not be scanned right now. Please try again in a few minutes.");
    }
}
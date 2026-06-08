package com.logtail.tailing;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
public class FileTailingService implements TailLogService {

    private static final Logger log = LoggerFactory.getLogger(FileTailingService.class);

    @Value("${log-viewer.file-path}")
    private String filePath;

    @Value("${log-viewer.tail-lines:50}")
    private int tailLines;

    private long position;
    private final StringBuilder partial = new StringBuilder();

    @PostConstruct
    void init() {
        position = computeInitialPosition();
        log.info("Tailing {} from byte position {} ({} lines from EOF)", filePath, position, tailLines);
    }

    @Override
    public List<String> tail() {
        File file = new File(filePath);
        if (!file.exists()) return List.of();
        long size = file.length();
        if (size < position) { position = 0; partial.setLength(0); } // file rotation
        if (size <= position) return List.of();

        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            raf.seek(position);
            byte[] buf = new byte[8192];
            int n;
            while ((n = raf.read(buf)) != -1)
                partial.append(new String(buf, 0, n, StandardCharsets.UTF_8));
            position = raf.getFilePointer();
        } catch (IOException e) {
            log.warn("Error reading {}: {}", filePath, e.getMessage());
            return List.of();
        }

        List<String> lines = new ArrayList<>();
        int idx;
        while ((idx = partial.indexOf("\n")) >= 0) {
            String line = partial.substring(0, idx).stripTrailing();
            partial.delete(0, idx + 1);
            if (!line.isEmpty()) lines.add(line);
        }
        return lines;
    }

    private long computeInitialPosition() {
        File file = new File(filePath);
        if (!file.exists() || file.length() == 0) return 0;

        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            long pos = file.length();
            int newlines = 0;
            byte[] buf = new byte[4096];

            while (pos > 0) {
                long readFrom = Math.max(0, pos - buf.length);
                int toRead = (int) (pos - readFrom);
                raf.seek(readFrom);
                raf.readFully(buf, 0, toRead);
                for (int i = toRead - 1; i >= 0; i--) {
                    if (buf[i] == '\n' && ++newlines == tailLines)
                        return readFrom + i + 1;
                }
                pos = readFrom;
            }
        } catch (IOException e) {
            log.warn("Could not compute initial position, starting from EOF: {}", e.getMessage());
            return new File(filePath).length();
        }
        return 0;
    }
}

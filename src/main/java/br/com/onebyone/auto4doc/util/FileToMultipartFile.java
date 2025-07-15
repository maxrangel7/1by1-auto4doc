package br.com.onebyone.auto4doc.util;

import org.springframework.web.multipart.MultipartFile;
import java.io.*;

public class FileToMultipartFile implements MultipartFile {
    private final File file;
    private final String contentType;

    public FileToMultipartFile(File file, String contentType) {
        this.file = file;
        this.contentType = contentType;
    }

    @Override public String getName() { return file.getName(); }
    @Override public String getOriginalFilename() { return file.getName(); }
    @Override public String getContentType() { return contentType; }
    @Override public boolean isEmpty() { return file.length() == 0; }
    @Override public long getSize() { return file.length(); }
    @Override public byte[] getBytes() throws IOException { return java.nio.file.Files.readAllBytes(file.toPath()); }
    @Override public InputStream getInputStream() throws IOException { return new FileInputStream(file); }
    @Override public void transferTo(File dest) throws IOException { java.nio.file.Files.copy(file.toPath(), dest.toPath()); }
}

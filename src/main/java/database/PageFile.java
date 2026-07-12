package database;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;

/**
 * read() читает существующую страницу;
 * write() перезаписывает существующую страницу;
 * append() добавляет новую пустую страницу в конец файла;
 * pageCount() вычисляет количество страниц по размеру файла.
 */
public class PageFile implements AutoCloseable {

    private final Path path;
    private final FileChannel channel;

    private PageFile(Path path, FileChannel channel) {
        this.path = path;
        this.channel = channel;
    }

    public static PageFile create(Path path) {
        Objects.requireNonNull(path, "Path must not be null");

        try {
            Path absolutePath = path.toAbsolutePath();

            Path parent = absolutePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }

            FileChannel channel = FileChannel.open(
                    absolutePath,
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.READ,
                    StandardOpenOption.WRITE
            );

            return new PageFile(absolutePath, channel);
        }
        catch (IOException e) {
            throw new StorageException("Failed to create page file: " + path, e);
        }
    }

    public static PageFile open(Path path) {
        Objects.requireNonNull(path, "Path must not be null");

        try {
            Path absolutePath = path.toAbsolutePath();

            FileChannel channel = FileChannel.open(
                    absolutePath,
                    StandardOpenOption.READ,
                    StandardOpenOption.WRITE
            );

            PageFile pageFile = new PageFile(absolutePath, channel);
            pageFile.validateFileSize();

            return pageFile;
        }
        catch (IOException e) {
            throw new StorageException("Failed to open page file: " + path, e);
        }
    }

    public Page read(long pageId) {
        validateExistingPageId(pageId);

        byte[] data = new byte[Page.PAGE_SIZE];
        ByteBuffer target = ByteBuffer.wrap(data);

        long offset = offsetOf(pageId);

        try {
            readFully(target, offset);
            return new Page(pageId, data);
        }
        catch (IOException e) {
            throw new StorageException("Failed to read page " + pageId + " from " + path, e);
        }
    }

    public void write(Page page) {
        Objects.requireNonNull(page, "Page must not be null");
        validateExistingPageId(page.pageId());

        ByteBuffer source = ByteBuffer.wrap(page.copyData());
        long offset = offsetOf(page.pageId());

        try {
            writeFully(source, offset);
        }
        catch (IOException e) {
            throw new StorageException("Failed to write page " + page.pageId() + " to " + path, e);
        }
    }

    public Page append() {
        long pageId = pageCount();
        Page page = new Page(pageId);

        ByteBuffer source = ByteBuffer.wrap(page.copyData());
        long offset = offsetOf(pageId);

        try {
            writeFully(source, offset);
            return page;
        }
        catch (IOException e) {
            throw new StorageException("Failed to append page " + pageId + " to " + path, e);
        }
    }

    public long pageCount() {
        try {
            return channel.size() / Page.PAGE_SIZE;
        }
        catch (IOException e) {
            throw new StorageException("Failed to get page count for " + path, e);
        }
    }

    @Override
    public void close() {
        try {
            channel.close();
        }
        catch (IOException e) {
            throw new StorageException("Failed to close page file: " + path, e);
        }
    }

    private void validateExistingPageId(long pageId) {
        if (pageId < 0) {
            throw new IllegalArgumentException("Page id must not be negative: " + pageId);
        }

        long pageCount = pageCount();

        if (pageId >= pageCount) {
            throw new IllegalArgumentException("Page " + pageId + " does not exist; page count is " + pageCount);
        }
    }

    private void validateFileSize() throws IOException {
        long fileSize = channel.size();

        if (fileSize % Page.PAGE_SIZE != 0) {
            channel.close();

            throw new StorageException("Invalid page file size " + fileSize + ": expected a multiple of " + Page.PAGE_SIZE);
        }
    }

    private static long offsetOf(long pageId) {
        if (pageId < 0) {
            throw new IllegalArgumentException("Page id must not be negative: " + pageId);
        }

        try {

            return Math.multiplyExact(pageId, (long) Page.PAGE_SIZE);
        }
        catch (ArithmeticException e) {
            throw new IllegalArgumentException("Page offset overflow for page id: " + pageId, e);
        }
    }

    private void readFully(ByteBuffer target, long offset) throws IOException {
        long position = offset;

        while (target.hasRemaining()) {
            int bytesRead = channel.read(target, position);

            if (bytesRead < 0) {
                throw new IOException("Unexpected end of file at position " + position);
            }

            if (bytesRead == 0) {
                Thread.onSpinWait();
                continue;
            }

            position += bytesRead;
        }
    }

    private void writeFully(ByteBuffer source, long offset) throws IOException {
        long position = offset;

        while (source.hasRemaining()) {

            int bytesWritten = channel.write(source, position);

            if (bytesWritten == 0) {
                Thread.onSpinWait();
                continue;
            }

            position += bytesWritten;
        }
    }

    public void force() {
        try {
            channel.force(true);
        }
        catch (IOException e) {
            throw new StorageException("Failed to flush page file: " + path, e);
        }
    }
}

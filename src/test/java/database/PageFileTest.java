package database;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PageFileTest {

    @TempDir
    Path tempDirectory;

    @Test
    void shouldCreateEmptyPageFile() {
        Path path = tempDirectory.resolve("database.db");

        try (PageFile pageFile = PageFile.create(path)) {
            assertTrue(Files.exists(path));
            assertEquals(0, pageFile.pageCount());
        }
    }

    @Test
    void shouldRejectCreatingExistingFile() throws IOException {
        Path path = tempDirectory.resolve("database.db");
        Files.createFile(path);

        assertThrows(
                StorageException.class,
                () -> PageFile.create(path)
        );
    }

    @Test
    void shouldOpenExistingEmptyFile() throws IOException {
        Path path = tempDirectory.resolve("database.db");
        Files.createFile(path);

        try (PageFile pageFile = PageFile.open(path)) {
            assertEquals(0, pageFile.pageCount());
        }
    }

    @Test
    void shouldRejectOpeningMissingFile() {
        Path path = tempDirectory.resolve("missing.db");

        assertThrows(
                StorageException.class,
                () -> PageFile.open(path)
        );
    }

    @Test
    void shouldAppendEmptyPage() throws IOException {
        Path path = tempDirectory.resolve("database.db");

        try (PageFile pageFile = PageFile.create(path)) {
            Page page = pageFile.append();

            assertEquals(0, page.pageId());
            assertEquals(1, pageFile.pageCount());
            assertEquals(Page.PAGE_SIZE, Files.size(path));
            assertArrayEquals(new byte[Page.PAGE_SIZE], page.copyData());
        }
    }

    @Test
    void shouldAssignSequentialPageIds() {
        Path path = tempDirectory.resolve("database.db");

        try (PageFile pageFile = PageFile.create(path)) {
            Page first = pageFile.append();
            Page second = pageFile.append();
            Page third = pageFile.append();

            assertEquals(0, first.pageId());
            assertEquals(1, second.pageId());
            assertEquals(2, third.pageId());
            assertEquals(3, pageFile.pageCount());
        }
    }

    @Test
    void shouldWriteAndReadPage() {
        Path path = tempDirectory.resolve("database.db");

        try (PageFile pageFile = PageFile.create(path)) {
            Page page = pageFile.append();

            page.writeInt(0, 123);
            page.writeLong(100, 9_876_543_210L);
            page.writeBytes(200, new byte[]{10, 20, 30});

            pageFile.write(page);

            Page restored = pageFile.read(page.pageId());

            assertEquals(123, restored.readInt(0));
            assertEquals(9_876_543_210L, restored.readLong(100));
            assertArrayEquals(
                    new byte[]{10, 20, 30},
                    restored.readBytes(200, 3)
            );
        }
    }

    @Test
    void shouldPersistPagesAcrossReopen() {
        Path path = tempDirectory.resolve("database.db");

        try (PageFile pageFile = PageFile.create(path)) {
            Page page = pageFile.append();
            page.writeInt(0, 42);

            pageFile.write(page);
            pageFile.force();
        }

        try (PageFile pageFile = PageFile.open(path)) {
            assertEquals(1, pageFile.pageCount());
            assertEquals(42, pageFile.read(0).readInt(0));
        }
    }

    @Test
    void shouldKeepPagesIndependent() {
        Path path = tempDirectory.resolve("database.db");

        try (PageFile pageFile = PageFile.create(path)) {
            Page first = pageFile.append();
            Page second = pageFile.append();

            first.writeInt(0, 111);
            second.writeInt(0, 222);

            pageFile.write(first);
            pageFile.write(second);

            assertEquals(111, pageFile.read(0).readInt(0));
            assertEquals(222, pageFile.read(1).readInt(0));
        }
    }

    @Test
    void shouldOverwriteExistingPageWithoutChangingFileSize()
            throws IOException {

        Path path = tempDirectory.resolve("database.db");

        try (PageFile pageFile = PageFile.create(path)) {
            Page page = pageFile.append();
            long sizeBefore = Files.size(path);

            page.writeInt(0, 100);
            pageFile.write(page);

            page.writeInt(0, 200);
            pageFile.write(page);

            assertEquals(sizeBefore, Files.size(path));
            assertEquals(200, pageFile.read(0).readInt(0));
        }
    }

    @Test
    void shouldRejectReadingNegativePageId() {
        Path path = tempDirectory.resolve("database.db");

        try (PageFile pageFile = PageFile.create(path)) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> pageFile.read(-1)
            );
        }
    }

    @Test
    void shouldRejectReadingMissingPage() {
        Path path = tempDirectory.resolve("database.db");

        try (PageFile pageFile = PageFile.create(path)) {
            pageFile.append();

            assertThrows(
                    IllegalArgumentException.class,
                    () -> pageFile.read(1)
            );
        }
    }

    @Test
    void shouldRejectWritingMissingPage() {
        Path path = tempDirectory.resolve("database.db");

        try (PageFile pageFile = PageFile.create(path)) {
            Page nonexistentPage = new Page(0);

            assertThrows(
                    IllegalArgumentException.class,
                    () -> pageFile.write(nonexistentPage)
            );
        }
    }

    @Test
    void shouldRejectFileWithPartialPage() throws IOException {
        Path path = tempDirectory.resolve("database.db");
        Files.write(path, new byte[Page.PAGE_SIZE + 1]);

        assertThrows(
                StorageException.class,
                () -> PageFile.open(path)
        );
    }

    @Test
    void shouldCreateParentDirectories() {
        Path path = tempDirectory
                .resolve("data")
                .resolve("nested")
                .resolve("database.db");

        try (PageFile ignored = PageFile.create(path)) {
            assertTrue(Files.exists(path));
        }
    }
}

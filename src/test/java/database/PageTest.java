package database;

import org.junit.jupiter.api.Test;

import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.*;

public class PageTest {

    @Test
    void shouldCreateEmptyPage() {
        Page page = new Page(7);

        assertEquals(7, page.pageId());
        assertEquals(Page.PAGE_SIZE, page.copyData().length);
        assertArrayEquals(new byte[Page.PAGE_SIZE], page.copyData());
    }

    @Test
    void shouldUseExpectedPageSizeAndByteOrder() {
        assertEquals(4096, Page.PAGE_SIZE);
        assertEquals(ByteOrder.BIG_ENDIAN, Page.BYTE_ORDER);
    }

    @Test
    void shouldReadAndWriteByte() {
        Page page = new Page(0);

        page.writeByte(100, (byte) 42);

        assertEquals((byte) 42, page.readByte(100));
    }

    @Test
    void shouldReadAndWriteShort() {
        Page page = new Page(0);

        page.writeShort(100, (short) 32_000);

        assertEquals((short) 32_000, page.readShort(100));
    }

    @Test
    void shouldReadAndWriteInt() {
        Page page = new Page(0);

        page.writeInt(100, 1_000_000);

        assertEquals(1_000_000, page.readInt(100));
    }

    @Test
    void shouldReadAndWriteLong() {
        Page page = new Page(0);

        page.writeLong(100, 10_000_000_000L);

        assertEquals(10_000_000_000L, page.readLong(100));
    }

    @Test
    void shouldReadAndWriteByteArray() {
        Page page = new Page(0);
        byte[] source = {10, 20, 30, 40};

        page.writeBytes(100, source);

        assertArrayEquals(source, page.readBytes(100, source.length));
    }

    @Test
    void shouldAllowWritingAtStartOfPage() {
        Page page = new Page(0);

        page.writeLong(0, 123L);

        assertEquals(123L, page.readLong(0));
    }

    @Test
    void shouldAllowWritingAtLastValidOffset() {
        Page page = new Page(0);
        int offset = Page.PAGE_SIZE - Long.BYTES;

        page.writeLong(offset, 456L);

        assertEquals(456L, page.readLong(offset));
    }

    @Test
    void shouldPreserveOtherBytesWhenWritingValue() {
        Page page = new Page(0);

        page.writeInt(0, 100);
        page.writeInt(4, 200);

        assertEquals(100, page.readInt(0));
        assertEquals(200, page.readInt(4));
    }

    @Test
    void shouldUseBigEndianEncoding() {
        Page page = new Page(0);

        page.writeInt(0, 0x01020304);

        assertArrayEquals(
                new byte[]{0x01, 0x02, 0x03, 0x04},
                page.readBytes(0, Integer.BYTES)
        );
    }

    @Test
    void shouldConstructPageFromExistingBytes() {
        byte[] data = new byte[Page.PAGE_SIZE];

        data[0] = 0x01;
        data[1] = 0x02;
        data[2] = 0x03;
        data[3] = 0x04;

        Page page = new Page(5, data);

        assertEquals(5, page.pageId());
        assertEquals(0x01020304, page.readInt(0));
    }

    @Test
    void shouldWrapProvidedArrayWithoutCopyingIt() {
        byte[] data = new byte[Page.PAGE_SIZE];
        Page page = new Page(0, data);

        page.writeInt(0, 123);

        assertArrayEquals(
                new byte[]{0, 0, 0, 123},
                new byte[]{data[0], data[1], data[2], data[3]}
        );
    }

    @Test
    void copyDataShouldReturnIndependentCopy() {
        Page page = new Page(0);
        page.writeByte(0, (byte) 10);

        byte[] copy = page.copyData();
        copy[0] = 99;

        assertEquals((byte) 10, page.readByte(0));
    }

    @Test
    void readBytesShouldReturnIndependentCopy() {
        Page page = new Page(0);
        page.writeBytes(0, new byte[]{10, 20, 30});

        byte[] result = page.readBytes(0, 3);
        result[0] = 99;

        assertEquals((byte) 10, page.readByte(0));
    }

    @Test
    void writeBytesShouldCopySourceContent() {
        Page page = new Page(0);
        byte[] source = {10, 20, 30};

        page.writeBytes(0, source);
        source[0] = 99;

        assertEquals((byte) 10, page.readByte(0));
    }

    @Test
    void clearShouldFillPageWithZeros() {
        Page page = new Page(0);

        page.writeInt(0, 123);
        page.writeLong(100, 456L);
        page.writeBytes(200, new byte[]{1, 2, 3});

        page.clear();

        assertArrayEquals(new byte[Page.PAGE_SIZE], page.copyData());
    }

    @Test
    void shouldRejectNegativePageId() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Page(-1)
        );

        assertEquals("Page id must not be negative", exception.getMessage());
    }

    @Test
    void shouldRejectNullPageData() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Page(0, null)
        );

        assertEquals("Page data must not be null", exception.getMessage());
    }

    @Test
    void shouldRejectPageDataWithWrongSize() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Page(0, new byte[100])
        );

        assertEquals(
                "Page data must contain exactly " + Page.PAGE_SIZE + " bytes",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectNegativeOffset() {
        Page page = new Page(0);

        assertThrows(
                IndexOutOfBoundsException.class,
                () -> page.writeInt(-1, 123)
        );
    }

    @Test
    void shouldRejectReadOutsidePage() {
        Page page = new Page(0);

        assertThrows(
                IndexOutOfBoundsException.class,
                () -> page.readInt(Page.PAGE_SIZE - Integer.BYTES + 1)
        );
    }

    @Test
    void shouldRejectWriteOutsidePage() {
        Page page = new Page(0);

        assertThrows(
                IndexOutOfBoundsException.class,
                () -> page.writeLong(Page.PAGE_SIZE - Long.BYTES + 1, 123L)
        );
    }

    @Test
    void shouldRejectNegativeReadLength() {
        Page page = new Page(0);

        assertThrows(
                IndexOutOfBoundsException.class,
                () -> page.readBytes(0, -1)
        );
    }

    @Test
    void shouldRejectByteArrayWriteOutsidePage() {
        Page page = new Page(0);

        assertThrows(
                IndexOutOfBoundsException.class,
                () -> page.writeBytes(
                        Page.PAGE_SIZE - 2,
                        new byte[]{1, 2, 3}
                )
        );
    }

    @Test
    void shouldRejectNullSourceArray() {
        Page page = new Page(0);

        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> page.writeBytes(0, null)
        );

        assertEquals("Source must not be null", exception.getMessage());
    }

    @Test
    void shouldAllowEmptyByteRangeAtEndOfPage() {
        Page page = new Page(0);

        assertArrayEquals(
                new byte[0],
                page.readBytes(Page.PAGE_SIZE, 0)
        );

        assertDoesNotThrow(
                () -> page.writeBytes(Page.PAGE_SIZE, new byte[0])
        );
    }
}
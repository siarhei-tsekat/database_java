package database;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.Objects;

public class Page {
    public static final int PAGE_SIZE = 4096;
    public static final ByteOrder BYTE_ORDER = ByteOrder.BIG_ENDIAN;
    private final long pageId;
    private final byte[] data;
    private final ByteBuffer buffer;

    public Page(long pageId) {
        this(pageId, new byte[PAGE_SIZE]);
    }

    public Page(long pageId, byte[] data) {
        if (pageId < 0) {
            throw new IllegalArgumentException("Page id must not be negative");
        }

        if (data == null) {
            throw new IllegalArgumentException("Page data must not be null");
        }

        if (data.length != PAGE_SIZE) {
            throw new IllegalArgumentException("Page data must contain exactly " + PAGE_SIZE + " bytes");
        }

        this.pageId = pageId;
        this.data = data;
        this.buffer = ByteBuffer.wrap(data).order(BYTE_ORDER);
    }

    public long pageId() {
        return pageId;
    }

    public byte readByte(int offset) {
        checkBounds(offset, Byte.BYTES);
        return buffer.get(offset);
    }

    public short readShort(int offset) {
        checkBounds(offset, Short.BYTES);
        return buffer.getShort(offset);
    }

    public int readInt(int offset) {
        checkBounds(offset, Integer.BYTES);
        return buffer.getInt(offset);
    }

    public byte[] readBytes(int offset, int length) {
        checkBounds(offset, length);
        return Arrays.copyOfRange(data, offset, offset + length);
    }

    public long readLong(int offset) {
        checkBounds(offset, Long.BYTES);
        return buffer.getLong(offset);
    }

    public void writeByte(int offset, byte value) {
        checkBounds(offset, Byte.BYTES);
        buffer.put(offset, value);
    }

    public void writeShort(int offset, short value) {
        checkBounds(offset, Short.BYTES);
        buffer.putShort(offset, value);
    }

    public void writeInt(int offset, int value) {
        checkBounds(offset, Integer.BYTES);
        buffer.putInt(offset, value);
    }

    public void writeLong(int offset, long value) {
        checkBounds(offset, Long.BYTES);
        buffer.putLong(offset, value);
    }

    public void writeBytes(int offset, byte[] source) {
        Objects.requireNonNull(source, "Source must not be null");
        checkBounds(offset, source.length);
        System.arraycopy(source, 0, data, offset, source.length);
    }

    public void clear() {
        Arrays.fill(data, (byte) 0);
    }

    public byte[] copyData() {
        return Arrays.copyOf(data, data.length);
    }

    private void checkBounds(int offset, int length) {
        if (offset < 0) {
            throw new IndexOutOfBoundsException("Negative offset: " + offset);
        }

        if (length < 0) {
            throw new IndexOutOfBoundsException("Negative length: " + length);
        }

        if (offset > PAGE_SIZE - length) {
            throw new IndexOutOfBoundsException("Range [" + offset + ", " + ((long) offset + length) + ") exceeds page size " + PAGE_SIZE);
        }
    }
}

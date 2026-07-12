package database;

import java.nio.file.Path;

public class Main {
    public static void main(String[] args) {
        Path path = Path.of("database.db");

        try (PageFile pageFile = PageFile.create(path)) {

            Page headerPage = pageFile.append();
            Page dataPage = pageFile.append();

            headerPage.writeInt(0, 1);
            dataPage.writeInt(0, 12345);

            pageFile.write(headerPage);
            pageFile.write(dataPage);
            pageFile.force();
        }

        try (PageFile pageFile = PageFile.open(path)) {

            Page headerPage = pageFile.read(0);
            Page dataPage = pageFile.read(1);

            System.out.println("Pages: " + pageFile.pageCount());
            System.out.println("Header value: " + headerPage.readInt(0));
            System.out.println("Data value: " + dataPage.readInt(0));
        }
    }
}

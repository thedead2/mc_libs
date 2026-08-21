package de.thedead2.mc_libs.io;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.*;
import java.util.Arrays;
import java.util.Collections;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.stream.Stream;


public class FileHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(FileHandler.class);
    public static final Executor IO_POOL = Executors.newCachedThreadPool();


    public static boolean createDirectoryIfNecessary(File directoryIn) {
        if (directoryIn.exists()) {
            LOGGER.debug("Found directory {} at {}", directoryIn.getName(), directoryIn.toPath());

            return false;
        }

        if (directoryIn.mkdir()) {
            LOGGER.debug("Created directory: {}", directoryIn.toPath());

            return true;
        }
        else {
            throw new RuntimeException("Failed to create directory: " + directoryIn.toPath());
        }
    }


    public static void copyModFilesIfNecessary(Path path, String examplePath, String fileFilter) {
        if (createDirectoryIfNecessary(path.toFile())) {
            try {
                copyModFiles(examplePath, path, fileFilter);
            }
            catch (FileCopyException e) {
                LOGGER.warn("Unable to copy mod files to {}", path, e);
            }
        }
    }


    private static void copyModFiles(String pathIn, Path pathOut, String filter) throws FileCopyException {
        try {
            URI uri = FileHandler.class.getResource(pathIn).toURI();

            try (FileSystem ignored = (uri.getScheme().equals("jar") ? FileSystems.newFileSystem(uri, Collections.emptyMap()) : null)) {
                Path filespath = Paths.get(uri);

                try (Stream<Path> paths = Files.list(filespath)) {
                    paths.filter(path -> path.toString().endsWith(filter)).forEach(path -> {
                        try {
                            writeFile(Files.newInputStream(path), pathOut.resolve(path.getFileName().toString()));
                        }
                        catch (IOException e) {
                            throw new FileCopyException("Failed to copy mod file: " + path, e);
                        }
                    });

                    LOGGER.debug("Copied files from directory {} to directory {}", pathIn, pathOut);
                }
            }
        }
        catch (NullPointerException | URISyntaxException | IOException e) {
            throw new FileCopyException("Unable to copy mod files to " + pathIn, e);
        }
    }


    public static void writeFile(InputStream inputStream, Path outputPath) throws IOException {
        OutputStream fileOut = Files.newOutputStream(outputPath);

        writeToFile(inputStream, fileOut);

        fileOut.close();
    }


    public static void writeToFile(InputStream inputStream, OutputStream fileOut) throws IOException {
        int input;

        while ((input = inputStream.read()) != -1) {
            fileOut.write(input);
        }

        inputStream.close();
    }


    public static void readDirectoryAndSubDirectories(File directory, Consumer<File> fileReader) {
        if (directory.exists()) {
            File[] files = directory.listFiles();

            if (Arrays.stream(files).anyMatch(File::isFile)) {
                fileReader.accept(directory);
            }

            for (File subDirectory : Arrays.stream(files).filter(File::isDirectory).toList()) {
                fileReader.accept(subDirectory);

                readSubDirectories(subDirectory, fileReader);
            }
        }
    }


    private static void readSubDirectories(File folderIn, Consumer<File> fileReader) {
        for (File folder : Objects.requireNonNull(folderIn.listFiles(File::isDirectory))) {
            fileReader.accept(folder);

            readSubDirectories(folder, fileReader);
        }
    }
}

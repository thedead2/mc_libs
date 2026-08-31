package de.thedead2.mc_libs.io;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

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
    public static final Executor IO_POOL = Executors.newCachedThreadPool();


    public static boolean createDirectoryIfNecessary(File directoryIn, Logger logger) {
        if (directoryIn.exists()) {
            logger.debug("Found directory {} at {}", directoryIn.getName(), directoryIn.toPath());

            return false;
        }

        if (directoryIn.mkdir()) {
            logger.debug("Created directory: {}", directoryIn.toPath());

            return true;
        }
        else {
            throw new RuntimeException("Failed to create directory: " + directoryIn.toPath());
        }
    }


    public static void copyModFilesIfNecessary(Path path, String examplePath, String fileFilter, Logger logger) {
        if (createDirectoryIfNecessary(path.toFile(), logger)) {
            try {
                copyModFiles(examplePath, path, fileFilter, logger);
            }
            catch (FileCopyException e) {
                logger.warn("Unable to copy mod files to {}", path, e);
            }
        }
    }


    private static void copyModFiles(String pathIn, Path pathOut, String filter, Logger logger) throws FileCopyException {
        try {
            URI uri = FileHandler.class.getResource(pathIn).toURI();

            getFileSystem(uri); // Ensure FileSystem is initialized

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

                logger.debug("Copied files from directory {} to directory {}", pathIn, pathOut);
            }
        }
        catch (NullPointerException | URISyntaxException | IOException e) {
            throw new FileCopyException("Unable to copy mod files to " + pathIn, e);
        }
    }

    @Nullable
    public static FileSystem getFileSystem(URI uri) throws IOException {
        if(!uri.getScheme().equals("jar"))
            return null;

        try {
            return FileSystems.getFileSystem(uri);
        }
        catch (FileSystemNotFoundException e) {
            return FileSystems.newFileSystem(uri, Collections.emptyMap());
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

package io.github.ldev22live.gdxunity.editor.core.file;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The files opened or saved most recently, newest first, for the Project menu's recent entries (EDT-002). The list is kept in a
 * small text file in the user's settings folder, one absolute path per line, so it survives a restart. A file is listed once; opening
 * it again moves it to the top. A file that no longer exists stays listed until it is chosen, so a drive that is briefly away does
 * not empty the list; choosing it then removes it and says why.
 */
public final class RecentFiles {
    /** How many files the menu lists. */
    public static final int MAX_ENTRIES = 8;
    /** The list's file name in the settings folder. */
    public static final String FILE_NAME = "recent-files.txt";

    private final File store;
    private final List<File> entries = new ArrayList<>();

    private RecentFiles(File store) {
        this.store = store;
    }

    /** A list kept only in memory (tests, and a smoke test that must not touch the user's settings). */
    public static RecentFiles inMemory() {
        return new RecentFiles(null);
    }

    /** An empty list kept in {@code store}, for a store that could not be read: the next open or save writes it afresh. */
    public static RecentFiles emptyAt(File store) {
        return new RecentFiles(Objects.requireNonNull(store, "store cannot be null"));
    }

    /**
     * The list kept in {@code store}, read now; an absent file is an empty list.
     *
     * @throws IOException when the file exists but cannot be read
     */
    public static RecentFiles load(File store) throws IOException {
        Objects.requireNonNull(store, "store cannot be null");
        RecentFiles recent = new RecentFiles(store);
        if (store.isFile()) {
            for (String line : Files.readAllLines(store.toPath(), StandardCharsets.UTF_8)) {
                String path = line.strip();
                if (!path.isEmpty() && recent.entries.size() < MAX_ENTRIES) {
                    File file = new File(path).getAbsoluteFile();
                    if (!recent.contains(file)) {
                        recent.entries.add(file);
                    }
                }
            }
        }
        return recent;
    }

    /** The listed files, newest first. */
    public List<File> entries() {
        return List.copyOf(entries);
    }

    /** The file in menu slot {@code index} (0 is the newest), or null when the list is shorter. */
    public File get(int index) {
        return index >= 0 && index < entries.size() ? entries.get(index) : null;
    }

    /**
     * Puts {@code file} at the top (moving it if listed), drops the oldest past {@link #MAX_ENTRIES} and writes the list.
     *
     * @throws IOException when the list cannot be written; the list in memory is updated all the same
     */
    public void add(File file) throws IOException {
        Objects.requireNonNull(file, "file cannot be null");
        File absolute = file.getAbsoluteFile();
        entries.removeIf(listed -> same(listed, absolute));
        entries.add(0, absolute);
        while (entries.size() > MAX_ENTRIES) {
            entries.remove(entries.size() - 1);
        }
        save();
    }

    /**
     * Takes {@code file} off the list and writes it.
     *
     * @return false when it was not listed
     * @throws IOException when the list cannot be written
     */
    public boolean remove(File file) throws IOException {
        Objects.requireNonNull(file, "file cannot be null");
        File absolute = file.getAbsoluteFile();
        boolean removed = entries.removeIf(listed -> same(listed, absolute));
        if (removed) {
            save();
        }
        return removed;
    }

    /** The menu text for slot {@code index}: its number, the file's name and its folder; null for an empty slot. */
    public String label(int index) {
        File file = get(index);
        if (file == null) {
            return null;
        }
        File folder = file.getParentFile();
        return (index + 1) + "  " + file.getName() + (folder == null ? "" : "  (" + folder.getPath() + ")");
    }

    private boolean contains(File file) {
        return entries.stream().anyMatch(listed -> same(listed, file));
    }

    private void save() throws IOException {
        if (store == null) {
            return;
        }
        File folder = store.getParentFile();
        if (folder != null) {
            Files.createDirectories(folder.toPath());
        }
        List<String> lines = entries.stream().map(File::getPath).toList();
        Files.write(store.toPath(), lines, StandardCharsets.UTF_8);
    }

    /** The same file: {@link File#equals} ignores case where the file system does (Windows). */
    private static boolean same(File a, File b) {
        return a.equals(b);
    }
}

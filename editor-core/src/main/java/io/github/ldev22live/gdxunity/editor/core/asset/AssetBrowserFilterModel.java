package io.github.ldev22live.gdxunity.editor.core.asset;

import io.github.ldev22live.gdxunity.engine.core.asset.AssetCatalog;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetMetadata;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetReference;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetType;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Filter and view helper for the Asset Browser (Phase 13-C; V06 environmental categories, licence filtering,
 * duplicate suppression, and scalable pagination).
 */
public class AssetBrowserFilterModel {
    /** Default page size so large inventories (7,500+ assets) stay responsive in UI grid/list views. */
    public static final int DEFAULT_PAGE_SIZE = 60;

    private final AssetCatalog catalog;
    private String searchFilter = "";
    private AssetClassification classification;
    private AssetProvenanceDetails provenanceDetails = AssetProvenanceDetails.empty();
    private Set<String> duplicateNonCanonicalPaths = Set.of();
    private AssetType typeFilter = null; // null means all types
    private V06AssetCategory categoryFilter = null; // null means folder-browsing mode (or ALL)
    private String licenseFilter = ""; // empty means all licenses
    private boolean hideDuplicates = false;
    private int pageSize = DEFAULT_PAGE_SIZE;
    private int pageIndex = 0;
    /** Project-relative folder being browsed, without a trailing slash; empty for the asset root. */
    private String currentFolder = "";

    /** A subfolder of the folder being browsed, with how many assets it holds at any depth. */
    public record Folder(String name, String path, int assetCount) {
    }

    public AssetBrowserFilterModel(AssetCatalog catalog) {
        this.catalog = Objects.requireNonNull(catalog, "catalog cannot be null");
        reloadMetadata();
    }

    private void reloadMetadata() {
        classification = AssetClassification.load(catalog.getRootDir().toPath());
        try {
            provenanceDetails = AssetProvenanceDetails.read(catalog.getRootDir());
        } catch (IOException | IllegalArgumentException e) {
            provenanceDetails = AssetProvenanceDetails.empty();
        }
        Set<String> dupes = new HashSet<>();
        for (AssetProvenanceDetails.DuplicateGroup group : provenanceDetails.detectDuplicates(catalog.getAllAssets())) {
            for (String p : group.allPaths()) {
                if (!p.equals(group.canonicalPath())) {
                    dupes.add(p);
                }
            }
        }
        duplicateNonCanonicalPaths = Collections.unmodifiableSet(dupes);
    }

    /** Cached provenance & duplicate-detection registry for the project root. */
    public AssetProvenanceDetails getProvenanceDetails() {
        return provenanceDetails;
    }

    /** Number of duplicate non-canonical asset copies detected in the current catalog. */
    public int getDuplicateCopyCount() {
        return duplicateNonCanonicalPaths.size();
    }

    /** Selected V06 environmental category filter, or null when browsing by folder. */
    public V06AssetCategory getCategoryFilter() {
        return categoryFilter;
    }

    /** Sets the V06 environmental category filter (null or {@link V06AssetCategory#ALL} restores folder browsing). */
    public void setCategoryFilter(V06AssetCategory categoryFilter) {
        this.categoryFilter = (categoryFilter == V06AssetCategory.ALL) ? null : categoryFilter;
        this.pageIndex = 0;
    }

    /** Selected licence filter (e.g. {@code "CC0-1.0"}, {@code "CC-BY-3.0"}, {@code "ORIGINAL"}, or empty for all). */
    public String getLicenseFilter() {
        return licenseFilter;
    }

    /** Sets the licence filter (null/blank or "All" clears it). */
    public void setLicenseFilter(String licenseFilter) {
        String trimmed = licenseFilter == null ? "" : licenseFilter.trim();
        this.licenseFilter = trimmed.equalsIgnoreCase("all") ? "" : trimmed;
        this.pageIndex = 0;
    }

    /** Whether duplicate copies across legacy/thirdparty folders are hidden (preferring canonical thirdparty copies). */
    public boolean isHideDuplicates() {
        return hideDuplicates;
    }

    /** Enables or disables hiding non-canonical duplicate asset copies. */
    public void setHideDuplicates(boolean hideDuplicates) {
        this.hideDuplicates = hideDuplicates;
        this.pageIndex = 0;
    }

    public int getPageSize() {
        return pageSize;
    }

    /** Sets pagination size (must be at least 1). */
    public void setPageSize(int pageSize) {
        if (pageSize < 1) {
            throw new IllegalArgumentException("pageSize must be at least 1: " + pageSize);
        }
        this.pageSize = pageSize;
        this.pageIndex = 0;
    }

    public int getPageIndex() {
        return pageIndex;
    }

    /** Moves to {@code pageIndex}, clamped to valid page range. */
    public void setPageIndex(int pageIndex) {
        int maxPage = Math.max(0, getPageCount() - 1);
        this.pageIndex = Math.max(0, Math.min(maxPage, pageIndex));
    }

    /** Total number of pages for the current filtered asset list (at least 1). */
    public int getPageCount() {
        int count = getFilteredAssets().size();
        return Math.max(1, (count + pageSize - 1) / pageSize);
    }

    /** Returns only the current page slice of {@link #getFilteredAssets()} for scalable UI rendering. */
    public List<AssetMetadata> getPageAssets() {
        List<AssetMetadata> all = getFilteredAssets();
        if (all.isEmpty()) {
            return Collections.emptyList();
        }
        int maxPage = Math.max(0, (all.size() + pageSize - 1) / pageSize - 1);
        int clamped = Math.max(0, Math.min(maxPage, pageIndex));
        int from = clamped * pageSize;
        int to = Math.min(all.size(), from + pageSize);
        return all.subList(from, to);
    }

    /** Counts assets per V06 category (respecting {@link #isHideDuplicates()} and {@link #getLicenseFilter()}). */
    public Map<V06AssetCategory, Integer> getCategoryCounts() {
        Map<V06AssetCategory, Integer> counts = new EnumMap<>(V06AssetCategory.class);
        for (V06AssetCategory cat : V06AssetCategory.values()) {
            counts.put(cat, 0);
        }
        for (AssetMetadata meta : catalog.getAllAssets()) {
            if (hideDuplicates && duplicateNonCanonicalPaths.contains(meta.getPath())) {
                continue;
            }
            if (!licenseFilter.isEmpty() && !provenanceDetails.licenseKeyOf(meta.getPath()).equalsIgnoreCase(licenseFilter)) {
                continue;
            }
            V06AssetCategory leaf = V06AssetCategory.classify(meta);
            counts.merge(V06AssetCategory.ALL, 1, Integer::sum);
            counts.merge(leaf, 1, Integer::sum);
            if (leaf.getParent() != null) {
                counts.merge(leaf.getParent(), 1, Integer::sum);
            }
        }
        return counts;
    }

    /** Reports unreadable classification metadata while keeping the file browser usable. */
    public String getClassificationError() {
        return classification.error();
    }

    public AssetCatalog getCatalog() {
        return catalog;
    }

    public String getSearchFilter() {
        return searchFilter;
    }

    public void setSearchFilter(String searchFilter) {
        this.searchFilter = searchFilter != null ? searchFilter.trim().toLowerCase(Locale.ROOT) : "";
        this.pageIndex = 0;
    }

    public AssetType getTypeFilter() {
        return typeFilter;
    }

    public void setTypeFilter(AssetType typeFilter) {
        this.typeFilter = typeFilter;
        this.pageIndex = 0;
    }

    /** The folder being browsed ({@code ""} is the asset root). */
    public String getCurrentFolder() {
        return currentFolder;
    }

    /**
     * Browses {@code folder}. A folder that holds no assets (any more) is replaced by its nearest parent that does, so a deleted folder
     * never leaves the list empty.
     */
    public void setCurrentFolder(String folder) {
        String normalized = folder == null ? "" : folder.replace('\\', '/').replaceAll("^/+|/+$", "");
        while (!normalized.isEmpty() && !folderHoldsAssets(normalized)) {
            int slash = normalized.lastIndexOf('/');
            normalized = slash < 0 ? "" : normalized.substring(0, slash);
        }
        currentFolder = normalized;
    }

    /** Opens the subfolder called {@code name} of the current folder. */
    public void openFolder(String name) {
        Objects.requireNonNull(name, "name cannot be null");
        setCurrentFolder(currentFolder.isEmpty() ? name : currentFolder + "/" + name);
    }

    /** Goes to the parent of the current folder; does nothing at the asset root. */
    public void up() {
        int slash = currentFolder.lastIndexOf('/');
        currentFolder = slash < 0 ? "" : currentFolder.substring(0, slash);
    }

    /** The current folder's path as names from the root, for a breadcrumb. */
    public List<String> getBreadcrumb() {
        return currentFolder.isEmpty() ? List.of() : List.of(currentFolder.split("/"));
    }

    /** Re-checks the current folder after the catalog was scanned again (see {@link #setCurrentFolder}). */
    public void revalidate() {
        reloadMetadata();
        setCurrentFolder(currentFolder);
    }

    private boolean isGlobalFilterActive() {
        return !searchFilter.isEmpty() || categoryFilter != null || !licenseFilter.isEmpty();
    }

    /** Subfolders of the current folder, by name; hidden while searching or filtering globally by category/licence. */
    public List<Folder> getSubfolders() {
        if (isGlobalFilterActive()) {
            return Collections.emptyList();
        }
        String prefix = currentFolder.isEmpty() ? "" : currentFolder + "/";
        Map<String, Integer> counts = new TreeMap<>();
        for (AssetMetadata meta : catalog.getAllAssets()) {
            if (hideDuplicates && duplicateNonCanonicalPaths.contains(meta.getPath())) {
                continue;
            }
            String path = meta.getPath();
            if (path.startsWith(prefix) && (typeFilter == null || meta.type() == typeFilter)) {
                int slash = path.indexOf('/', prefix.length());
                if (slash > 0) {
                    counts.merge(path.substring(prefix.length(), slash), 1, Integer::sum);
                }
            }
        }
        List<Folder> folders = new ArrayList<>();
        counts.forEach((name, count) -> folders.add(new Folder(name, prefix + name, count)));
        return folders;
    }

    private boolean folderHoldsAssets(String folder) {
        String prefix = folder + "/";
        return catalog.getAllAssets().stream().anyMatch(meta -> meta.getPath().startsWith(prefix));
    }

    public List<AssetMetadata> getFilteredAssets() {
        List<AssetMetadata> all = catalog.getAllAssets();
        if (all.isEmpty()) return Collections.emptyList();

        String prefix = currentFolder.isEmpty() ? "" : currentFolder + "/";
        var matchesSearch = classification.query(searchFilter);
        boolean global = isGlobalFilterActive();
        return all.stream()
            .filter(meta -> {
                if (hideDuplicates && duplicateNonCanonicalPaths.contains(meta.getPath())) {
                    return false;
                }
                if (typeFilter != null && meta.type() != typeFilter) {
                    return false;
                }
                if (categoryFilter != null && !categoryFilter.matches(V06AssetCategory.classify(meta))) {
                    return false;
                }
                if (!licenseFilter.isEmpty()
                    && !provenanceDetails.licenseKeyOf(meta.getPath()).equalsIgnoreCase(licenseFilter)) {
                    return false;
                }
                if (!searchFilter.isEmpty()) {
                    return matchesSearch.test(meta);
                }
                if (global) {
                    return true;
                }
                // Browsing: only the files directly in the current folder (the subfolders are listed separately)
                return meta.getPath().startsWith(prefix) && meta.getPath().indexOf('/', prefix.length()) < 0;
            })
            .collect(Collectors.toList());
    }

    public int getTotalCount() {
        return catalog.getAllAssets().size();
    }

    public int getFilteredCount() {
        return getFilteredAssets().size();
    }
}

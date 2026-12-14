package io.github.ldev22live.gdxunity.editor.core.asset;

import io.github.ldev22live.gdxunity.engine.core.asset.AssetMetadata;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetProvenance;
import io.github.ldev22live.gdxunity.engine.core.asset.OriginalAssets;
import io.github.ldev22live.gdxunity.engine.core.asset.ThirdPartyManifest;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Complete machine-readable asset provenance, runtime compatibility, and duplicate-detection helper for the V06
 * Asset Browser (TD-094, TD-099, TD-103, V06-001).
 */
public final class AssetProvenanceDetails {
    private static final Set<String> DESKTOP_RUNTIME_EXTENSIONS = Set.of(
        "glb", "gltf", "png", "jpg", "jpeg", "material", "prefab", "terrain", "sprite", "vector", "anim", "graph", "song", "json");
    private static final Set<String> BABYLON_RUNTIME_EXTENSIONS = Set.of(
        "glb", "gltf", "png", "jpg", "jpeg", "material", "terrain", "sprite", "anim", "graph", "song", "json");

    /** Full provenance and eligibility view of a single project asset. */
    public record Details(
        String path,
        String assetId,
        String assetName,
        V06AssetCategory category,
        AssetProvenance.Kind provenanceKind,
        String sourceUrl,
        List<String> authors,
        String licenseId,
        String licenseUrl,
        String retrievedDate,
        String format,
        String conversion,
        String sha256,
        long bytes,
        boolean attributionRequired,
        boolean redistributionApproved,
        boolean commercialApproved,
        boolean desktopSupported,
        boolean babylonSupported,
        String summary
    ) {
        public Details {
            authors = List.copyOf(authors);
        }

        /** Human-readable runtime support line for the Asset Browser details panel. */
        public String runtimeSupportSummary() {
            return "Desktop: " + (desktopSupported ? "YES" : "NO")
                + " | BabylonJS: " + (babylonSupported ? "YES" : "NO");
        }

        /** Human-readable licensing & eligibility line for the Asset Browser details panel. */
        public String eligibilitySummary() {
            if (!redistributionApproved) {
                return "Unrecorded — verify licence before redistribution";
            }
            return (commercialApproved ? "Commercial OK" : "Check commercial")
                + " | " + (attributionRequired ? "Attribution required" : "No attribution required");
        }
    }

    /** A group of duplicate assets sharing the same filename and exact file size across different folders. */
    public record DuplicateGroup(String fileName, long bytes, String canonicalPath, List<String> allPaths) {
        public DuplicateGroup {
            allPaths = List.copyOf(allPaths);
        }
    }

    private final ThirdPartyManifest thirdParty;
    private final OriginalAssets originals;
    private final AssetProvenance provenance;

    public AssetProvenanceDetails(ThirdPartyManifest thirdParty, OriginalAssets originals) {
        this.thirdParty = Objects.requireNonNull(thirdParty, "thirdParty cannot be null");
        this.originals = Objects.requireNonNull(originals, "originals cannot be null");
        this.provenance = new AssetProvenance(thirdParty, originals);
    }

    /** Reads both provenance manifests under {@code assetsRoot}. */
    public static AssetProvenanceDetails read(File assetsRoot) throws IOException {
        Objects.requireNonNull(assetsRoot, "assetsRoot cannot be null");
        return new AssetProvenanceDetails(ThirdPartyManifest.read(assetsRoot), OriginalAssets.read(assetsRoot));
    }

    /** Empty provenance registry (when no manifests exist). */
    public static AssetProvenanceDetails empty() {
        return new AssetProvenanceDetails(ThirdPartyManifest.empty(), OriginalAssets.empty());
    }

    /** Resolves complete provenance, licence eligibility, and runtime support details for {@code meta}. */
    public Details inspect(AssetMetadata meta) {
        Objects.requireNonNull(meta, "meta cannot be null");
        String path = meta.getPath();
        V06AssetCategory cat = V06AssetCategory.classify(meta);
        String ext = extensionOf(path);
        boolean desktop = DESKTOP_RUNTIME_EXTENSIONS.contains(ext);
        boolean babylon = BABYLON_RUNTIME_EXTENSIONS.contains(ext);
        AssetProvenance.Provenance prov = provenance.of(path);

        Optional<ThirdPartyManifest.Entry> downloaded = thirdParty.find(path);
        if (downloaded.isPresent()) {
            ThirdPartyManifest.Entry e = downloaded.get();
            ThirdPartyManifest.FileRecord fileRec = e.files().stream()
                .filter(f -> f.path().equals(path)).findFirst().orElse(null);
            boolean cc0 = "CC0-1.0".equals(e.licence());
            boolean ccBy = e.licence().startsWith("CC-BY");
            boolean approved = cc0 || ccBy;
            return new Details(
                path,
                e.id(),
                e.name(),
                cat,
                AssetProvenance.Kind.THIRD_PARTY,
                e.source(),
                e.authors(),
                e.licence(),
                e.licenceEvidence(),
                e.retrieved(),
                e.format(),
                e.conversion(),
                fileRec != null ? fileRec.sha256() : prov.sha256(),
                fileRec != null ? fileRec.bytes() : meta.fileSizeBytes(),
                ccBy,
                approved,
                approved,
                desktop,
                babylon,
                prov.summary()
            );
        }

        Optional<OriginalAssets.FileRecord> made = originals.find(path);
        if (made.isPresent()) {
            OriginalAssets.FileRecord orig = made.get();
            return new Details(
                path,
                "original:" + path,
                meta.reference().getFileName(),
                cat,
                AssetProvenance.Kind.ORIGINAL,
                "local://repository",
                List.of("urGameForge"),
                orig.licence(),
                "local://licenses/originals.json",
                "",
                ext,
                orig.madeWith(),
                orig.sha256(),
                orig.bytes(),
                false,
                true,
                true,
                desktop,
                babylon,
                prov.summary()
            );
        }

        return new Details(
            path,
            "unrecorded:" + path,
            meta.reference().getFileName(),
            cat,
            AssetProvenance.Kind.UNRECORDED,
            "",
            List.of(),
            "UNRECORDED",
            "",
            "",
            ext,
            "none",
            "",
            meta.fileSizeBytes(),
            false,
            false,
            false,
            desktop,
            babylon,
            AssetProvenance.UNRECORDED_SUMMARY
        );
    }

    /** Returns normalized license key for fast filtering: e.g. {@code "CC0-1.0"}, {@code "CC-BY-3.0"}, {@code "ORIGINAL"}, or {@code "UNRECORDED"}. */
    public String licenseKeyOf(String path) {
        Optional<ThirdPartyManifest.Entry> downloaded = thirdParty.find(path);
        if (downloaded.isPresent()) {
            return downloaded.get().licence();
        }
        if (originals.find(path).isPresent()) {
            return "ORIGINAL";
        }
        return "UNRECORDED";
    }

    /**
     * Detects duplicate assets sharing identical filename and exact byte length across multiple folders (for example,
     * copies in {@code kenney_nature-kit/}, {@code models/GLTF format/}, and {@code thirdparty/kenney/nature-kit/}).
     * Prefers recorded {@code thirdparty/} paths as the canonical copy.
     */
    public List<DuplicateGroup> detectDuplicates(List<AssetMetadata> assets) {
        Objects.requireNonNull(assets, "assets cannot be null");
        Map<String, List<AssetMetadata>> byKey = new LinkedHashMap<>();
        for (AssetMetadata meta : assets) {
            if (meta.fileSizeBytes() <= 0L) {
                continue;
            }
            String key = meta.reference().getFileName().toLowerCase(Locale.ROOT) + "|" + meta.fileSizeBytes();
            byKey.computeIfAbsent(key, k -> new ArrayList<>()).add(meta);
        }
        List<DuplicateGroup> groups = new ArrayList<>();
        for (List<AssetMetadata> group : byKey.values()) {
            if (group.size() < 2) {
                continue;
            }
            String canonical = pickCanonical(group);
            List<String> paths = group.stream().map(AssetMetadata::getPath).sorted().toList();
            groups.add(new DuplicateGroup(group.get(0).reference().getFileName(), group.get(0).fileSizeBytes(), canonical, paths));
        }
        return List.copyOf(groups);
    }

    private String pickCanonical(List<AssetMetadata> group) {
        // 1. Prefer an asset recorded in licenses/manifest.json (thirdparty/ canonical copy)
        for (AssetMetadata meta : group) {
            if (thirdParty.find(meta.getPath()).isPresent()) {
                return meta.getPath();
            }
        }
        // 2. Otherwise prefer models/thirdparty/ or thirdparty/, then lexicographically first
        return group.stream()
            .map(AssetMetadata::getPath)
            .sorted((a, b) -> {
                boolean aTp = a.contains("thirdparty/");
                boolean bTp = b.contains("thirdparty/");
                if (aTp != bTp) {
                    return aTp ? -1 : 1;
                }
                return a.compareTo(b);
            })
            .findFirst().orElseThrow();
    }

    private static String extensionOf(String path) {
        int dot = path.lastIndexOf('.');
        return dot >= 0 && dot < path.length() - 1 ? path.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
    }
}
